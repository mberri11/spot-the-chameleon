package com.simobr.spotthechameleon.core.domain.speed

import com.simobr.spotthechameleon.core.domain.run.RunEvent

/**
 * One Speed run (LOGIC L11): one 60 s clock for the whole run, no lives, no Squint, no second
 * chance. Board k uses Hunt level k, so the board on screen is always level [found] + 1. A find
 * deals the next board at once (no reveal); a wrong tap takes 2 s off the clock (never below 0).
 * The clock reaching 0 ends the run; so does Leave. Score = [found].
 */
sealed interface SpeedRunState {
    val found: Int
    val remainingMs: Long

    /** Board k = Hunt level k. */
    val level: Int get() = found + 1

    /** The first board's tiles popping in: the clock has not started. Later boards are dealt at once. */
    data class Dealing(override val found: Int, override val remainingMs: Long) : SpeedRunState

    data class Playing(override val found: Int, override val remainingMs: Long) : SpeedRunState

    /** Back / ✕ (Leave dialog) or ON_PAUSE: the clock is frozen. */
    data class Paused(override val found: Int, override val remainingMs: Long) : SpeedRunState

    data class Over(override val found: Int, override val remainingMs: Long, val cause: SpeedOverCause) : SpeedRunState
}

enum class SpeedOverCause { TIME_UP, LEFT }

/**
 * The Speed state machine as a pure reducer over the Hunt's [RunEvent]s. Reveal, Second chance
 * and Exit do not exist here and are ignored, like any event a state does not list.
 */
class SpeedReducer {

    fun start(): SpeedRunState = SpeedRunState.Dealing(found = 0, remainingMs = TOTAL_MS)

    fun reduce(state: SpeedRunState, event: RunEvent): SpeedRunState = when (state) {
        is SpeedRunState.Dealing -> when (event) {
            RunEvent.TilesIn -> SpeedRunState.Playing(state.found, state.remainingMs)
            else -> state
        }

        is SpeedRunState.Playing -> when (event) {
            RunEvent.TapOdd -> state.copy(found = state.found + 1)
            RunEvent.TapWrong -> clock(state, WRONG_TAP_MS)
            is RunEvent.Tick -> clock(state, event.elapsedMs)
            RunEvent.Back, RunEvent.OnPause -> SpeedRunState.Paused(state.found, state.remainingMs)
            else -> state
        }

        is SpeedRunState.Paused -> when (event) {
            RunEvent.Keep -> SpeedRunState.Playing(state.found, state.remainingMs)
            RunEvent.Leave -> SpeedRunState.Over(state.found, state.remainingMs, SpeedOverCause.LEFT)
            else -> state
        }

        is SpeedRunState.Over -> state
    }

    /** Takes [ms] off the clock; at 0 the run is over. */
    private fun clock(state: SpeedRunState.Playing, ms: Long): SpeedRunState {
        val left = (state.remainingMs - ms).coerceAtLeast(0)
        return if (left > 0) state.copy(remainingMs = left) else SpeedRunState.Over(state.found, 0, SpeedOverCause.TIME_UP)
    }

    companion object {
        /** L11: 60 s total on one clock. */
        const val TOTAL_SECONDS = 60
        const val TOTAL_MS = TOTAL_SECONDS * 1_000L

        /** L11: a wrong tap costs 2 s. */
        const val WRONG_TAP_SECONDS = 2
        const val WRONG_TAP_MS = WRONG_TAP_SECONDS * 1_000L
    }
}

/** L11 records: speedBest is the best score; a run beats it with more boards found. */
object SpeedRecords {
    fun isNewBest(found: Int, speedBest: Int): Boolean = found > speedBest

    fun best(found: Int, speedBest: Int): Int = maxOf(found, speedBest)
}
