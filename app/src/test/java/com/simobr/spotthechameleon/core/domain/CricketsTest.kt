package com.simobr.spotthechameleon.core.domain

import com.simobr.spotthechameleon.core.domain.crickets.Crickets
import com.simobr.spotthechameleon.core.domain.crickets.LedgerEntry
import com.simobr.spotthechameleon.core.domain.crickets.LedgerReason
import com.simobr.spotthechameleon.core.domain.crickets.Mode
import com.simobr.spotthechameleon.core.domain.crickets.Purchase
import com.simobr.spotthechameleon.core.domain.crickets.SpendDecision
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class CricketsTest {

    private val now = 1_000L
    private fun e(amount: Int, reason: LedgerReason) = LedgerEntry(amount, reason, now)
    private val install = e(6, LedgerReason.INSTALL)

    @Test
    fun newInstallStartsWithSixOnce() {
        assertEquals(install, Crickets.installGrant(emptyList(), now))
        assertNull(Crickets.installGrant(listOf(install), now))
        assertEquals(6, Crickets.balance(listOf(install)))
    }

    @Test
    fun emptyLedgerIsZero() {
        assertEquals(0, Crickets.balance(emptyList()))
    }

    @Test
    fun balanceIsTheSumOfTheLedger() {
        val ledger = listOf(install, e(10, LedgerReason.HIDE), e(-3, LedgerReason.SQUINT), e(4, LedgerReason.HUNT_LEVELS))
        assertEquals(17, Crickets.balance(ledger))
    }

    @Test
    fun balanceNeverBelowZero() {
        assertEquals(0, Crickets.balance(listOf(e(-3, LedgerReason.SQUINT))))
    }

    @Test
    fun huntEarnsFloorOfClearedOverTwo() {
        assertNull(Crickets.huntEarn(0, now))
        assertNull(Crickets.huntEarn(1, now))
        assertEquals(e(1, LedgerReason.HUNT_LEVELS), Crickets.huntEarn(2, now))
        assertEquals(e(1, LedgerReason.HUNT_LEVELS), Crickets.huntEarn(3, now))
        assertEquals(e(8, LedgerReason.HUNT_LEVELS), Crickets.huntEarn(16, now)) // 13: 16 cleared → +8
        assertEquals(e(10, LedgerReason.HUNT_LEVELS), Crickets.huntEarn(20, now)) // 14: 20 cleared → +10
    }

    @Test
    fun hideAndRewardedEarnTen() {
        assertEquals(e(10, LedgerReason.HIDE), Crickets.hideEarn(now))
        assertEquals(e(10, LedgerReason.REWARDED), Crickets.rewardedEarn(now))
    }

    @Test
    fun pricesAreSquint3Speed40Wallpaper60() {
        assertEquals(3, Purchase.SQUINT.cost)
        assertEquals(40, Purchase.UNLOCK_SPEED.cost)
        assertEquals(60, Purchase.UNLOCK_WALLPAPER.cost)
    }

    @Test
    fun spendNeedsTheFullPrice() {
        val two = listOf(e(2, LedgerReason.INSTALL))
        val three = listOf(e(3, LedgerReason.INSTALL))
        assertEquals(SpendDecision.TooFewCrickets, Crickets.spend(two, Purchase.SQUINT, now))
        assertEquals(SpendDecision.Allowed(e(-3, LedgerReason.SQUINT)), Crickets.spend(three, Purchase.SQUINT, now))
        val ledger39 = listOf(install, e(33, LedgerReason.REWARDED))
        val ledger40 = listOf(install, e(34, LedgerReason.REWARDED))
        assertEquals(SpendDecision.TooFewCrickets, Crickets.spend(ledger39, Purchase.UNLOCK_SPEED, now))
        assertEquals(SpendDecision.Allowed(e(-40, LedgerReason.UNLOCK_SPEED)), Crickets.spend(ledger40, Purchase.UNLOCK_SPEED, now))
        val ledger59 = listOf(install, e(53, LedgerReason.REWARDED))
        val ledger60 = listOf(install, e(54, LedgerReason.REWARDED))
        assertEquals(SpendDecision.TooFewCrickets, Crickets.spend(ledger59, Purchase.UNLOCK_WALLPAPER, now))
        assertEquals(SpendDecision.Allowed(e(-60, LedgerReason.UNLOCK_WALLPAPER)), Crickets.spend(ledger60, Purchase.UNLOCK_WALLPAPER, now))
    }

    @Test
    fun unlockedModesComeFromUnlockRows() {
        assertEquals(setOf(Mode.HUNT), Crickets.modes(emptyList()))
        assertEquals(setOf(Mode.HUNT), Crickets.modes(listOf(install, e(-3, LedgerReason.SQUINT))))
        assertEquals(setOf(Mode.HUNT, Mode.SPEED), Crickets.modes(listOf(e(-40, LedgerReason.UNLOCK_SPEED))))
        assertEquals(
            setOf(Mode.HUNT, Mode.SPEED, Mode.WALLPAPER),
            Crickets.modes(listOf(e(-40, LedgerReason.UNLOCK_SPEED), e(-60, LedgerReason.UNLOCK_WALLPAPER))),
        )
    }

    @Test
    fun anUnlockedModeCannotBeBoughtAgain() {
        val ledger = listOf(e(200, LedgerReason.REWARDED), e(-40, LedgerReason.UNLOCK_SPEED))
        assertEquals(SpendDecision.AlreadyUnlocked, Crickets.spend(ledger, Purchase.UNLOCK_SPEED, now))
        assertEquals(SpendDecision.AlreadyUnlocked, Crickets.spend(0, setOf(Mode.HUNT, Mode.SPEED), Purchase.UNLOCK_SPEED, now))
    }

    @Test
    fun sumOverloadsAgreeWithTheListRules() {
        assertEquals(0, Crickets.balanceOfSum(-3))
        assertEquals(7, Crickets.balanceOfSum(7))
        assertEquals(SpendDecision.TooFewCrickets, Crickets.spend(2, setOf(Mode.HUNT), Purchase.SQUINT, now))
        assertEquals(SpendDecision.Allowed(e(-3, LedgerReason.SQUINT)), Crickets.spend(3, setOf(Mode.HUNT), Purchase.SQUINT, now))
        assertEquals(setOf(Mode.HUNT, Mode.WALLPAPER), Crickets.modesOf(setOf(LedgerReason.UNLOCK_WALLPAPER)))
        assertNull(Crickets.installGrant(hasInstallRow = true, nowMs = now))
    }

    @Test
    fun reasonKeysRoundTrip() {
        val keys = listOf("install", "hunt_levels", "hide", "rewarded", "squint", "unlock_speed", "unlock_wallpaper")
        assertEquals(keys, LedgerReason.entries.map { it.key })
        LedgerReason.entries.forEach { assertEquals(it, LedgerReason.fromKey(it.key)) }
    }
}
