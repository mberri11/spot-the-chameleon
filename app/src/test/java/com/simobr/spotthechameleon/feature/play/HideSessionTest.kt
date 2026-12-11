package com.simobr.spotthechameleon.feature.play

import com.simobr.spotthechameleon.core.domain.TestContent
import com.simobr.spotthechameleon.core.domain.board.BoardGenerator
import com.simobr.spotthechameleon.core.domain.crickets.LedgerEntry
import com.simobr.spotthechameleon.core.domain.crickets.LedgerReason
import com.simobr.spotthechameleon.core.domain.crickets.SpendDecision
import com.simobr.spotthechameleon.core.domain.hide.HideReducer
import com.simobr.spotthechameleon.core.domain.hide.TodaysHide
import com.simobr.spotthechameleon.core.domain.run.Squint
import com.simobr.spotthechameleon.feature.play.state.BoardCount
import com.simobr.spotthechameleon.feature.play.state.HideSession
import com.simobr.spotthechameleon.feature.play.state.PauseReason
import com.simobr.spotthechameleon.feature.play.state.Phase
import com.simobr.spotthechameleon.feature.play.state.PlayEvent
import com.simobr.spotthechameleon.feature.play.state.PlayFeedback
import com.simobr.spotthechameleon.feature.play.state.PlayMessage
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.advanceTimeBy
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.LocalDate

/** 17 on top of L7: the date's 20 boards, 12 s each, one tap per board, saved after every board. */
class HideSessionTest {

    private val levels = TestContent.levelTable
    private val hide = TodaysHide(BoardGenerator(levels))
    private val date = LocalDate.of(2026, 11, 29)
    private val boards = hide.boards(date)
    private val saved = mutableListOf<Boolean>()
    private val feedback = mutableListOf<PlayFeedback>()
    private var balance = 14

    private fun TestScope.session() = HideSession(
        reducer = HideReducer(),
        date = date,
        boards = boards,
        habitatOf = { levels.spec(it).habitat.name },
        scope = this,
        spendSquint = {
            if (balance >= 3) {
                balance -= 3
                SpendDecision.Allowed(LedgerEntry(-3, LedgerReason.SQUINT, 0))
            } else {
                SpendDecision.TooFewCrickets
            }
        },
        onBoard = { saved += it },
        feedback = { feedback += it },
    )

    private fun HideSession.ms(ms: Long) = onFrame(ms * NANOS)

    private fun HideSession.odd() = state.value.board.oddIndex

    private fun HideSession.wrong() = (0 until state.value.board.grid * state.value.board.grid).first { it != odd() }

    @Test
    fun boardBIsTheDatesBoardBAtLevelBPlus2WithTwelveSeconds() = runTest {
        val s = session()
        assertEquals(boards[0], s.state.value.board)
        assertEquals(3, s.state.value.level)
        assertEquals(BoardCount(1, 20), s.state.value.progress)
        assertEquals(PlayMessage.Hint, s.state.value.message)
        assertEquals(12_000L, s.remainingMs.value)
        s.onDealt()
        s.ms(1_000)
        assertEquals(11_000L, s.remainingMs.value) // level 3 is 15 s in Hunt; the hide is 12 s
    }

    @Test
    fun foundThenWrongThenTimeOutEachSavedAndNextBoard() = runTest {
        val s = session()
        s.onDealt()
        s.onTileDown(s.odd())
        assertEquals(Phase.REVEAL_FOUND, s.state.value.phase)
        assertEquals(listOf(true), saved) // saved as it is judged
        advanceTimeBy(1_101)
        assertEquals(boards[1], s.state.value.board)
        assertEquals(BoardCount(2, 20), s.state.value.progress)
        assertEquals(PlayMessage.FoundSoFar(1), s.state.value.message)

        s.onDealt()
        s.onTileDown(s.wrong())
        assertEquals(Phase.REVEAL_TIMEOUT, s.state.value.phase) // quick reveal
        s.onTileDown(s.odd()) // one tap per board
        assertEquals(listOf(true, false), saved)
        advanceTimeBy(401)
        assertEquals(boards[2], s.state.value.board)

        s.onDealt()
        s.ms(12_000)
        assertEquals(listOf(true, false, false), saved)
        advanceTimeBy(401)
        assertEquals(BoardCount(4, 20), s.state.value.progress)
        assertEquals(PlayMessage.FoundSoFar(1), s.state.value.message)
        assertTrue(PlayFeedback.WRONG in feedback && PlayFeedback.FOUND in feedback)
    }

    @Test
    fun twentyBoardsThenOver() = runTest {
        val s = session()
        val over = mutableListOf<PlayEvent>()
        backgroundScope.launch { s.events.collect { over += it } }
        repeat(20) {
            s.onDealt()
            s.onTileDown(s.odd())
            advanceTimeBy(1_101)
        }
        runCurrent()
        assertEquals(List(20) { true }, saved)
        assertEquals(List(20) { true }, s.results)
        assertEquals(listOf(PlayEvent.RUN_OVER), over)
    }

    @Test
    fun backPausesLeaveEndsWithTheBoardsSoFar() = runTest {
        val s = session()
        s.onDealt()
        s.onTileDown(s.odd())
        advanceTimeBy(1_101)
        s.onDealt()
        s.ms(2_000)
        s.onBack()
        assertEquals(Phase.PAUSED, s.state.value.phase)
        assertEquals(PauseReason.LEAVE, s.state.value.pause)
        s.ms(5_000)
        assertEquals(10_000L, s.remainingMs.value) // frozen
        s.onLeave()
        assertEquals(PlayEvent.RUN_OVER, s.events.first())
        assertEquals(listOf(true), s.results)
        assertEquals(listOf(true), saved) // the board on screen is not counted
    }

    @Test
    fun squintCostsThreeOncePerBoardWithItsOwnRng() = runTest {
        val s = session()
        s.onDealt()
        s.onSquint()
        runCurrent()
        assertEquals(11, balance)
        val b = s.state.value.board
        assertEquals(Squint.pick(TodaysHide.squintRng(date, 1), b.grid, b.oddIndex), s.state.value.squinted)
        s.onSquint()
        runCurrent()
        assertEquals(11, balance)
        // Squint never changes the boards after it (they share one rng).
        s.onTileDown(s.odd())
        advanceTimeBy(1_101)
        assertEquals(boards[1], s.state.value.board)
    }

    @Test
    fun tooFewCricketsOpensTheSheetPaused() = runTest {
        balance = 2
        val s = session()
        s.onDealt()
        s.onSquint()
        runCurrent()
        assertEquals(PauseReason.SHEET, s.state.value.pause)
        assertEquals(PlayEvent.OPEN_CRICKETS, s.events.first())
        s.onResume()
        assertEquals(Phase.PLAYING, s.state.value.phase)
    }

    private companion object {
        const val NANOS = 1_000_000L
    }
}
