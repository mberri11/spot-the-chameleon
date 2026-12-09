package com.simobr.spotthechameleon.core.domain.run

import com.simobr.spotthechameleon.core.domain.level.LevelTable

/**
 * The Hunt run state machine (LOGIC L8) as a pure reducer. An event a state does not list leaves
 * the state unchanged (e.g. Back during a reveal is ignored, 09).
 */
class RunReducer(private val levels: LevelTable) {

    /** A new run: level 1, [START_LIVES] lives, dealing. */
    fun start(): RunState = RunState.Dealing(level = FIRST_LEVEL, lives = START_LIVES, secondChanceUsed = false)

    fun reduce(state: RunState, event: RunEvent): RunState = when (state) {
        is RunState.Dealing -> when (event) {
            RunEvent.TilesIn -> RunState.Playing(state.level, state.lives, state.secondChanceUsed, fullTimeMs(state.level))
            else -> state
        }

        is RunState.Playing -> when (event) {
            RunEvent.TapOdd -> RunState.Revealing(state.level, state.lives, state.secondChanceUsed, RevealCause.FOUND)
            RunEvent.TapWrong -> {
                val lives = state.lives - 1
                if (lives > 0) {
                    state.copy(lives = lives)
                } else {
                    RunState.Over(state.level, lives, state.secondChanceUsed, OverCause.NO_LIVES)
                }
            }
            is RunEvent.Tick -> {
                val remaining = state.remainingMs - event.elapsedMs
                if (remaining > 0) {
                    state.copy(remainingMs = remaining)
                } else {
                    RunState.Revealing(state.level, state.lives - 1, state.secondChanceUsed, RevealCause.TIMED_OUT)
                }
            }
            RunEvent.Back, RunEvent.OnPause ->
                RunState.Paused(state.level, state.lives, state.secondChanceUsed, state.remainingMs)
            else -> state
        }

        is RunState.Revealing -> when (event) {
            RunEvent.RevealDone -> when {
                state.cause == RevealCause.FOUND ->
                    RunState.Dealing(state.level + 1, state.lives, state.secondChanceUsed)
                state.lives > 0 -> RunState.Dealing(state.level, state.lives, state.secondChanceUsed)
                else -> RunState.Over(state.level, state.lives, state.secondChanceUsed, OverCause.NO_LIVES)
            }
            else -> state
        }

        is RunState.Paused -> when (event) {
            RunEvent.Keep -> RunState.Playing(state.level, state.lives, state.secondChanceUsed, state.remainingMs)
            RunEvent.Leave -> RunState.Over(state.level, state.lives, state.secondChanceUsed, OverCause.LEFT)
            else -> state
        }

        is RunState.Over -> when (event) {
            RunEvent.SecondChanceRewarded ->
                if (state.secondChanceUsed) {
                    state
                } else {
                    RunState.Dealing(state.level, lives = SECOND_CHANCE_LIVES, secondChanceUsed = true)
                }
            is RunEvent.Exit -> RunState.Exited(state.level, state.lives, state.secondChanceUsed, event.target)
            else -> state
        }

        is RunState.Exited -> state
    }

    private fun fullTimeMs(level: Int): Long = levels.spec(level).timeS * MS_PER_S

    companion object {
        const val FIRST_LEVEL = 1

        /** 07: "Lives: 2 of 3". Lives do not refill between levels. */
        const val START_LIVES = 3

        /** L8: second chance → Dealing(same, lives = 1). Once per run (13). */
        const val SECOND_CHANCE_LIVES = 1

        private const val MS_PER_S = 1000L
    }
}
