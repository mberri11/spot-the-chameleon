package com.simobr.spotthechameleon.core.domain

import com.simobr.spotthechameleon.core.domain.crickets.Crickets
import com.simobr.spotthechameleon.core.domain.crickets.LedgerEntry
import com.simobr.spotthechameleon.core.domain.crickets.LedgerReason
import com.simobr.spotthechameleon.core.domain.run.RunEvent
import com.simobr.spotthechameleon.core.domain.speed.SpeedOverCause
import com.simobr.spotthechameleon.core.domain.speed.SpeedReducer
import com.simobr.spotthechameleon.core.domain.speed.SpeedRecords
import com.simobr.spotthechameleon.core.domain.speed.SpeedRunState
import com.simobr.spotthechameleon.core.domain.speed.SpeedRunState.Dealing
import com.simobr.spotthechameleon.core.domain.speed.SpeedRunState.Over
import com.simobr.spotthechameleon.core.domain.speed.SpeedRunState.Paused
import com.simobr.spotthechameleon.core.domain.speed.SpeedRunState.Playing
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

/** LOGIC L11 Speed: each rule from both sides. */
class SpeedRunTest {

    private val r = SpeedReducer()

    private fun SpeedRunState.on(vararg events: RunEvent): SpeedRunState = events.fold(this) { s, e -> r.reduce(s, e) }

    private val playing = r.start().on(RunEvent.TilesIn)

    @Test
    fun sixtySecondsOnOneClockThatWaitsOnlyForTheFirstDeal() {
        assertEquals(Dealing(0, 60_000), r.start())
        assertEquals(r.start(), r.start().on(RunEvent.Tick(5_000))) // not started yet
        assertEquals(Playing(0, 60_000), playing)
        assertEquals(Playing(0, 59_000), playing.on(RunEvent.Tick(1_000)))
        // A find keeps the same clock: no reset per board.
        assertEquals(Playing(1, 55_000), playing.on(RunEvent.Tick(5_000), RunEvent.TapOdd))
    }

    @Test
    fun clockAtZeroEndsTheRunOneMsBeforeDoesNot() {
        assertEquals(Playing(0, 1), playing.on(RunEvent.Tick(59_999)))
        assertEquals(Over(0, 0, SpeedOverCause.TIME_UP), playing.on(RunEvent.Tick(60_000)))
        assertEquals(Over(0, 0, SpeedOverCause.TIME_UP), playing.on(RunEvent.Tick(90_000)))
    }

    @Test
    fun boardKIsHuntLevelKAndAFindDealsTheNextBoardAtOnce() {
        assertEquals(1, playing.level)
        val three = playing.on(RunEvent.TapOdd, RunEvent.TapOdd)
        assertEquals(Playing(2, 60_000), three) // straight to Playing: no reveal, no deal wait
        assertEquals(3, three.level)
        // A wrong tap stays on the same board.
        assertEquals(3, three.on(RunEvent.TapWrong).level)
    }

    @Test
    fun wrongTapCostsTwoSecondsAndTheClockNeverGoesBelowZero() {
        assertEquals(Playing(0, 58_000), playing.on(RunEvent.TapWrong))
        // 2.001 s left: still playing with 1 ms; exactly 2 s left: over at 0; 1.5 s left: over at 0, not −0.5 s.
        assertEquals(Playing(0, 1), playing.on(RunEvent.Tick(57_999), RunEvent.TapWrong))
        assertEquals(Over(0, 0, SpeedOverCause.TIME_UP), playing.on(RunEvent.Tick(58_000), RunEvent.TapWrong))
        assertEquals(Over(0, 0, SpeedOverCause.TIME_UP), playing.on(RunEvent.Tick(58_500), RunEvent.TapWrong))
    }

    @Test
    fun noLivesAnyNumberOfWrongTapsOnlyCostTime() {
        val s = playing.on(*Array(29) { RunEvent.TapWrong })
        assertEquals(Playing(0, 2_000), s) // 29 wrong taps, still playing
        assertTrue(s.on(RunEvent.TapWrong) is Over)
    }

    @Test
    fun backPausesFreezesKeepResumesLeaveEnds() {
        val paused = playing.on(RunEvent.TapOdd, RunEvent.Tick(10_000), RunEvent.Back)
        assertEquals(Paused(1, 50_000), paused)
        assertEquals(paused, paused.on(RunEvent.Tick(5_000), RunEvent.TapOdd, RunEvent.TapWrong))
        assertEquals(Playing(1, 50_000), paused.on(RunEvent.Keep))
        assertEquals(Over(1, 50_000, SpeedOverCause.LEFT), paused.on(RunEvent.Leave))
        assertEquals(Paused(0, 60_000), playing.on(RunEvent.OnPause))
    }

    @Test
    fun noSecondChanceNoRevealAndOverIsFinal() {
        val over = playing.on(RunEvent.TapOdd, RunEvent.Tick(60_000))
        assertEquals(Over(1, 0, SpeedOverCause.TIME_UP), over)
        assertEquals(over, over.on(RunEvent.SecondChanceRewarded, RunEvent.TilesIn, RunEvent.Keep, RunEvent.TapOdd))
        assertEquals(playing, playing.on(RunEvent.RevealDone, RunEvent.SecondChanceRewarded))
    }

    @Test
    fun cricketsAreFloorOfFoundOverTwoAsSpeedRows() {
        assertEquals(0, Crickets.speedCrickets(0))
        assertEquals(0, Crickets.speedCrickets(1))
        assertEquals(1, Crickets.speedCrickets(2))
        assertEquals(1, Crickets.speedCrickets(3))
        assertEquals(7, Crickets.speedCrickets(15))
        assertNull(Crickets.speedEarn(1, 5))
        assertEquals(LedgerEntry(7, LedgerReason.SPEED, 5), Crickets.speedEarn(15, 5))
        assertEquals("speed", LedgerReason.SPEED.key)
    }

    @Test
    fun speedBestOnlyGrowsWithMoreFound() {
        assertTrue(SpeedRecords.isNewBest(1, 0))
        assertFalse(SpeedRecords.isNewBest(0, 0))
        assertFalse(SpeedRecords.isNewBest(12, 12))
        assertTrue(SpeedRecords.isNewBest(13, 12))
        assertEquals(13, SpeedRecords.best(13, 12))
        assertEquals(12, SpeedRecords.best(4, 12))
    }
}
