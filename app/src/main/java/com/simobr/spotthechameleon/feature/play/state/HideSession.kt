package com.simobr.spotthechameleon.feature.play.state

import com.simobr.spotthechameleon.core.domain.board.Board
import com.simobr.spotthechameleon.core.domain.crickets.SpendDecision
import com.simobr.spotthechameleon.core.domain.hide.HideReducer
import com.simobr.spotthechameleon.core.domain.hide.HideReveal
import com.simobr.spotthechameleon.core.domain.hide.HideRunState
import com.simobr.spotthechameleon.core.domain.hide.TodaysHide
import com.simobr.spotthechameleon.core.domain.run.Countdown
import com.simobr.spotthechameleon.core.domain.run.RunEvent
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
import java.time.LocalDate

/**
 * Today's Hide on screen (17): the [HideReducer] over the 20 boards of [date] (L7), the countdown,
 * Squint (caption 17: allowed, same cost) and the reveal timings. Same screen states as a Hunt
 * board ([PlayState]); [PlayState.progress] replaces the lives. Every judged board goes to
 * [onBoard] at once (the hide is saved after every board). [PlayEvent.RUN_OVER] = the hide is over
 * (20 boards, or Leave): 18.
 */
class HideSession(
    private val reducer: HideReducer,
    private val date: LocalDate,
    private val boards: List<Board>,
    private val habitatOf: (level: Int) -> String,
    private val scope: CoroutineScope,
    private val spendSquint: suspend () -> SpendDecision,
    private val onBoard: (found: Boolean) -> Unit,
    private val feedback: (PlayFeedback) -> Unit,
) {
    private var run: HideRunState = reducer.start()
    private var wrongSerial = 0
    private var carryNanos = 0L
    private var pending: Job? = null
    private var squintBoard = NO_BOARD

    private val _state = MutableStateFlow(stateFor(run.board))
    val state: StateFlow<PlayState> = _state.asStateFlow()

    private val _remaining = MutableStateFlow(HideReducer.BOARD_MS)

    /** Time left in ms; changes every frame while playing (read it in the draw phase). */
    val remainingMs: StateFlow<Long> = _remaining.asStateFlow()

    private val _events = Channel<PlayEvent>(Channel.BUFFERED)
    val events: Flow<PlayEvent> = _events.receiveAsFlow()

    /** The boards played so far (true = found), for 18. */
    val results: List<Boolean> get() = run.results

    init {
        feedback(PlayFeedback.DEAL)
    }

    fun onDealt() {
        if (run !is HideRunState.Dealing) return
        apply(reducer.reduce(run, RunEvent.TilesIn))
        carryNanos = 0
    }

    fun onFrame(deltaNanos: Long) {
        val playing = run as? HideRunState.Playing ?: return
        carryNanos += deltaNanos
        val ms = carryNanos / NANOS_PER_MS
        if (ms == 0L) return
        carryNanos -= ms * NANOS_PER_MS
        val next = reducer.reduce(playing, RunEvent.Tick(ms))
        if (next is HideRunState.Playing) {
            _remaining.value = next.remainingMs
            Countdown.ticksCrossed(playing.remainingMs, next.remainingMs).forEach { s ->
                feedback(if (s == RunTiming.HIGH_TICK_SECOND) PlayFeedback.TICK_HIGH else PlayFeedback.TICK)
            }
            run = next
        } else {
            // Time out: quick reveal (as 11), missed, next board.
            _remaining.value = 0
            judged(next)
            after(RunTiming.REVEAL_TIMEOUT_MS) { revealDone() }
        }
    }

    /** One tap per board (17): right → 09 reveal; wrong → shake + quick reveal, missed. */
    fun onTileDown(index: Int) {
        val playing = run as? HideRunState.Playing ?: return
        val s = _state.value
        if (index in s.squinted) return
        if (index == s.board.oddIndex) {
            val taken = HideReducer.BOARD_MS - playing.remainingMs
            judged(reducer.reduce(playing, RunEvent.TapOdd))
            _state.update { it.copy(message = PlayMessage.Found(Countdown.takenTenths(taken))) }
            feedback(PlayFeedback.FOUND)
            after(RunTiming.REVEAL_FOUND_MS) { revealDone() }
        } else {
            wrongSerial += 1
            judged(reducer.reduce(playing, RunEvent.TapWrong))
            _state.update { it.copy(wrong = WrongTapAt(index, wrongSerial)) }
            feedback(PlayFeedback.WRONG)
            after(RunTiming.REVEAL_TIMEOUT_MS) { revealDone() }
        }
    }

    fun onBack() {
        when (run) {
            is HideRunState.Playing -> pause(RunEvent.Back, PauseReason.LEAVE)
            is HideRunState.Paused -> if (_state.value.pause != PauseReason.SHEET) onKeep()
            else -> Unit // ignored while dealing, during a reveal and once over
        }
    }

    fun onPause() {
        if (run is HideRunState.Playing) pause(RunEvent.OnPause, PauseReason.APP)
    }

    fun onResume() {
        if (run is HideRunState.Paused && _state.value.pause == PauseReason.SHEET) onKeep()
    }

    fun onKeep() {
        if (run !is HideRunState.Paused) return
        apply(reducer.reduce(run, RunEvent.Keep))
        carryNanos = 0
    }

    /** Leave → 18 with the boards so far (the board on screen is not counted). */
    fun onLeave() {
        if (run !is HideRunState.Paused) return
        apply(reducer.reduce(run, RunEvent.Leave))
        scope.launch { _events.send(PlayEvent.RUN_OVER) }
    }

    /** 12 on a hide board: 3 crickets through the ledger, once per board; too few → sheet 21. */
    fun onSquint() {
        val key = _state.value.boardKey
        if (run !is HideRunState.Playing || _state.value.squintUsed || squintBoard == key) return
        squintBoard = key
        scope.launch {
            when (spendSquint()) {
                is SpendDecision.Allowed -> {
                    val s = _state.value
                    if (s.boardKey == key) {
                        val hidden = Squint.pick(TodaysHide.squintRng(date, run.board), s.board.grid, s.board.oddIndex)
                        _state.update { it.copy(squintUsed = true, squinted = hidden) }
                        feedback(PlayFeedback.SQUINT)
                    }
                }
                else -> {
                    squintBoard = NO_BOARD
                    if (run is HideRunState.Playing && _state.value.boardKey == key) {
                        pause(RunEvent.OnPause, PauseReason.SHEET)
                        _events.send(PlayEvent.OPEN_CRICKETS)
                    }
                }
            }
        }
    }

    /** A board was judged: save it, show the reveal. */
    private fun judged(next: HideRunState) {
        val r = next as HideRunState.Revealing
        onBoard(r.cause == HideReveal.FOUND)
        apply(next)
    }

    private fun revealDone() {
        val next = reducer.reduce(run, RunEvent.RevealDone)
        if (next is HideRunState.Dealing) {
            run = next
            _remaining.value = HideReducer.BOARD_MS
            _state.value = stateFor(next.board)
            feedback(PlayFeedback.DEAL)
        } else {
            apply(next)
            if (next is HideRunState.Over) _events.trySend(PlayEvent.RUN_OVER)
        }
    }

    private fun stateFor(board: Int): PlayState {
        val b = boards[board - 1]
        val found = run.found
        return PlayState(
            level = b.level,
            lives = 0,
            phase = Phase.DEALING,
            board = b,
            habitat = habitatOf(b.level),
            boardKey = board - 1,
            boardTimeMs = HideReducer.BOARD_MS,
            // Board 1 has nothing found yet: the Hunt hint; then "N found so far".
            message = if (board == 1) PlayMessage.Hint else PlayMessage.FoundSoFar(found),
            progress = BoardCount(board, TodaysHide.BOARDS),
        )
    }

    private fun pause(event: RunEvent, reason: PauseReason) {
        apply(reducer.reduce(run, event), reason)
    }

    private fun apply(next: HideRunState, reason: PauseReason? = null) {
        run = next
        val paused = next is HideRunState.Paused
        _state.update {
            it.copy(
                phase = phaseOf(next),
                pause = if (paused) reason else null,
                progress = BoardCount(next.board, TodaysHide.BOARDS),
            )
        }
        if (next is HideRunState.Paused) _remaining.value = next.remainingMs
    }

    private fun after(ms: Long, block: suspend () -> Unit) {
        pending?.cancel()
        pending = scope.launch {
            delay(ms)
            block()
        }
    }

    private fun phaseOf(s: HideRunState): Phase = when (s) {
        is HideRunState.Dealing -> Phase.DEALING
        is HideRunState.Playing -> Phase.PLAYING
        is HideRunState.Revealing -> if (s.cause == HideReveal.FOUND) Phase.REVEAL_FOUND else Phase.REVEAL_TIMEOUT
        is HideRunState.Paused -> Phase.PAUSED
        is HideRunState.Over -> Phase.OVER
    }

    private companion object {
        const val NANOS_PER_MS = 1_000_000L
        const val NO_BOARD = -1
    }
}
