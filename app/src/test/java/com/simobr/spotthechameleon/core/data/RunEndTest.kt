package com.simobr.spotthechameleon.core.data

import android.app.Application
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.simobr.spotthechameleon.core.ads.RewardedAds
import com.simobr.spotthechameleon.core.data.content.ContentRepository
import com.simobr.spotthechameleon.core.data.crickets.CricketsRepository
import com.simobr.spotthechameleon.core.data.db.ChameleonDatabase
import com.simobr.spotthechameleon.core.data.di.DataModule
import com.simobr.spotthechameleon.core.data.progress.Progress
import com.simobr.spotthechameleon.core.data.progress.ProgressRepository
import com.simobr.spotthechameleon.core.data.run.RunEnd
import com.simobr.spotthechameleon.core.data.store.JsonFileSerializer
import com.simobr.spotthechameleon.core.domain.FakeClock
import com.simobr.spotthechameleon.core.domain.ads.AdPolicy
import com.simobr.spotthechameleon.core.domain.crickets.LedgerEntry
import com.simobr.spotthechameleon.core.domain.crickets.LedgerReason
import com.simobr.spotthechameleon.core.domain.run.OverCause
import com.simobr.spotthechameleon.core.domain.run.RunResult
import com.simobr.spotthechameleon.core.domain.run.RunState
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder
import org.junit.runner.RunWith
import org.robolectric.annotation.Config
import java.time.LocalDate

/** P07 run end: one record per run (after Second chance is used or declined), L9 species, L6 offer. */
@RunWith(AndroidJUnit4::class)
@Config(sdk = [36], application = Application::class)
class RunEndTest {

    @get:Rule
    val tmp = TemporaryFolder()

    private val today = LocalDate.of(2026, 12, 10)
    private val clock = FakeClock(NOW, today)
    private val app = ApplicationProvider.getApplicationContext<Application>()
    private val db = Room.inMemoryDatabaseBuilder(app, ChameleonDatabase::class.java).build()
    private val crickets = CricketsRepository(db, clock)
    private val progress by lazy {
        val file = tmp.newFolder().resolve(Progress.FILE)
        ProgressRepository(DataModule.jsonStore(Dispatchers.IO, JsonFileSerializer(Progress.serializer(), Progress())) { file })
    }

    /** Stands in for AdMob + UMP (P12). */
    private class Ads(var consent: Boolean, var loaded: Boolean) : RewardedAds {
        override fun canRequestAds() = consent
        override fun isLoaded() = loaded
        override suspend fun show() = loaded
    }

    private val ads = Ads(consent = true, loaded = false)
    private val runEnd by lazy { RunEnd(progress, crickets, ContentRepository(app), ads, AdPolicy(clock), CoroutineScope(Dispatchers.Default)) }

    @After
    fun close() = db.close()

    private fun over(level: Int, eye: Double?, secondChanceUsed: Boolean = false) =
        RunResult(RunState.Over(level, 0, secondChanceUsed, OverCause.NO_LIVES), eye)

    private fun saved() = runBlocking { progress.progress.first() }
    private fun huntRows() = runBlocking { crickets.entries.first().filter { it.reason == LedgerReason.HUNT_LEVELS } }

    @Test
    fun installHasTheStarterVeiledFoundAndEquipped() {
        assertEquals(setOf("veiled"), saved().foundSpecies)
        assertEquals("veiled", saved().equipped)
    }

    @Test
    fun noSecondChanceRecordsAtOnceAndNeverTwice() = runBlocking {
        val o = runEnd.over(over(level = 17, eye = 3.7))
        assertFalse(o.secondChance) // until P12 nothing is loaded: the button is hidden
        assertEquals(8, o.crickets)
        assertEquals(listOf(LedgerEntry(8, LedgerReason.HUNT_LEVELS, NOW)), huntRows())
        assertEquals(17, saved().bestLevel)
        assertEquals(3.7f, saved().bestEye)
        runEnd.decline().join() // 13 left: already recorded
        assertEquals(1, huntRows().size)
    }

