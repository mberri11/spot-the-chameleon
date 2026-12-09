package com.simobr.spotthechameleon.core.domain.run

/**
 * A Hunt run (LOGIC L8). Every state carries the level, the lives left and whether the run's one
 * second chance was used. Time is in milliseconds.
 */
sealed interface RunState {
    val level: Int
    val lives: Int
    val secondChanceUsed: Boolean

    /** Tiles popping in; the timer has not started. */
    data class Dealing(override val level: Int, override val lives: Int, override val secondChanceUsed: Boolean) : RunState

    data class Playing(
        override val level: Int,
        override val lives: Int,
        override val secondChanceUsed: Boolean,
        val remainingMs: Long,
    ) : RunState

    /** The chameleon shows itself: found (then the next level) or timed out (then same level or Over). */
    data class Revealing(
        override val level: Int,
        override val lives: Int,
        override val secondChanceUsed: Boolean,
        val cause: RevealCause,
    ) : RunState

    /** Back/✕ (Leave dialog) or ON_PAUSE: the timer is frozen at [remainingMs]. */
    data class Paused(
        override val level: Int,
        override val lives: Int,
        override val secondChanceUsed: Boolean,
        val remainingMs: Long,
    ) : RunState

    data class Over(
        override val level: Int,
        override val lives: Int,
        override val secondChanceUsed: Boolean,
        val cause: OverCause,
    ) : RunState {
        /** 13 Run over: levels cleared = last level − 1. */
        val levelsCleared: Int get() = level - 1
    }

    /** Hunt again / Home was tapped on 13/14. The caller checks the interstitial rule, then navigates. */
    data class Exited(
        override val level: Int,
        override val lives: Int,
        override val secondChanceUsed: Boolean,
        val target: ExitTarget,
    ) : RunState
}

enum class RevealCause { FOUND, TIMED_OUT }

enum class OverCause { NO_LIVES, LEFT }

enum class ExitTarget { HUNT_AGAIN, HOME }

sealed interface RunEvent {
    /** The deal animation finished: the timer starts now. */
    data object TilesIn : RunEvent

    data object TapOdd : RunEvent

    data object TapWrong : RunEvent

    /** [elapsedMs] of play time passed. Reaching 0 is the timeout. */
    data class Tick(val elapsedMs: Long) : RunEvent

    data object RevealDone : RunEvent

    /** Back gesture or ✕. */
    data object Back : RunEvent

    /** Lifecycle ON_PAUSE (app backgrounded). */
    data object OnPause : RunEvent

    /** "Keep hunting" in the Leave dialog. */
    data object Keep : RunEvent

    /** "Leave" in the Leave dialog. */
    data object Leave : RunEvent

    /** The rewarded ad for Second chance paid out (onUserEarnedReward). */
    data object SecondChanceRewarded : RunEvent

    data class Exit(val target: ExitTarget) : RunEvent
}
