package com.simobr.spotthechameleon.feature.play

import app.cash.turbine.test
import com.simobr.spotthechameleon.core.domain.TestContent
import com.simobr.spotthechameleon.core.domain.board.BoardGenerator
import com.simobr.spotthechameleon.core.domain.crickets.LedgerEntry
import com.simobr.spotthechameleon.core.domain.crickets.LedgerReason
import com.simobr.spotthechameleon.core.domain.crickets.SpendDecision
import com.simobr.spotthechameleon.core.domain.rng.SplitMix64
import com.simobr.spotthechameleon.core.domain.run.RunReducer
import com.simobr.spotthechameleon.core.domain.run.Squint
import com.simobr.spotthechameleon.feature.play.state.PauseReason
import com.simobr.spotthechameleon.feature.play.state.Phase
import com.simobr.spotthechameleon.feature.play.state.PlayEvent
import com.simobr.spotthechameleon.feature.play.state.PlayFeedback
import com.simobr.spotthechameleon.feature.play.state.PlayMessage
import com.simobr.spotthechameleon.feature.play.state.PlaySession
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.advanceTimeBy
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertTrue
import org.junit.Test

/** 06–12 rules on top of L8: timer, ticks, reveal timings, pause, Squint. */
class PlaySessionTest {

    private val levels = TestContent.levelTable
    private val generator = BoardGenerator(levels)
    private val feedback = mutableListOf<PlayFeedback>()
    private var balance = 6
    private var spends = 0

    private fun TestScope.session(level: Int = 1, seed: Long = 42) = PlaySession(
        reducer = RunReducer(levels),
        generator = generator,
        levels = levels,
        runSeed = seed,
        startLevel = level,
        scope = this,
        spendSquint = {
            spends += 1
            if (balance >= SQUINT) {
                balance -= SQUINT
                SpendDecision.Allowed(LedgerEntry(-SQUINT, LedgerReason.SQUINT, 0))
            } else {
                SpendDecision.TooFewCrickets
            }
        },
        feedback = { feedback += it },
    )

    private fun PlaySession.ms(ms: Long) = onFrame(ms * NANOS)

    private fun PlaySession.wrongTile(): Int = (0 until state.value.board.grid * state.value.board.grid).first { it != state.value.board.oddIndex }

    @Test
    fun firstBoardIsTheReferenceBoardForTheSeedAndTheTimerWaitsForTheDeal() = runTest {
        val s = session(level = 12, seed = 42)
        assertEquals(generator.makeBoard(SplitMix64(42), 12), s.state.value.board)
        assertEquals(Phase.DEALING, s.state.value.phase)
        assertEquals("Bark", s.state.value.habitat)
        assertEquals(12_000L, s.remainingMs.value)
        assertEquals(listOf(PlayFeedback.DEAL), feedback)
        s.ms(500)
        assertEquals(12_000L, s.remainingMs.value) // no time passes while the tiles pop in
        s.onDealt()
        s.ms(500)
        assertEquals(11_500L, s.remainingMs.value)
    }

    @Test
    fun ticksAtThreeTwoOneWithTheHighTickAtOne() = runTest {
        val s = session(level = 1) // 15 s
        s.onDealt()
        feedback.clear()
        repeat(1_190) { s.ms(10) } // 11.9 s
        assertEquals(emptyList<PlayFeedback>(), feedback)
        repeat(300) { s.ms(10) }
        assertEquals(listOf(PlayFeedback.TICK, PlayFeedback.TICK, PlayFeedback.TICK_HIGH), feedback)
    }

    @Test
    fun foundRevealsFor1100msThenDealsTheNextLevel() = runTest {
        val s = session(level = 1)
        s.onDealt()
        s.ms(4_200)
        s.onTileDown(s.state.value.board.oddIndex)
        assertEquals(Phase.REVEAL_FOUND, s.state.value.phase)
        assertEquals(PlayMessage.Found(42), s.state.value.message)
        assertEquals(PlayFeedback.FOUND, feedback.last())
        s.onBack() // ignored during the reveal (09)
        assertEquals(Phase.REVEAL_FOUND, s.state.value.phase)
        advanceTimeBy(1_099)
        assertEquals(Phase.REVEAL_FOUND, s.state.value.phase)
        advanceTimeBy(2)
        assertEquals(Phase.DEALING, s.state.value.phase)
        assertEquals(2, s.state.value.level)
        assertEquals(1, s.state.value.boardKey)
        assertEquals(PlayMessage.Hint, s.state.value.message)
    }

