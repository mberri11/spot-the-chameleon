package com.simobr.spotthechameleon.core.domain

import com.simobr.spotthechameleon.core.domain.hide.HideOverCause
import com.simobr.spotthechameleon.core.domain.hide.HideReducer
import com.simobr.spotthechameleon.core.domain.hide.HideReveal
import com.simobr.spotthechameleon.core.domain.hide.HideRunState
import com.simobr.spotthechameleon.core.domain.hide.HideRunState.Dealing
import com.simobr.spotthechameleon.core.domain.hide.HideRunState.Over
import com.simobr.spotthechameleon.core.domain.hide.HideRunState.Paused
import com.simobr.spotthechameleon.core.domain.hide.HideRunState.Playing
import com.simobr.spotthechameleon.core.domain.hide.HideRunState.Revealing
import com.simobr.spotthechameleon.core.domain.run.RunEvent
import org.junit.Assert.assertEquals
import org.junit.Test

/** L7 + caption 17: 20 boards, 12 s each, no lives, one tap per board, Leave keeps the boards so far. */
class HideRunTest {

    private val r = HideReducer()

    private fun HideRunState.on(vararg events: RunEvent): HideRunState = events.fold(this) { s, e -> r.reduce(s, e) }

    @Test
    fun startsOnBoardOneDealingThenTwelveSeconds() {
        assertEquals(Dealing(1, emptyList()), r.start())
        assertEquals(Playing(1, emptyList(), 12_000), r.start().on(RunEvent.TilesIn))
    }

    @Test
    fun rightTapFoundWrongTapMissedNoLivesLost() {
        val found = r.start().on(RunEvent.TilesIn, RunEvent.TapOdd)
        assertEquals(Revealing(1, listOf(true), HideReveal.FOUND), found)
        val wrong = found.on(RunEvent.RevealDone, RunEvent.TilesIn, RunEvent.TapWrong)
        assertEquals(Revealing(2, listOf(true, false), HideReveal.WRONG), wrong)
        // One tap per board: a second tap during the reveal does nothing.
        assertEquals(wrong, wrong.on(RunEvent.TapOdd, RunEvent.TapWrong))
        assertEquals(Dealing(3, listOf(true, false)), wrong.on(RunEvent.RevealDone))
    }

    @Test
    fun timeOutIsMissedThenTheNextBoard() {
        val s = r.start().on(RunEvent.TilesIn, RunEvent.Tick(11_999))
        assertEquals(Playing(1, emptyList(), 1), s)
        val out = s.on(RunEvent.Tick(1))
        assertEquals(Revealing(1, listOf(false), HideReveal.TIMED_OUT), out)
        assertEquals(Dealing(2, listOf(false)), out.on(RunEvent.RevealDone))
    }

    @Test
    fun twentyBoardsThenOver() {
        var s = r.start()
        repeat(20) { i -> s = s.on(RunEvent.TilesIn, if (i % 4 == 3) RunEvent.TapWrong else RunEvent.TapOdd, RunEvent.RevealDone) }
        assertEquals(HideOverCause.FINISHED, (s as Over).cause)
        assertEquals(20, s.results.size)
        assertEquals(15, s.found)
        assertEquals(s, s.on(RunEvent.TilesIn, RunEvent.TapOdd, RunEvent.Back))
    }

    @Test
    fun backPausesKeepResumesLeaveEndsWithTheBoardsSoFar() {
        val playing = r.start().on(RunEvent.TilesIn, RunEvent.TapOdd, RunEvent.RevealDone, RunEvent.TilesIn, RunEvent.Tick(5_000))
        val paused = playing.on(RunEvent.Back)
        assertEquals(Paused(2, listOf(true), 7_000), paused)
        assertEquals(paused, paused.on(RunEvent.Tick(3_000))) // frozen
        assertEquals(Playing(2, listOf(true), 7_000), paused.on(RunEvent.Keep))
        assertEquals(Over(2, listOf(true), HideOverCause.LEFT), paused.on(RunEvent.Leave))
        assertEquals(Paused(2, listOf(true), 7_000), playing.on(RunEvent.OnPause))
    }

    @Test
    fun backIgnoredWhileDealingAndRevealingNoSecondChance() {
        val dealing = r.start()
        assertEquals(dealing, dealing.on(RunEvent.Back, RunEvent.SecondChanceRewarded))
        val revealing = dealing.on(RunEvent.TilesIn, RunEvent.TapOdd)
        assertEquals(revealing, revealing.on(RunEvent.Back))
    }
}
