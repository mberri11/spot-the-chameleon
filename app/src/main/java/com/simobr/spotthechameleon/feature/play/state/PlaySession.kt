package com.simobr.spotthechameleon.feature.play.state

import com.simobr.spotthechameleon.core.domain.board.Board
import com.simobr.spotthechameleon.core.domain.board.BoardGenerator
import com.simobr.spotthechameleon.core.domain.crickets.SpendDecision
import com.simobr.spotthechameleon.core.domain.level.LevelTable
import com.simobr.spotthechameleon.core.domain.rng.SplitMix64
import com.simobr.spotthechameleon.core.domain.run.BoardSeeds
import com.simobr.spotthechameleon.core.domain.run.Countdown
import com.simobr.spotthechameleon.core.domain.run.RevealCause
import com.simobr.spotthechameleon.core.domain.run.RunEvent
import com.simobr.spotthechameleon.core.domain.run.RunReducer
import com.simobr.spotthechameleon.core.domain.run.RunResult
import com.simobr.spotthechameleon.core.domain.run.RunState
import com.simobr.spotthechameleon.core.domain.run.RunTiming
import com.simobr.spotthechameleon.core.domain.run.Squint
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Job
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.receiveAsFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

/** Where a board is in L8, as the screen needs it. */
enum class Phase { DEALING, PLAYING, REVEAL_FOUND, REVEAL_TIMEOUT, PAUSED, OVER }

/** The line under the board: the hint, or a toast. */
sealed interface PlayMessage {
    data object Hint : PlayMessage

    /** 09: "Found in 4.2 s" (tenths of a second). */
    data class Found(val tenths: Int) : PlayMessage

    /** 10: "Not that one. 2 lives left." */
    data class Wrong(val livesLeft: Int) : PlayMessage

    /** 17: "12 found so far" (Today's Hide from its second board; Speed after each find). */
    data class FoundSoFar(val found: Int) : PlayMessage

    /** Speed (L11): a wrong tap took [seconds] off the clock. */
    data class Penalty(val seconds: Int) : PlayMessage
}

/** 17: "14 / 20" in place of the lives (Today's Hide has none). */
data class BoardCount(val board: Int, val of: Int)

/** A wrong tap on [index]; [serial] counts wrong taps so each one replays the shake. */
data class WrongTapAt(val index: Int, val serial: Int)

/**
 * Why a board is paused. The board is covered in every pause (it cannot be used to look longer);
 * the Leave dialog shows for [LEAVE] and [APP], not for [SHEET].
 */
enum class PauseReason {
    /** Back / ✕ (L8): the Leave dialog. */
    LEAVE,

    /** Lifecycle ON_PAUSE (L8, caption 06): the Leave dialog waits on return. */
    APP,

    /** Sheet 21 opened from Squint: closing the sheet resumes. */
    SHEET,
}

/** Sound + haptic pairs, each played from one event (docs/SOUND.md). */
enum class PlayFeedback { DEAL, FOUND, WRONG, TICK, TICK_HIGH, SQUINT }

/** One-shot results the screen acts on. */
enum class PlayEvent { RUN_OVER, OPEN_CRICKETS }

/** Everything a play screen shows except the running timer, which is [PlaySession.remainingMs]. */
data class PlayState(
    val level: Int,
    val lives: Int,
    val phase: Phase,
    val board: Board,
    /** content/levels.json habitat name of this level: Leaf, Bark or Blossom. */
    val habitat: String,
    val boardKey: Int,
    val boardTimeMs: Long,
    val squintUsed: Boolean = false,
    val squinted: List<Int> = emptyList(),
    val message: PlayMessage = PlayMessage.Hint,
    val wrong: WrongTapAt? = null,
    /** Set while [phase] is [Phase.PAUSED]. */
    val pause: PauseReason? = null,
    /** Today's Hide: the board count shown instead of [lives]. */
    val progress: BoardCount? = null,
    /** Speed (L11): the run clock is shown instead of [lives], and there is no Squint. */
    val clock: Boolean = false,
)

/**
 * A Hunt run on screen (06–12): the L8 reducer plus boards, Squint, the countdown and the reveal
 * timings. Pure Kotlin; time arrives as frame deltas ([onFrame], monotonic frame time from the UI),
 * delays run on [scope]. Board k of the run uses [BoardSeeds.rng] (runSeed, k).
 */
