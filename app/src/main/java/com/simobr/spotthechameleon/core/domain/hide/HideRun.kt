package com.simobr.spotthechameleon.core.domain.hide

import com.simobr.spotthechameleon.core.domain.run.RunEvent

/**
 * One Today's Hide on screen (LOGIC L7, caption 17): 20 boards, [TodaysHide.SECONDS_PER_BOARD] each,
 * no lives, one tap per board. A right tap reveals (09) and counts as found; a wrong tap or a time
 * out is a quick reveal and counts as missed; then the next board. Back / ✕ pauses (Leave dialog);
 * Leave ends the hide with the boards so far. [results] holds one entry per board played (true =
 * found), so [board] − 1 boards are done while a board is on screen.
 */
sealed interface HideRunState {
    /** The board on screen, 1…20. */
    val board: Int
    val results: List<Boolean>

    val found: Int get() = results.count { it }

    /** Tiles popping in; the timer has not started. */
    data class Dealing(override val board: Int, override val results: List<Boolean>) : HideRunState

    data class Playing(override val board: Int, override val results: List<Boolean>, val remainingMs: Long) : HideRunState

    /** The board is judged ([results] already holds it); the chameleon shows itself, then the next board. */
    data class Revealing(override val board: Int, override val results: List<Boolean>, val cause: HideReveal) : HideRunState

    /** Back / ✕ (Leave dialog) or ON_PAUSE: the timer is frozen at [remainingMs]. */
    data class Paused(override val board: Int, override val results: List<Boolean>, val remainingMs: Long) : HideRunState

    /** All 20 boards played, or left: 18 shows [results]. */
    data class Over(override val board: Int, override val results: List<Boolean>, val cause: HideOverCause) : HideRunState
}

enum class HideReveal { FOUND, WRONG, TIMED_OUT }

enum class HideOverCause { FINISHED, LEFT }

/**
 * The Today's Hide state machine as a pure reducer over the Hunt's [RunEvent]s (L8 shapes, L7
 * rules). Second chance and Exit do not exist here and are ignored, like any event a state does
 * not list.
 */
class HideReducer {

    fun start(): HideRunState = HideRunState.Dealing(board = 1, results = emptyList())

    fun reduce(state: HideRunState, event: RunEvent): HideRunState = when (state) {
        is HideRunState.Dealing -> when (event) {
            RunEvent.TilesIn -> HideRunState.Playing(state.board, state.results, BOARD_MS)
            else -> state
        }

        is HideRunState.Playing -> when (event) {
            RunEvent.TapOdd -> HideRunState.Revealing(state.board, state.results + true, HideReveal.FOUND)
            RunEvent.TapWrong -> HideRunState.Revealing(state.board, state.results + false, HideReveal.WRONG)
            is RunEvent.Tick -> {
                val remaining = state.remainingMs - event.elapsedMs
                if (remaining > 0) {
                    state.copy(remainingMs = remaining)
                } else {
                    HideRunState.Revealing(state.board, state.results + false, HideReveal.TIMED_OUT)
                }
            }
            RunEvent.Back, RunEvent.OnPause -> HideRunState.Paused(state.board, state.results, state.remainingMs)
            else -> state
        }

        is HideRunState.Revealing -> when (event) {
            RunEvent.RevealDone ->
                if (state.board >= TodaysHide.BOARDS) {
                    HideRunState.Over(state.board, state.results, HideOverCause.FINISHED)
                } else {
                    HideRunState.Dealing(state.board + 1, state.results)
                }
            else -> state
        }

        is HideRunState.Paused -> when (event) {
            RunEvent.Keep -> HideRunState.Playing(state.board, state.results, state.remainingMs)
            RunEvent.Leave -> HideRunState.Over(state.board, state.results, HideOverCause.LEFT)
            else -> state
        }

        is HideRunState.Over -> state
    }

    companion object {
        /** L7: 12 s every board, whatever the Hunt level's own time is. */
        const val BOARD_MS = TodaysHide.SECONDS_PER_BOARD * 1_000L
    }
}
