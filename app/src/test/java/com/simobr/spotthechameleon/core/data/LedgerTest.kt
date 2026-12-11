package com.simobr.spotthechameleon.core.data

import android.app.Application
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.simobr.spotthechameleon.core.data.crickets.CricketsRepository
import com.simobr.spotthechameleon.core.data.db.ChameleonDatabase
import com.simobr.spotthechameleon.core.data.db.LedgerEntity
import com.simobr.spotthechameleon.core.domain.FakeClock
import com.simobr.spotthechameleon.core.domain.crickets.LedgerEntry
import com.simobr.spotthechameleon.core.domain.crickets.LedgerReason
import com.simobr.spotthechameleon.core.domain.crickets.Mode
import com.simobr.spotthechameleon.core.domain.crickets.Purchase
import com.simobr.spotthechameleon.core.domain.crickets.SpendDecision
import com.simobr.spotthechameleon.core.domain.run.OverCause
import com.simobr.spotthechameleon.core.domain.run.RunState
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.annotation.Config
import java.time.LocalDate

/** In-memory Room: the ledger is insert-only, balance = SUM, never negative, spends are atomic. */
@RunWith(AndroidJUnit4::class)
@Config(sdk = [36], application = Application::class)
class LedgerTest {

    private val db = Room.inMemoryDatabaseBuilder(
        ApplicationProvider.getApplicationContext<Application>(),
        ChameleonDatabase::class.java,
    ).build()
    private val clock = FakeClock(NOW, LocalDate.of(2026, 12, 9))
    private val repo = CricketsRepository(db, clock)

    @After
    fun close() = db.close()

    private fun balance() = runBlocking { repo.balance.first() }
    private fun entries() = runBlocking { repo.entries.first() }

    @Test
    fun emptyLedgerHasBalanceZeroAndOnlyHunt() = runBlocking {
        assertEquals(0, repo.balance.first())
        assertEquals(setOf(Mode.HUNT), repo.modes.first())
    }

    @Test
    fun installPlusSixIsInsertedOnce() = runBlocking {
        assertTrue(repo.ensureInstallGrant())
        assertFalse(repo.ensureInstallGrant())
        assertEquals(listOf(LedgerEntry(6, LedgerReason.INSTALL, NOW)), entries())
        assertEquals(6, balance())
    }

    @Test
    fun concurrentInstallGrantsStillInsertOneRow() = runBlocking {
        val results = List(8) { async(Dispatchers.IO) { repo.ensureInstallGrant() } }.awaitAll()
        assertEquals(1, results.count { it })
        assertEquals(1, entries().count { it.reason == LedgerReason.INSTALL })
    }

    @Test
    fun balanceIsTheSumOfEveryRow() = runBlocking {
        repo.ensureInstallGrant()
        repo.earnHide()
        repo.earnRewarded()
        assertEquals(LedgerEntry(8, LedgerReason.HUNT_LEVELS, NOW), repo.earnHunt(RunState.Over(17, 0, false, OverCause.NO_LIVES)))
        assertEquals(6 + 10 + 10 + 8, balance())
    }

    @Test
    fun aHuntRunThatClearsUnderTwoLevelsWritesNoRow() = runBlocking {
        assertNull(repo.earnHunt(RunState.Over(2, 0, false, OverCause.NO_LIVES)))
        assertTrue(entries().isEmpty())
    }

    @Test
    fun cannotOverspend() = runBlocking {
        repo.ensureInstallGrant() // 6
        assertTrue(repo.spend(Purchase.SQUINT) is SpendDecision.Allowed)
        assertTrue(repo.spend(Purchase.SQUINT) is SpendDecision.Allowed)
        assertEquals(SpendDecision.TooFewCrickets, repo.spend(Purchase.SQUINT))
        assertEquals(SpendDecision.TooFewCrickets, repo.spend(Purchase.UNLOCK_SPEED))
        assertEquals(0, balance())
        assertEquals(3, entries().size)
    }

    @Test
    fun concurrentSpendsNeverGoNegative() = runBlocking {
        repo.ensureInstallGrant() // 6 = two Squints
        val results = List(10) { async(Dispatchers.IO) { repo.spend(Purchase.SQUINT) } }.awaitAll()
        assertEquals(2, results.count { it is SpendDecision.Allowed })
        assertEquals(0, balance())
    }

    @Test
    fun unlockIsOneRowAndCannotBeBoughtTwice() = runBlocking {
        repeat(6) { repo.earnRewarded() } // 60
        val bought = repo.spend(Purchase.UNLOCK_SPEED)
        assertEquals(SpendDecision.Allowed(LedgerEntry(-40, LedgerReason.UNLOCK_SPEED, NOW)), bought)
        assertEquals(setOf(Mode.HUNT, Mode.SPEED), repo.modes.first())
        assertEquals(SpendDecision.AlreadyUnlocked, repo.spend(Purchase.UNLOCK_SPEED))
        assertEquals(20, balance())
    }

    @Test
    fun speedRunEarnsFloorHalfAsSpeedRows() = runBlocking {
        assertEquals(null, repo.earnSpeed(1))
        assertEquals(LedgerEntry(6, LedgerReason.SPEED, NOW), repo.earnSpeed(13))
        assertEquals(6, balance())
    }

    /** The debug build's +10 (a "debug" row): counts in SUM, so it can buy Speed; never an earn, spend or unlock. */
    @Test
    fun anUnknownRowCountsInTheBalanceOnlyAndCanPayForSpeed() = runBlocking {
        repeat(4) { db.ledgerDao().insert(LedgerEntity(amount = 10, reason = "debug", timeMs = NOW)) }
        assertEquals(40, balance())
        assertEquals(emptyList<LedgerEntry>(), entries())
        assertEquals(setOf(Mode.HUNT), repo.modes.first())
        assertTrue(repo.spend(Purchase.UNLOCK_SPEED) is SpendDecision.Allowed)
        assertEquals(0, balance())
        assertEquals(setOf(Mode.HUNT, Mode.SPEED), repo.modes.first())
    }

    private companion object {
        const val NOW = 1_765_000_000_000L
    }
}
