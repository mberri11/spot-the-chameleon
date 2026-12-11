package com.simobr.spotthechameleon.core.data

import android.app.Application
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.simobr.spotthechameleon.core.data.content.ContentRepository
import com.simobr.spotthechameleon.core.data.crickets.CricketsRepository
import com.simobr.spotthechameleon.core.data.db.ChameleonDatabase
import com.simobr.spotthechameleon.core.data.di.DataModule
import com.simobr.spotthechameleon.core.data.hide.MemoryHideBook
import com.simobr.spotthechameleon.core.data.hide.StoredHideBook
import com.simobr.spotthechameleon.core.data.progress.Progress
import com.simobr.spotthechameleon.core.data.progress.ProgressRepository
import com.simobr.spotthechameleon.core.data.store.JsonFileSerializer
import com.simobr.spotthechameleon.core.domain.FakeClock
import com.simobr.spotthechameleon.core.domain.TestContent
import com.simobr.spotthechameleon.core.domain.crickets.LedgerReason
import com.simobr.spotthechameleon.core.domain.crickets.SpendDecision
import com.simobr.spotthechameleon.core.domain.hide.DailyStats
import com.simobr.spotthechameleon.core.domain.hide.HideGate
import com.simobr.spotthechameleon.core.domain.hide.HideRules
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.withContext
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder
import org.junit.runner.RunWith
import org.robolectric.annotation.Config
import java.io.File
import java.time.LocalDate

/**
 * P08 Today's Hide storage: saved at start and after every board, once a day (a killed hide is
 * never replayed), +10 once per hide, streak, Day 1, species at 3 hides (TODO slots never).
 */
@RunWith(AndroidJUnit4::class)
@Config(sdk = [36], application = Application::class)
class HideBookTest {

    @get:Rule
    val tmp = TemporaryFolder()

    private val nov29 = LocalDate.of(2026, 11, 29)
    private val clock = FakeClock(NOW, nov29)
    private val app = ApplicationProvider.getApplicationContext<Application>()
    private val db = Room.inMemoryDatabaseBuilder(app, ChameleonDatabase::class.java).build()
    private val crickets = CricketsRepository(db, clock)
    private val content = ContentRepository(app)
    private val file: File by lazy { tmp.newFolder().resolve(Progress.FILE) }
    private val scopes = mutableListOf<CoroutineScope>()

    /** The Progress store over [file]. */
    private fun progress() = ProgressRepository(DataModule.jsonStore(Dispatchers.IO, JsonFileSerializer(Progress.serializer(), Progress())) { file })

    private fun book(p: ProgressRepository = progress()): StoredHideBook {
        val scope = CoroutineScope(SupervisorJob() + Dispatchers.Default).also { scopes += it }
        return StoredHideBook(p, crickets, content, clock, scope)
    }

    @After
    fun close() {
        scopes.forEach { it.cancel() }
        db.close()
    }

    private fun hideRows() = runBlocking { crickets.entries.first().filter { it.reason == LedgerReason.HIDE } }

    @Test
    fun startIsSavedAndOnlyOncePerDate() = runBlocking {
        val p = progress()
        val book = book(p)
        val rec = book.start(nov29)
        assertNotNull(rec)
        assertEquals(nov29, p.progress.first().hide?.date)
        assertEquals(NOW, p.progress.first().hide?.startedAtMs)
        assertNull(book.start(nov29)) // already started
        book.finish()
        assertNull(book.start(nov29)) // played today
        clock.today = nov29.plusDays(1)
        assertNotNull(book.start(nov29.plusDays(1))) // tomorrow's
    }

    @Test
    fun everyBoardIsSavedAndAKilledHideEndsWithTheBoardsSoFar() = runBlocking {
        val p = progress()
        val first = book(p)
        first.start(nov29)
        first.recordBoard(nov29, true)
        first.recordBoard(nov29, false)
        first.recordBoard(nov29, true)
        first.snapshot.first { it.record?.results?.size == 3 }
        // On disk after every board (what a killed process leaves behind).
        val onDisk = JsonFileSerializer(Progress.serializer(), Progress()).readFrom(file.inputStream()).hide!!
        assertEquals(nov29, onDisk.date)
        assertEquals(listOf(true, false, true), onDisk.results)
        assertFalse(onDisk.finished)

        // The next open: new screens, a new book over the saved file.
        val after = book(p)
        val snap = after.snapshot.first()
        assertEquals(HideGate.Result(nov29), HideRules.gate(snap.record, snap.today))
        assertNull(after.start(nov29)) // never a replay
        val f = after.finish()!!
        assertTrue(f.firstTime)
        assertEquals(listOf(true, false, true), f.record.results)
        assertEquals(2, f.stats.lastScore)
        assertEquals(1, hideRows().size)
    }

