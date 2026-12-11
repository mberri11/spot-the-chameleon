package com.simobr.spotthechameleon.feature.crickets

import com.simobr.spotthechameleon.feature.crickets.state.LockedModeUiState
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

/** 22: Unlock is enabled only when not owned and the balance reaches the price. */
class LockedModeStateTest {

    @Test
    fun shortOf40CannotUnlock() {
        val s = LockedModeUiState(balance = 39, price = 40, owned = false)
        assertFalse(s.canUnlock)
        assertEquals(1, s.toGo)
        assertEquals(39, s.shown)
    }

    @Test
    fun fortyUnlocks() {
        assertTrue(LockedModeUiState(balance = 40, price = 40, owned = false).canUnlock)
    }

    @Test
    fun ownedNeverUnlocksAgainAndTheBarStopsFull() {
        val s = LockedModeUiState(balance = 90, price = 40, owned = true)
        assertFalse(s.canUnlock)
        assertEquals(0, s.toGo)
        assertEquals(40, s.shown)
    }
}