    @Test
    fun secondChanceOfferedWaitsForDeclineThenRecordsOnce() = runBlocking {
        ads.loaded = true
        val o = runEnd.over(over(level = 21, eye = 2.6))
        assertTrue(o.secondChance)
        assertEquals(emptyList<LedgerEntry>(), huntRows())
        assertEquals(0, saved().bestLevel)
        runEnd.decline().join()
        runEnd.decline().join()
        assertEquals(listOf(LedgerEntry(10, LedgerReason.HUNT_LEVELS, NOW)), huntRows())
        assertEquals(21, saved().bestLevel)
        assertEquals(2.6f, saved().bestEye)
    }

    @Test
    fun takingSecondChanceRecordsOnlyTheFinalRunEnd() = runBlocking {
        ads.loaded = true
        runEnd.over(over(level = 9, eye = 4.0))
        runEnd.takeSecondChance().join()
        runEnd.decline().join() // 13 is popped after the reward: nothing to write
        assertEquals(emptyList<LedgerEntry>(), huntRows())
        val final = runEnd.over(over(level = 12, eye = 3.1, secondChanceUsed = true))
        assertFalse(final.secondChance) // once per run
        assertEquals(listOf(LedgerEntry(5, LedgerReason.HUNT_LEVELS, NOW)), huntRows())
        assertEquals(12, saved().bestLevel)
        runEnd.decline().join()
        assertEquals(1, huntRows().size)
    }

    @Test
    fun dailyCapOrNoConsentHidesSecondChance() = runBlocking {
        ads.loaded = true
        progress.update { it.copy(rewardedToday = 5, rewardedDate = today) }
        assertFalse(runEnd.over(over(level = 5, eye = 6.0)).secondChance)
        progress.update { it.copy(rewardedToday = 4) }
        ads.consent = false
        assertFalse(runEnd.over(over(level = 5, eye = 6.0)).secondChance)
    }

    @Test
    fun newBestComparesWithTheStoredBestsBeforeTheRun() = runBlocking {
        progress.update { it.copy(bestLevel = 19, bestEye = 2.8f) }
        val o13 = runEnd.over(over(level = 17, eye = 3.7))
        assertFalse(o13.improved.any)
        assertEquals(19, o13.before.level)
        val o14 = runEnd.over(over(level = 21, eye = 2.6))
        assertTrue(o14.improved.level && o14.improved.eye)
        assertEquals(19, o14.before.level)
        assertEquals(2.8f, o14.before.eye)
        assertEquals(21, saved().bestLevel)
    }

    @Test
    fun speciesAreFoundAtTheRunEndOnceAndQueuedLowestFirst() = runBlocking {
        assertEquals(emptyList<String>(), runEnd.over(over(level = 3, eye = 9.0)).newSpecies) // veiled: the starter
        assertEquals(listOf("panther"), runEnd.over(over(level = 7, eye = 9.0)).newSpecies)
        assertEquals(setOf("veiled", "panther"), saved().foundSpecies)
        assertEquals(emptyList<String>(), runEnd.over(over(level = 8, eye = 9.0)).newSpecies)
        assertEquals(listOf("jacksons"), runEnd.over(over(level = 9, eye = 9.0)).newSpecies)
    }

    @Test
    fun aHideSpeciesWhoseCountIsMetIsCaughtUpAtAHuntRunEnd() = runBlocking {
        progress.update { it.copy(dailyTotal = 3) }
        assertEquals(listOf("brookesia_micra"), runEnd.over(over(level = 2, eye = 9.0)).newSpecies)
    }

    @Test
    fun theStoredBestLevelCountsForSpeciesEvenOnAShortRun() = runBlocking {
        progress.update { it.copy(bestLevel = 6) } // e.g. a best stored before species were awarded
        assertEquals(listOf("panther"), runEnd.over(over(level = 1, eye = null)).newSpecies)
    }

    private companion object {
        const val NOW = 1_765_400_000_000L
    }
}