    @Test
    fun theRewardIsPaidOncePerHideAndFinishIsIdempotent() = runBlocking {
        val p = progress()
        val book = book(p)
        book.start(nov29)
        repeat(20) { book.recordBoard(nov29, it % 2 == 0) }
        val f1 = book.finish()!!
        val f2 = book.finish()!!
        assertTrue(f1.firstTime)
        assertFalse(f2.firstTime)
        assertEquals(f1.stats, f2.stats)
        assertEquals(1, p.progress.first().dailyTotal)
        assertEquals(listOf(10), hideRows().map { it.amount })
        // A crash after the save but before the insert: the next finish pays, once.
        withContext(Dispatchers.IO) { db.clearAllTables() }
        book.finish()
        book.finish()
        assertEquals(1, hideRows().size)
    }

    @Test
    fun leavingAtOnceStillPaysTheTenAndCountsTheDay() = runBlocking {
        val book = book()
        book.start(nov29)
        val f = book.finish()!!
        assertEquals(0, f.record.found)
        assertEquals(DailyStats(nov29, nov29, 0, 1, 1), f.stats)
        assertEquals(listOf(10), hideRows().map { it.amount })
    }

    @Test
    fun streakGrowsDayAfterDayAndResetsAfterAGap() = runBlocking {
        val p = progress()
        val book = book(p)
        for (day in 0..2) {
            clock.today = nov29.plusDays(day.toLong())
            clock.nowMs = NOW + day * DAY_MS
            book.start(clock.today)
            assertEquals(day + 1, book.finish()!!.stats.streak)
        }
        clock.today = nov29.plusDays(4) // a day skipped
        clock.nowMs = NOW + 4 * DAY_MS
        book.start(clock.today)
        val f = book.finish()!!
        assertEquals(1, f.stats.streak)
        assertEquals(4, f.stats.total)
        assertEquals(nov29, f.stats.firstDate) // Day 1 stays the first hide
        assertEquals(5, HideRules.dayNumber(f.stats.firstDate, clock.today)) // nov29 = Day 1, dec3 = Day 5
        assertEquals(4, hideRows().size)
    }

    @Test
    fun theHideKeepsItsDateAcrossMidnight() = runBlocking {
        val book = book()
        book.start(nov29)
        book.recordBoard(nov29, true)
        clock.today = nov29.plusDays(1) // midnight passes mid-hide
        book.recordBoard(nov29, true)
        val f = book.finish()!!
        assertEquals(nov29, f.record.date)
        assertEquals(listOf(true, true), f.record.results)
        assertEquals(nov29, f.stats.lastDate)
        // The new day's hide is open now.
        assertNotNull(book.start(nov29.plusDays(1)))
    }

    @Test
    fun theThirdHideFindsTheLeafChameleonAndTodoSlotsNever() = runBlocking {
        val p = progress()
        p.update { it.copy(dailyTotal = 2, dailyLastDate = nov29.minusDays(1), dailyStreak = 2) }
        val book = book(p)
        book.start(nov29)
        val f = book.finish()!!
        assertEquals(listOf("brookesia_micra"), f.newSpecies)
        assertTrue("brookesia_micra" in p.progress.first().foundSpecies)
        // Hide 6 is a TODO slot in content: never awarded.
        p.update { it.copy(dailyTotal = 5, dailyLastDate = nov29) }
        clock.today = nov29.plusDays(1)
        clock.nowMs = NOW + DAY_MS
        book.start(clock.today)
        val six = book.finish()!!
        assertEquals(6, six.stats.total)
        assertEquals(emptyList<String>(), six.newSpecies)
        assertFalse(p.progress.first().foundSpecies.any { it.startsWith("TODO") })
    }

    @Test
    fun squintSpendsThreeFromTheLedger() = runBlocking {
        crickets.ensureInstallGrant()
        val book = book()
        assertTrue(book.spendSquint() is SpendDecision.Allowed)
        assertEquals(3, crickets.balance.first())
    }

    @Test
    fun theLabBookUsesTheSameRulesInMemory() = runBlocking {
        val lab = MemoryHideBook(nov29, TestContent.species.species, DailyStats(lastDate = nov29.minusDays(1), streak = 5, total = 2), crickets = 14)
        assertNotNull(lab.start(nov29))
        assertNull(lab.start(nov29))
        lab.recordBoard(nov29, true)
        val f = lab.finish()!!
        assertEquals(6, f.stats.streak)
        assertEquals(listOf("brookesia_micra"), f.newSpecies)
        assertEquals(24, lab.crickets.first())
        lab.finish()
        assertEquals(24, lab.crickets.first()) // +10 once
        assertTrue(lab.spendSquint() is SpendDecision.Allowed)
        assertEquals(21, lab.crickets.first())
        // Nothing reached the real ledger.
        assertEquals(0, hideRows().size)
    }

    private companion object {
        const val NOW = 1_764_400_000_000L
        const val DAY_MS = 86_400_000L
    }
}