    @Test
    fun wrongTapLosesALifeAndTheTimerKeepsRunning() = runTest {
        val s = session(level = 1)
        s.onDealt()
        s.onTileDown(s.wrongTile())
        assertEquals(Phase.PLAYING, s.state.value.phase)
        assertEquals(2, s.state.value.lives)
        assertEquals(PlayMessage.Wrong(2), s.state.value.message)
        assertEquals(PlayFeedback.WRONG, feedback.last())
        s.ms(1_000)
        assertEquals(14_000L, s.remainingMs.value)
    }

    @Test
    fun lastLifeGoesToRunOverAfterTheShake() = runTest {
        val s = session(level = 1)
        s.onDealt()
        s.events.test {
            repeat(3) { s.onTileDown(s.wrongTile()) }
            assertEquals(Phase.OVER, s.state.value.phase)
            advanceTimeBy(299)
            expectNoEvents()
            advanceTimeBy(2)
            assertEquals(PlayEvent.RUN_OVER, awaitItem())
        }
    }

    @Test
    fun timeOutLosesALifeRevealsFor400msThenANewBoardAtTheSameLevel() = runTest {
        val s = session(level = 1)
        s.onDealt()
        val first = s.state.value.board
        s.ms(15_000)
        assertEquals(Phase.REVEAL_TIMEOUT, s.state.value.phase)
        assertEquals(2, s.state.value.lives)
        assertEquals(0L, s.remainingMs.value)
        advanceTimeBy(401)
        assertEquals(Phase.DEALING, s.state.value.phase)
        assertEquals(1, s.state.value.level)
        assertNotEquals(first, s.state.value.board)
        assertEquals(15_000L, s.remainingMs.value)
    }

    @Test
    fun backPausesWithTheTimerFrozenKeepResumesLeaveEndsTheRun() = runTest {
        val s = session(level = 1)
        s.onBack() // ignored while dealing
        assertEquals(Phase.DEALING, s.state.value.phase)
        s.onDealt()
        s.ms(2_000)
        s.onBack()
        assertEquals(Phase.PAUSED, s.state.value.phase)
        s.ms(5_000)
        assertEquals(13_000L, s.remainingMs.value)
        s.onBack() // back with the dialog open = Keep hunting
        assertEquals(Phase.PLAYING, s.state.value.phase)
        s.onPause() // L8: ON_PAUSE → Paused, the Leave dialog waits
        assertEquals(Phase.PAUSED, s.state.value.phase)
        assertEquals(PauseReason.APP, s.state.value.pause)
        s.onResume() // coming back does not resume by itself
        assertEquals(Phase.PAUSED, s.state.value.phase)
        s.events.test {
            s.onLeave()
            assertEquals(Phase.OVER, s.state.value.phase)
            runCurrent()
            assertEquals(PlayEvent.RUN_OVER, awaitItem())
        }
    }

    @Test
    fun squintSpendsThreeOncePerBoardAndHidesHalfTheOtherTiles() = runTest {
        val s = session(level = 13) // 6×6
        s.onDealt()
        s.onSquint()
        runCurrent()
        val st = s.state.value
        assertTrue(st.squintUsed)
        assertEquals(Squint.hiddenCount(6), st.squinted.size)
        assertFalse(st.board.oddIndex in st.squinted)
        assertEquals(PlayFeedback.SQUINT, feedback.last())
        assertEquals(3, balance)
        s.onSquint()
        runCurrent()
        assertEquals(1, spends) // once per board
        val lives = s.state.value.lives
        s.onTileDown(st.squinted.first()) // a squinted tile is not tappable
        assertEquals(lives, s.state.value.lives)
    }

