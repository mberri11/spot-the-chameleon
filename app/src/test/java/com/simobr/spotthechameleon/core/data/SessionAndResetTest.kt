package com.simobr.spotthechameleon.core.data

import android.app.Application
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.simobr.spotthechameleon.core.data.crickets.CricketsRepository
import com.simobr.spotthechameleon.core.data.db.ChameleonDatabase
import com.simobr.spotthechameleon.core.data.di.DataModule
import com.simobr.spotthechameleon.core.data.onboarding.Onboarding
import com.simobr.spotthechameleon.core.data.progress.Progress
import com.simobr.spotthechameleon.core.data.progress.ProgressRepository
import com.simobr.spotthechameleon.core.data.reset.ResetProgress
import com.simobr.spotthechameleon.core.data.session.SessionTracker
import com.simobr.spotthechameleon.core.data.settings.Settings
import com.simobr.spotthechameleon.core.data.settings.SettingsRepository
import com.simobr.spotthechameleon.core.data.store.JsonFileSerializer
import com.simobr.spotthechameleon.core.domain.FakeClock
import com.simobr.spotthechameleon.core.domain.ads.AdPolicy
import com.simobr.spotthechameleon.core.domain.crickets.LedgerEntry
import com.simobr.spotthechameleon.core.domain.crickets.LedgerReason
import com.simobr.spotthechameleon.core.domain.crickets.Mode
import com.simobr.spotthechameleon.core.domain.crickets.Purchase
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

@RunWith(AndroidJUnit4::class)
@Config(sdk = [36], application = Application::class)
class SessionAndResetTest {

    @get:Rule
    val tmp = TemporaryFolder()

    private val clock = FakeClock(NOW, LocalDate.of(2026, 12, 9))
    private val db = Room.inMemoryDatabaseBuilder(
        ApplicationProvider.getApplicationContext<Application>(),
        ChameleonDatabase::class.java,
    ).build()
    private val crickets = CricketsRepository(db, clock)
    private val progress by lazy {
        val file = tmp.newFolder().resolve(Progress.FILE)
        ProgressRepository(DataModule.jsonStore(Dispatchers.IO, JsonFileSerializer(Progress.serializer(), Progress())) { file })
    }
    private val settings by lazy {
        val file = tmp.newFolder().resolve(Settings.FILE)
        SettingsRepository(DataModule.jsonStore(Dispatchers.IO, JsonFileSerializer(Settings.serializer(), Settings())) { file })
    }

    private val scope = CoroutineScope(Dispatchers.Default)
    private val tracker by lazy { SessionTracker(progress, AdPolicy(clock), clock, scope) }

    /** foreground() and wait for its session write. */
    private fun foreground() = runBlocking { tracker.foreground()?.join() }

    @After
    fun close() = db.close()

    private fun sessions() = runBlocking { progress.progress.first().sessions }

    // ---- sessions ------------------------------------------------------------------------

    @Test
    fun coldStartIsASession() {
        foreground()
        assertEquals(1, sessions())
    }

    @Test
    fun returnUnder30MinIsTheSameSession() {
        foreground()
        tracker.background()
        clock.nowMs += 30 * MIN - 1
        foreground()
        assertEquals(1, sessions())
    }

    @Test
    fun returnAfter30MinIsANewSession() {
        foreground()
        tracker.background()
        clock.nowMs += 30 * MIN
        foreground()
        assertEquals(2, sessions())
    }

    @Test
    fun eachBackgroundGapIsMeasuredOnItsOwn() {
        foreground() // 1
        repeat(3) {
            tracker.background()
            clock.nowMs += 20 * MIN
            foreground() // 20 min gaps never add up
        }
        assertEquals(1, sessions())
    }

    // ---- reset -------------------------------------------------------------------------------

    @Test
    fun resetIsAFreshInstallThatSkipsOnboardingAndKeepsSettingsAndAdPacing() = runBlocking {
        crickets.ensureInstallGrant()
        repeat(6) { crickets.earnRewarded() }
        crickets.spend(Purchase.UNLOCK_SPEED)
        progress.update {
            it.copy(
                bestLevel = 21,
                bestEye = 2.6f,
                foundSpecies = setOf("veiled", "panther"),
                equipped = "panther",
                dailyLastDate = LocalDate.of(2026, 12, 8),
                dailyLastScore = 17,
                dailyStreak = 5,
                dailyTotal = 41,
                sessions = 9,
                runsSinceInterstitial = 2,
                rewardedToday = 5,
                rewardedDate = LocalDate.of(2026, 12, 9),
                lastFullScreenAdAt = 123_456L,
                onboarded = true,
            )
        }
        settings.setSound(false)
        settings.setBrightnessBoost(true)
        val settingsBefore = settings.settings.first()

        ResetProgress(db, progress, crickets, Dispatchers.IO).invoke()

        assertEquals(listOf(LedgerEntry(6, LedgerReason.INSTALL, NOW)), crickets.entries.first())
        assertEquals(6, crickets.balance.first())
        assertEquals(setOf(Mode.HUNT), crickets.modes.first())
        val expected = Progress(
            onboarded = true,
            sessions = 9,
            runsSinceInterstitial = 2,
            rewardedToday = 5,
            rewardedDate = LocalDate.of(2026, 12, 9),
            lastFullScreenAdAt = 123_456L,
        )
        assertEquals(expected, progress.progress.first())
        assertEquals(setOf("veiled"), progress.progress.first().foundSpecies) // the starter stays found
        assertEquals("veiled", progress.progress.first().equipped)
        assertEquals(settingsBefore, settings.settings.first())
    }

    /** P11 fixes: onboarded lives in Progress; reset keeps it, so 01 / 02 never come back. */
    @Test
    fun resetKeepsOnboardedSoOnboardingStaysDone() = runBlocking {
        val onboarding = Onboarding(progress)
        onboarding.finish()
        progress.update { it.copy(bestLevel = 7) }
        ResetProgress(db, progress, crickets, Dispatchers.IO).invoke()
        assertTrue(progress.progress.first().onboarded)
        assertFalse(onboarding.active.first())
        assertEquals(0, progress.progress.first().bestLevel)
    }

    @Test
    fun aFreshInstallHasTheStarterFoundAndEquipped() = runBlocking {
        assertEquals(setOf("veiled"), progress.progress.first().foundSpecies)
        assertEquals("veiled", progress.progress.first().equipped)
    }

    @Test
    fun anOldFileWithoutTheStarterGetsItAtAppStartOnce() = runBlocking {
        progress.update { it.copy(foundSpecies = setOf("panther")) } // written by an earlier build
        progress.ensureStarterSpecies()
        progress.ensureStarterSpecies()
        assertEquals(setOf("panther", "veiled"), progress.progress.first().foundSpecies)
    }

    private companion object {
        const val NOW = 1_765_000_000_000L
        const val MIN = 60_000L
    }
}