class PlaySession(
    private val reducer: RunReducer,
    private val generator: BoardGenerator,
    private val levels: LevelTable,
    private val runSeed: Long,
    startLevel: Int,
    private val scope: CoroutineScope,
    private val spendSquint: suspend () -> SpendDecision,
    private val feedback: (PlayFeedback) -> Unit,
    /** Settings.cvdFriendly, read at every deal: lightness-only boards (BoardGenerator.makeBoard). */
    private val cvdFriendly: () -> Boolean = { false },
) {
    private var run: RunState = RunState.Dealing(startLevel, RunReducer.START_LIVES, secondChanceUsed = false)
    private var boardIndex = 0
    private var boardRng: SplitMix64 = BoardSeeds.rng(runSeed, 0)
    private var wrongSerial = 0
    private var carryNanos = 0L
    private var pending: Job? = null
    private var squintBoard = NO_BOARD

    /** 13 "your eye": the smallest ΔE×100 found this run (the whole run, across a Second chance). */
    private var eye100: Double? = null

    private val _state: MutableStateFlow<PlayState>
    val state: StateFlow<PlayState>

    private val _remaining: MutableStateFlow<Long>

    /** Time left on the board in ms; changes every frame while playing (read it in the draw phase). */
    val remainingMs: StateFlow<Long>

    private val _events = Channel<PlayEvent>(Channel.BUFFERED)
    val events: Flow<PlayEvent> = _events.receiveAsFlow()

    init {
        val first = newBoard(startLevel)
        _state = MutableStateFlow(
            PlayState(startLevel, run.lives, Phase.DEALING, first, habitatOf(startLevel), boardKey = 0, boardTimeMs = timeMs(first)),
        )
        state = _state.asStateFlow()
        _remaining = MutableStateFlow(timeMs(first))
        remainingMs = _remaining.asStateFlow()
        feedback(PlayFeedback.DEAL)
    }

    /** The pop-in finished: the timer starts on the next frame (06). */
    fun onDealt() {
        if (run !is RunState.Dealing) return
        apply(reducer.reduce(run, RunEvent.TilesIn))
        carryNanos = 0
    }

    /** One frame of play time, from the UI's frame clock. */
    fun onFrame(deltaNanos: Long) {
        val playing = run as? RunState.Playing ?: return
        carryNanos += deltaNanos
        val ms = carryNanos / NANOS_PER_MS
        if (ms == 0L) return
        carryNanos -= ms * NANOS_PER_MS
        val before = playing.remainingMs
        val next = reducer.reduce(playing, RunEvent.Tick(ms))
        if (next is RunState.Playing) {
            _remaining.value = next.remainingMs
            Countdown.ticksCrossed(before, next.remainingMs).forEach { s ->
                feedback(if (s == RunTiming.HIGH_TICK_SECOND) PlayFeedback.TICK_HIGH else PlayFeedback.TICK)
            }
            run = next
        } else {
            // 11: time out → lose a life, the chameleon shows itself (400 ms), same level or 13.
            _remaining.value = 0
            apply(next)
            after(RunTiming.REVEAL_TIMEOUT_MS) { revealDone() }
        }
    }

    /** A finger went down on tile [index] (06–10). */
    fun onTileDown(index: Int) {
        val playing = run as? RunState.Playing ?: return
        val s = _state.value
        if (index in s.squinted) return
        if (index == s.board.oddIndex) {
            val taken = s.boardTimeMs - playing.remainingMs
            eye100 = minOf(eye100 ?: s.board.deltaE100, s.board.deltaE100)
            apply(reducer.reduce(playing, RunEvent.TapOdd))
            _state.update { it.copy(message = PlayMessage.Found(Countdown.takenTenths(taken))) }
            feedback(PlayFeedback.FOUND)
            after(RunTiming.REVEAL_FOUND_MS) { revealDone() }
        } else {
            val next = reducer.reduce(playing, RunEvent.TapWrong)
            wrongSerial += 1
            apply(next)
            _state.update { it.copy(message = PlayMessage.Wrong(next.lives), wrong = WrongTapAt(index, wrongSerial)) }
            feedback(PlayFeedback.WRONG)
            // 10: last life → 13 after the shake.
            if (next is RunState.Over) after(RunTiming.WRONG_SHAKE_MS) { _events.send(PlayEvent.RUN_OVER) }
        }
    }

    /** The run as 13/14 needs it, once [state] is over (after [PlayEvent.RUN_OVER]); else null. */
    fun result(): RunResult? = (run as? RunState.Over)?.let { RunResult(it, eye100) }

    /** L8 Over ──second chance reward──▶ Dealing(same level, lives = 1), a new board, full timer. */
    fun onSecondChance() {
        val next = reducer.reduce(run, RunEvent.SecondChanceRewarded)
        if (next !is RunState.Dealing) return // not over, or the run's one second chance is used
        run = next
        deal(next.level)
    }

    /** Back or ✕: L8 Playing → Paused (the Leave dialog). Back with the dialog open = Keep. */
    fun onBack() {
        when (run) {
            is RunState.Playing -> pause(RunEvent.Back, PauseReason.LEAVE)
            is RunState.Paused -> if (_state.value.pause != PauseReason.SHEET) onKeep()
            else -> Unit // ignored while dealing, during a reveal (09) and once over
        }
    }

    /**
     * Lifecycle ON_PAUSE (L8, caption 06): Playing → Paused, timer frozen; the Leave dialog waits
     * on return. Already paused (e.g. for sheet 21, whose window also pauses the screen): no change.
     */
    fun onPause() {
        if (run is RunState.Playing) pause(RunEvent.OnPause, PauseReason.APP)
    }

    /** Lifecycle ON_RESUME: sheet 21 has closed → uncover and resume. Other pauses wait for Keep. */
    fun onResume() {
        if (run is RunState.Paused && _state.value.pause == PauseReason.SHEET) onKeep()
    }

    fun onKeep() {
        if (run !is RunState.Paused) return
        apply(reducer.reduce(run, RunEvent.Keep))
        carryNanos = 0
    }

    fun onLeave() {
        if (run !is RunState.Paused) return
        apply(reducer.reduce(run, RunEvent.Leave))
        scope.launch { _events.send(PlayEvent.RUN_OVER) }
    }

    /**
     * 12: 3 crickets through the ledger, once per board, while playing. Too few → the crickets
     * sheet (21). The crickets are spent even if the board ends before the tiles grey out.
     */
    fun onSquint() {
        val key = _state.value.boardKey
        if (run !is RunState.Playing || _state.value.squintUsed || squintBoard == key) return
        squintBoard = key // one spend in flight per board
        scope.launch {
            when (spendSquint()) {
                is SpendDecision.Allowed -> {
                    val s = _state.value
                    if (s.boardKey == key) {
                        val hidden = Squint.pick(boardRng, s.board.grid, s.board.oddIndex)
                        _state.update { it.copy(squintUsed = true, squinted = hidden) }
                        feedback(PlayFeedback.SQUINT)
                    }
                }
                else -> {
                    squintBoard = NO_BOARD
                    // Sheet 21 over a running board: pause and cover it first, so the sheet
                    // cannot be used to look longer. Board already over: no sheet.
                    if (run is RunState.Playing && _state.value.boardKey == key) {
                        pause(RunEvent.OnPause, PauseReason.SHEET)
                        _events.send(PlayEvent.OPEN_CRICKETS)
                    }
                }
            }
        }
    }

    private fun revealDone() {
        val next = reducer.reduce(run, RunEvent.RevealDone)
        if (next is RunState.Dealing) {
            run = next
            deal(next.level)
        } else {
            apply(next)
            if (next is RunState.Over) _events.trySend(PlayEvent.RUN_OVER)
        }
    }

    private fun deal(level: Int) {
        boardIndex += 1
        val board = newBoard(level)
        val time = timeMs(board)
        _remaining.value = time
        _state.value = PlayState(level, run.lives, Phase.DEALING, board, habitatOf(level), boardIndex, time)
        feedback(PlayFeedback.DEAL)
    }

    private fun newBoard(level: Int): Board {
        boardRng = BoardSeeds.rng(runSeed, boardIndex)
        return generator.makeBoard(boardRng, level, cvdFriendly())
    }

    private fun pause(event: RunEvent, reason: PauseReason) {
        apply(reducer.reduce(run, event), reason)
    }

    private fun apply(next: RunState, reason: PauseReason? = null) {
        run = next
        val paused = next is RunState.Paused
        _state.update { it.copy(level = next.level, lives = next.lives, phase = phaseOf(next), pause = if (paused) reason else null) }
        if (next is RunState.Paused) _remaining.value = next.remainingMs
    }

    private fun after(ms: Long, block: suspend () -> Unit) {
        pending?.cancel()
        pending = scope.launch {
            delay(ms)
            block()
        }
    }

    private fun habitatOf(level: Int): String = levels.spec(level).habitat.name

    private fun timeMs(board: Board): Long = board.timeS * RunTiming.MS_PER_S

    private fun phaseOf(s: RunState): Phase = when (s) {
        is RunState.Dealing -> Phase.DEALING
        is RunState.Playing -> Phase.PLAYING
        is RunState.Revealing -> if (s.cause == RevealCause.FOUND) Phase.REVEAL_FOUND else Phase.REVEAL_TIMEOUT
        is RunState.Paused -> Phase.PAUSED
        is RunState.Over, is RunState.Exited -> Phase.OVER
    }

    private companion object {
        const val NANOS_PER_MS = 1_000_000L
        const val NO_BOARD = -1
    }
}
