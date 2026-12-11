package com.simobr.spotthechameleon.core.data

import android.app.Application
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.simobr.spotthechameleon.core.data.crickets.CricketsRepository
import com.simobr.spotthechameleon.core.data.db.ChameleonDatabase
import com.simobr.spotthechameleon.core.data.di.DataModule
import com.simobr.spotthechameleon.core.data.progress.Progress
import com.simobr.spotthechameleon.core.data.progress.ProgressRepository
import com.simobr.spotthechameleon.core.data.run.SpeedEnd
import com.simobr.spotthechameleon.core.data.run.SpeedOutcome
import com.simobr.spotthechameleon.core.data.store.JsonFileSerializer
import com.simobr.spotthechameleon.core.domain.FakeClock
import com.simobr.spotthechameleon.core.domain.crickets.LedgerReason
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder
import org.junit.runner.RunWith
import org.robolectric.annotation.Config
import java.time.LocalDate

/** L11 run end: speedBest (default 0, old files read fine) and floor(found ÷ 2) "speed" crickets, once per run. */
@RunWith(AndroidJUnit4::class)
@Config(sdk = [36], application = Application::class)
class SpeedEndTest {

    @get:Rule
    val tmp = TemporaryFolder()

    private val clock = FakeClock(NOW, LocalDate.of(2026, 12, 11))
    private val app = ApplicationProvider.getApplicationContext<Application>()
    private val db = Room.inMemoryDatabaseBuilder(app, ChameleonDatabase::class.java).build()
    private val crickets = CricketsRepository(db, clock)
    private val file by lazy { tmp.newFolder().resolve(Progress.FILE) }
    private val progress by lazy {
        ProgressRepository(DataModule.jsonStore(Dispatchers.IO, JsonFileSerializer(Progress.serializer(), Progress())) { file })
    }
    private val end by lazy { SpeedEnd(progress, crickets) }

    @After
    fun close() = db.close()

    private fun speedRows() = runBlocking { crickets.entries.first().filter { it.reason == LedgerReason.SPEED }.map { it.amount } }

    @Test
    fun anOldFileWithoutSpeedBestReadsAsZero() = runBlocking {
        file.writeText("""{"bestLevel":12,"bestEye":3.7}""")
        val p = progress.progress.first()
        assertEquals(0, p.speedBest)
        assertEquals(12, p.bestLevel)
    }

    @Test
    fun aRunWritesSpeedBestAndItsCricketsOnce() = runBlocking {
        assertEquals(SpeedOutcome(found = 13, before = 0, newBest = true, crickets = 6), end.over(13))
        assertEquals(13, progress.progress.first().speedBest)
        assertEquals(listOf(6), speedRows())
        // A worse run: best kept, not a new best, still paid.
        assertEquals(SpeedOutcome(found = 5, before = 13, newBest = false, crickets = 2), end.over(5))
        assertEquals(13, progress.progress.first().speedBest)
        assertEquals(listOf(6, 2), speedRows())
        // A tie is not a new best; one find earns nothing.
        assertEquals(false, end.over(13).newBest)
        assertEquals(SpeedOutcome(found = 1, before = 13, newBest = false, crickets = 0), end.over(1))
        assertEquals(listOf(6, 2, 6), speedRows())
        assertEquals(end.outcome.value, SpeedOutcome(1, 13, false, 0))
    }

    @Test
    fun speedNeverTouchesHuntBestsOrSpecies() = runBlocking {
        end.over(40)
        val p = progress.progress.first()
        assertEquals(0, p.bestLevel)
        assertEquals(null, p.bestEye)
        assertEquals(setOf(Progress.STARTER_SPECIES), p.foundSpecies)
    }

    private companion object {
        const val NOW = 1_765_400_000_000L
    }
}