    @Test
    fun squintWithTooFewCricketsPausesCoversThenOpensTheSheetClosingItResumes() = runTest {
        balance = 2
        val s = session(level = 13) // 12 s
        s.onDealt()
        s.ms(1_000)
        s.events.test {
            s.onSquint()
            runCurrent()
            assertEquals(PlayEvent.OPEN_CRICKETS, awaitItem())
        }
        // Sheet up: paused (the board is covered), no Leave dialog, the timer does not move.
        assertEquals(Phase.PAUSED, s.state.value.phase)
        assertEquals(PauseReason.SHEET, s.state.value.pause)
        s.onPause() // the sheet's window pauses the screen: no change
        assertEquals(PauseReason.SHEET, s.state.value.pause)
        s.ms(5_000)
        assertEquals(11_000L, s.remainingMs.value)
        s.onTileDown(s.state.value.board.oddIndex) // covered: no tap lands
        assertEquals(Phase.PAUSED, s.state.value.phase)
        // Sheet closed: the screen resumes → uncovered and playing, the timer runs on.
        s.onResume()
        assertEquals(Phase.PLAYING, s.state.value.phase)
        assertEquals(null, s.state.value.pause)
        s.ms(500)
        assertEquals(10_500L, s.remainingMs.value)
        assertFalse(s.state.value.squintUsed)
        assertTrue(s.state.value.squinted.isEmpty())
    }

    private companion object {
        const val NANOS = 1_000_000L
        const val SQUINT = 3
    }

    @Test
    fun yourEyeIsTheSmallestBlendFoundNotATimedOutBoard() = runTest {
        val s = session(level = 1)
        val found = mutableListOf<Double>()
        repeat(3) {
            s.onDealt()
            found += s.state.value.board.deltaE100
            s.onTileDown(s.state.value.board.oddIndex)
            advanceTimeBy(1_101)
        }
        // Level 4: time out (no find), then lose the other lives.
        s.onDealt()
        val timedOut = s.state.value.board.deltaE100
        s.ms(s.remainingMs.value)
        advanceTimeBy(401)
        s.onDealt()
        s.onTileDown(s.wrongTile())
        s.onTileDown(s.wrongTile())
        assertEquals(Phase.OVER, s.state.value.phase)
        val result = requireNotNull(s.result())
        assertEquals(4, result.levelReached)
        assertEquals(3, result.levelsCleared)
        assertEquals(found.min(), requireNotNull(result.eye100), 0.0)
        assertTrue("the timed-out board is the hardest, so it would win if it counted", timedOut < found.min())
    }

    @Test
    fun noBoardFoundMeansNoEye() = runTest {
        val s = session(level = 1)
        s.onDealt()
        repeat(3) { s.onTileDown(s.wrongTile()) }
        assertEquals(null, requireNotNull(s.result()).eye100)
        assertEquals(0, s.result()!!.levelsCleared)
    }

    @Test
    fun secondChanceDealsTheSameLevelWithOneLifeAndAFullTimerOncePerRun() = runTest {
        val s = session(level = 7)
        s.onDealt()
        repeat(3) { s.onTileDown(s.wrongTile()) }
        assertFalse(s.result()!!.over.secondChanceUsed)
        val key = s.state.value.boardKey
        s.onSecondChance()
        assertEquals(Phase.DEALING, s.state.value.phase)
        assertEquals(7, s.state.value.level)
        assertEquals(1, s.state.value.lives)
        assertEquals(key + 1, s.state.value.boardKey) // a new board
        assertEquals(s.state.value.boardTimeMs, s.remainingMs.value) // full timer
        s.onDealt()
        s.onTileDown(s.wrongTile())
        assertEquals(Phase.OVER, s.state.value.phase)
        assertTrue(s.result()!!.over.secondChanceUsed)
        s.onSecondChance() // once per run
        assertEquals(Phase.OVER, s.state.value.phase)
    }

    @Test
    fun secondChanceIsIgnoredWhileTheRunIsNotOver() = runTest {
        val s = session(level = 3)
        s.onDealt()
        s.onSecondChance()
        assertEquals(Phase.PLAYING, s.state.value.phase)
        assertEquals(null, s.result())
    }
}
