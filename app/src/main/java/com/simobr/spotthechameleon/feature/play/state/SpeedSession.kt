package com.simobr.spotthechameleon.feature.play.state

import com.simobr.spotthechameleon.core.domain.board.Board
import com.simobr.spotthechameleon.core.domain.board.BoardGenerator
import com.simobr.spotthechameleon.core.domain.level.LevelTable
import com.simobr.spotthechameleon.core.domain.run.BoardSeeds
import com.simobr.spotthechameleon.core.domain.run.Countdown
import com.simobr.spotthechameleon.core.domain.run.RunEvent
import com.simobr.spotthechameleon.core.domain.run.RunTiming
import com.simobr.spotthechameleon.core.domain.speed.SpeedReducer
import com.simobr.spotthechameleon.core.domain.speed.SpeedRunState
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.receiveAsFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

/**
 * A Speed run on screen (LOGIC L11) in the play screen: the [SpeedReducer], one 60 s clock, board
 * k = Hunt level k from [BoardSeeds.rng] (runSeed, k − 1). A find deals the next board at once (no
 * reveal, no pop-in); a wrong tap shakes and takes 2 s. No Squint. [PlayState.clock] tells the
 * screen to show the clock in place of the lives. [PlayEvent.RUN_OVER] = time up or Leave.
 */
class SpeedSession(
    private val reducer: SpeedReducer,
    private val generator: BoardGenerator,
    private val levels: LevelTable,
    private val runSeed: Long,
    private val scope: CoroutineScope,
    /** Settings.cvdFriendly, read at every deal: lightness-only boards (BoardGenerator.makeBoard). */
    private val cvdFriendly: () -> Boolean = { false },
    private val feedback: (PlayFeedback) -> Unit,
) {
    private var run: SpeedRunState = reducer.start()
    private var wrongSerial = 0
    private var carryNanos = 0L

    private val _state = MutableStateFlow(stateFor(board(run.level), Phase.DEALING))
    val state: StateFlow<PlayState> = _state.asStateFlow()

    private val _remaining = MutableStateFlow(SpeedReducer.TOTAL_MS)

    /** The run clock in ms; changes every frame while playing (read it in the draw phase). */
    val remainingMs: StateFlow<Long> = _remaining.asStateFlow()

    private val _events = Channel<PlayEvent>(Channel.BUFFERED)
    val events: Flow<PlayEvent> = _events.receiveAsFlow()

    /** Boards found so far: the score. */
    val found: Int get() = run.found

    init {
        feedback(PlayFeedback.DEAL)
    }

    /** The first board's tiles are in: the clock starts. */
    fun onDealt() {
        if (run !is SpeedRunState.Dealing) return
        apply(reducer.reduce(run, RunEvent.TilesIn))
        carryNanos = 0
    }

    fun onFrame(deltaNanos: Long) {
        val playing = run as? SpeedRunState.Playing ?: return
        carryNanos += deltaNanos
        val ms = carryNanos / NANOS_PER_MS
        if (ms == 0L) return
        carryNanos -= ms * NANOS_PER_MS
        clock(playing, reducer.reduce(playing, RunEvent.Tick(ms)))
    }

    fun onTileDown(index: Int) {
        val playing = run as? SpeedRunState.Playing ?: return
        if (index == _state.value.board.oddIndex) {
            val next = reducer.reduce(playing, RunEvent.TapOdd)
            run = next
            feedback(PlayFeedback.FOUND)
            // The next board at once: no reveal, no pop-in, the clock keeps running.
            _state.value = stateFor(board(next.level), Phase.PLAYING).copy(message = PlayMessage.FoundSoFar(next.found))
        } else {
            wrongSerial += 1
            _state.update {
                it.copy(
                    wrong = WrongTapAt(index, wrongSerial),
                    message = PlayMessage.Penalty(SpeedReducer.WRONG_TAP_SECONDS),
                )
            }
            feedback(PlayFeedback.WRONG)
            clock(playing, reducer.reduce(playing, RunEvent.TapWrong))
        }
    }

    fun onBack() {
        when (run) {
            is SpeedRunState.Playing -> pause(RunEvent.Back, PauseReason.LEAVE)
            is SpeedRunState.Paused -> onKeep()
            else -> Unit // ignored while the first board deals and once over
        }
    }

    fun onPause() {
        if (run is SpeedRunState.Playing) pause(RunEvent.OnPause, PauseReason.APP)
    }

    /** Speed never opens a sheet (no Squint): a lifecycle resume waits for Keep hunting. */
    fun onResume() = Unit

    fun onKeep() {
        if (run !is SpeedRunState.Paused) return
        apply(reducer.reduce(run, RunEvent.Keep))
        carryNanos = 0
    }

    /** Leave → 13 with the boards found so far. */
    fun onLeave() {
        if (run !is SpeedRunState.Paused) return
        apply(reducer.reduce(run, RunEvent.Leave))
        scope.launch { _events.send(PlayEvent.RUN_OVER) }
    }

    /** A tick or a wrong tap took time: the ticks at 3, 2, 1, or the end of the run at 0. */
    private fun clock(before: SpeedRunState.Playing, next: SpeedRunState) {
        _remaining.value = next.remainingMs
        if (next is SpeedRunState.Playing) {
            Countdown.ticksCrossed(before.remainingMs, next.remainingMs).forEach { s ->
                feedback(if (s == RunTiming.HIGH_TICK_SECOND) PlayFeedback.TICK_HIGH else PlayFeedback.TICK)
            }
            run = next
        } else {
            apply(next)
            _events.trySend(PlayEvent.RUN_OVER)
        }
    }

    private fun board(level: Int): Board = generator.makeBoard(BoardSeeds.rng(runSeed, level - 1), level, cvdFriendly())

    private fun stateFor(board: Board, phase: Phase) = PlayState(
        level = board.level,
        lives = 0,
        phase = phase,
        board = board,
        habitat = levels.spec(board.level).habitat.name,
        boardKey = board.level - 1,
        boardTimeMs = SpeedReducer.TOTAL_MS,
        clock = true,
    )

    private fun pause(event: RunEvent, reason: PauseReason) = apply(reducer.reduce(run, event), reason)

    private fun apply(next: SpeedRunState, reason: PauseReason? = null) {
        run = next
        _remaining.value = next.remainingMs
        _state.update {
            it.copy(
                phase = when (next) {
                    is SpeedRunState.Dealing -> Phase.DEALING
                    is SpeedRunState.Playing -> Phase.PLAYING
                    is SpeedRunState.Paused -> Phase.PAUSED
                    is SpeedRunState.Over -> Phase.OVER
                },
                pause = if (next is SpeedRunState.Paused) reason else null,
            )
        }
    }

    private companion object {
        const val NANOS_PER_MS = 1_000_000L
    }
}
