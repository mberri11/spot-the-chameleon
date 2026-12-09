package com.simobr.spotthechameleon.core.domain

import com.simobr.spotthechameleon.core.domain.run.ExitTarget
import com.simobr.spotthechameleon.core.domain.run.OverCause
import com.simobr.spotthechameleon.core.domain.run.RevealCause
import com.simobr.spotthechameleon.core.domain.run.RunEvent
import com.simobr.spotthechameleon.core.domain.run.RunReducer
import com.simobr.spotthechameleon.core.domain.run.RunState
import com.simobr.spotthechameleon.core.domain.run.RunState.Dealing
import com.simobr.spotthechameleon.core.domain.run.RunState.Exited
import com.simobr.spotthechameleon.core.domain.run.RunState.Over
import com.simobr.spotthechameleon.core.domain.run.RunState.Paused
import com.simobr.spotthechameleon.core.domain.run.RunState.Playing
import com.simobr.spotthechameleon.core.domain.run.RunState.Revealing
import org.junit.Assert.assertEquals
import org.junit.Assert.assertSame
import org.junit.Test

/** One test per row of LOGIC L8 (plus the 07/09/13 caption rules the rows rely on). */
class RunReducerTest {

    private val levels = TestContent.levelTable
    private val reducer = RunReducer(levels)

    private fun RunState.on(vararg events: RunEvent): RunState = events.fold(this) { s, e -> reducer.reduce(s, e) }
    private fun fullMs(level: Int) = levels.spec(level).timeS * 1000L

    @Test
    fun runStartsDealingLevel1WithThreeLives() {
        assertEquals(Dealing(level = 1, lives = 3, secondChanceUsed = false), reducer.start())
    }

    @Test
    fun dealingTilesInStartsPlayingWithTheLevelsFullTime() {
        assertEquals(Playing(4, 3, false, fullMs(4)), Dealing(4, 3, false).on(RunEvent.TilesIn))
        assertEquals(Playing(9, 3, false, fullMs(9)), Dealing(9, 3, false).on(RunEvent.TilesIn))
    }

    @Test
    fun dealingIgnoresTimeAndTaps() {
        val s = Dealing(4, 3, false)
        assertSame(s, s.on(RunEvent.Tick(fullMs(4) * 2)))
        assertSame(s, s.on(RunEvent.TapOdd))
    }

    @Test
    fun playingTapOddRevealsThenDealsNextLevel() {
        val revealing = Playing(5, 2, false, 3_000).on(RunEvent.TapOdd)
        assertEquals(Revealing(5, 2, false, RevealCause.FOUND), revealing)
        assertEquals(Dealing(6, 2, false), revealing.on(RunEvent.RevealDone))
    }

    @Test
    fun playingTapWrongWithLivesLeftKeepsPlayingAndTheTimerRunning() {
        assertEquals(Playing(5, 2, false, 3_000), Playing(5, 3, false, 3_000).on(RunEvent.TapWrong))
        assertEquals(Playing(5, 1, false, 3_000), Playing(5, 2, false, 3_000).on(RunEvent.TapWrong))
    }

    @Test
    fun playingTapWrongOnLastLifeIsOver() {
        assertEquals(Over(5, 0, false, OverCause.NO_LIVES), Playing(5, 1, false, 3_000).on(RunEvent.TapWrong))
    }

    @Test
    fun playingTickCountsDownAndTimeoutIsOneMsPastTheEdge() {
        assertEquals(Playing(5, 3, false, 1), Playing(5, 3, false, 1_000).on(RunEvent.Tick(999)))
        assertEquals(
            Revealing(5, 2, false, RevealCause.TIMED_OUT),
            Playing(5, 3, false, 1_000).on(RunEvent.Tick(1_000)),
        )
    }

    @Test
    fun timeoutWithLivesLeftDealsTheSameLevel() {
        val s = Playing(7, 2, false, 500).on(RunEvent.Tick(500), RunEvent.RevealDone)
        assertEquals(Dealing(7, 1, false), s)
    }

    @Test
    fun timeoutOnLastLifeRevealsThenIsOver() {
        val revealing = Playing(7, 1, false, 500).on(RunEvent.Tick(600))
        assertEquals(Revealing(7, 0, false, RevealCause.TIMED_OUT), revealing)
        assertEquals(Over(7, 0, false, OverCause.NO_LIVES), revealing.on(RunEvent.RevealDone))
    }

    @Test
    fun playingBackPausesWithTheTimerFrozen() {
        val paused = Playing(5, 3, false, 4_200).on(RunEvent.Back)
        assertEquals(Paused(5, 3, false, 4_200), paused)
        assertSame(paused, paused.on(RunEvent.Tick(10_000)))
    }

    @Test
    fun pausedKeepResumesWhereItStopped() {
        assertEquals(Playing(5, 3, false, 4_200), Paused(5, 3, false, 4_200).on(RunEvent.Keep))
    }

    @Test
    fun pausedLeaveIsOver() {
        assertEquals(Over(5, 3, false, OverCause.LEFT), Paused(5, 3, false, 4_200).on(RunEvent.Leave))
    }

    @Test
    fun playingOnPausePausesWithTheTimerFrozen() {
        val paused = Playing(5, 3, false, 4_200).on(RunEvent.OnPause)
        assertEquals(Paused(5, 3, false, 4_200), paused)
        assertSame(paused, paused.on(RunEvent.Tick(10_000)))
    }

    @Test
    fun backIsIgnoredDuringTheReveal() {
        val s = Revealing(5, 3, false, RevealCause.FOUND)
        assertSame(s, s.on(RunEvent.Back))
    }

    @Test
    fun overSecondChanceDealsTheSameLevelWithOneLifeOncePerRun() {
        val dealing = Over(12, 0, false, OverCause.NO_LIVES).on(RunEvent.SecondChanceRewarded)
        assertEquals(Dealing(12, 1, true), dealing)
        assertEquals(Playing(12, 1, true, fullMs(12)), dealing.on(RunEvent.TilesIn)) // full timer
        val overAgain = Over(12, 0, true, OverCause.NO_LIVES)
        assertSame(overAgain, overAgain.on(RunEvent.SecondChanceRewarded))
    }

    @Test
    fun overHuntAgainOrHomeExitsToTheTarget() {
        for (target in ExitTarget.entries) {
            assertEquals(Exited(12, 0, true, target), Over(12, 0, true, OverCause.NO_LIVES).on(RunEvent.Exit(target)))
        }
    }

    @Test
    fun levelsClearedIsLastLevelMinusOne() {
        assertEquals(16, Over(17, 0, false, OverCause.NO_LIVES).levelsCleared)
    }

    @Test
    fun fullRunThroughTheMachine() {
        val end = reducer.start().on(
            RunEvent.TilesIn, RunEvent.TapOdd, RunEvent.RevealDone, // level 1 found
            RunEvent.TilesIn, RunEvent.TapWrong, RunEvent.TapOdd, RunEvent.RevealDone, // level 2, 2 lives
            RunEvent.TilesIn, RunEvent.Tick(fullMs(3)), RunEvent.RevealDone, // level 3 timeout, 1 life
            RunEvent.TilesIn, RunEvent.TapWrong, // level 3, last life
        )
        assertEquals(Over(3, 0, false, OverCause.NO_LIVES), end)
    }
}
