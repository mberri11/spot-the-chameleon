package com.simobr.spotthechameleon.feature.play

import com.simobr.spotthechameleon.core.domain.TestContent
import com.simobr.spotthechameleon.core.domain.board.BoardGenerator
import com.simobr.spotthechameleon.core.domain.run.BoardSeeds
import com.simobr.spotthechameleon.core.domain.speed.SpeedReducer
import com.simobr.spotthechameleon.feature.play.state.PauseReason
import com.simobr.spotthechameleon.feature.play.state.Phase
import com.simobr.spotthechameleon.feature.play.state.PlayEvent
import com.simobr.spotthechameleon.feature.play.state.PlayFeedback
import com.simobr.spotthechameleon.feature.play.state.PlayMessage
import com.simobr.spotthechameleon.feature.play.state.SpeedSession
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

/** Speed (L11) on the play screen: one clock, board k = level k from the run seed, a find deals at once. */
class SpeedSessionTest {

    private val levels = TestContent.levelTable
    private val generator = BoardGenerator(levels)
    private val feedback = mutableListOf<PlayFeedback>()

    private fun TestScope.session(seed: Long = 42) =
        SpeedSession(SpeedReducer(), generator, levels, seed, this) { feedback += it }

    private fun SpeedSession.ms(ms: Long) = onFrame(ms * NANOS)

    private fun SpeedSession.odd() = state.value.board.oddIndex

    private fun SpeedSession.wrong() = (0 until state.value.board.grid * state.value.board.grid).first { it != odd() }

    @Test
    fun boardKIsLevelKFromTheRunSeedAndTheClockIsSixtySeconds() = runTest {
        val s = session(seed = 7)
        assertEquals(generator.makeBoard(BoardSeeds.rng(7, 0), 1), s.state.value.board)
        assertTrue(s.state.value.clock)
        assertEquals(60_000L, s.state.value.boardTimeMs)
        assertEquals(Phase.DEALING, s.state.value.phase)
        s.ms(1_000)
        assertEquals(60_000L, s.remainingMs.value) // waits for the first deal
        s.onDealt()
        s.ms(1_500)
        assertEquals(58_500L, s.remainingMs.value)
    }

    @Test
    fun aFindDealsTheNextLevelAtOnceOnTheSameClock() = runTest {
        val s = session(seed = 7)
        s.onDealt()
        s.ms(3_000)
        s.onTileDown(s.odd())
        assertEquals(Phase.PLAYING, s.state.value.phase) // no reveal, no deal
        assertEquals(2, s.state.value.level)
        assertEquals(generator.makeBoard(BoardSeeds.rng(7, 1), 2), s.state.value.board)
        assertEquals(PlayMessage.FoundSoFar(1), s.state.value.message)
        assertEquals(57_000L, s.remainingMs.value)
        s.onDealt() // a later deal callback changes nothing
        s.ms(1_000)
        assertEquals(56_000L, s.remainingMs.value)
        assertEquals(PlayFeedback.FOUND, feedback.last())
    }

    @Test
    fun aWrongTapShakesAndCostsTwoSecondsOnTheSameBoard() = runTest {
        val s = session()
        s.onDealt()
        val board = s.state.value.board
        s.onTileDown(s.wrong())
        assertEquals(58_000L, s.remainingMs.value)
        assertEquals(board, s.state.value.board)
        assertEquals(PlayMessage.Penalty(2), s.state.value.message)
        assertEquals(1, s.state.value.wrong?.serial)
        assertEquals(PlayFeedback.WRONG, feedback.last())
    }

    @Test
    fun theClockEndsTheRunWithTicksAtThreeTwoOne() = runTest {
        val s = session()
        s.onDealt()
        s.onTileDown(s.odd())
        s.onTileDown(s.odd())
        feedback.clear()
        repeat(590) { s.ms(100) } // 1 s left
        assertEquals(listOf(PlayFeedback.TICK, PlayFeedback.TICK, PlayFeedback.TICK_HIGH), feedback)
        s.ms(1_000)
        assertEquals(Phase.OVER, s.state.value.phase)
        assertEquals(0L, s.remainingMs.value)
        assertEquals(2, s.found)
        assertEquals(PlayEvent.RUN_OVER, s.events.first())
        s.onTileDown(s.odd())
        assertEquals(2, s.found)
    }

    @Test
    fun backPausesWithTheClockFrozenAndLeaveEndsWithTheScoreSoFar() = runTest {
        val s = session()
        s.onDealt()
        s.onTileDown(s.odd())
        s.ms(10_000)
        s.onBack()
        assertEquals(PauseReason.LEAVE, s.state.value.pause)
        s.ms(10_000)
        assertEquals(50_000L, s.remainingMs.value)
        s.onKeep()
        s.ms(1_000)
        assertEquals(49_000L, s.remainingMs.value)
        s.onPause()
        assertEquals(PauseReason.APP, s.state.value.pause)
        s.onResume() // no sheet in Speed: still paused until Keep
        assertEquals(Phase.PAUSED, s.state.value.phase)
        s.onLeave()
        assertEquals(PlayEvent.RUN_OVER, s.events.first())
        assertEquals(1, s.found)
    }

    private companion object {
        const val NANOS = 1_000_000L
    }
}
