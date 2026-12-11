package com.simobr.spotthechameleon.core.domain.run

import com.simobr.spotthechameleon.core.domain.rng.SplitMix64

/** Timings of a Hunt board from LOGIC L8 and the 09–11 captions, in milliseconds. */
object RunTiming {
    /** L8: Revealing (1.1 s): 500 ms sequence + 600 ms hold (09). */
    const val REVEAL_FOUND_MS = 1_100L

    /** 11: time out → "chameleon reveals itself (as 09 but no toast, 400 ms)". */
    const val REVEAL_TIMEOUT_MS = 400L

    /** 10: "Last life: → 13 Run over after the shake" (300 ms). */
    const val WRONG_SHAKE_MS = 300L

    /** 11: "Trigger: remaining ≤ 3.0 s". */
    const val LOW_MS = 3_000L

    /** 11: a tick each whole second in the last 3 s; the one at 1 s is higher. */
    const val HIGH_TICK_SECOND = 1

    const val MS_PER_S = 1_000L
}

/** The last-3-seconds countdown (06, 11). */
object Countdown {

    /** Whether the timer shows the low state (11). */
    fun isLow(remainingMs: Long): Boolean = remainingMs <= RunTiming.LOW_MS

    /**
     * The whole seconds (3, 2, 1) the timer crossed going from [beforeMs] to [afterMs] remaining,
     * largest first. Crossing 3 000 ms → 3 etc. Reaching 0 is the timeout, not a tick.
     */
    fun ticksCrossed(beforeMs: Long, afterMs: Long): List<Int> {
        val last = (RunTiming.LOW_MS / RunTiming.MS_PER_S).toInt()
        return (last downTo 1).filter { s ->
            val at = s * RunTiming.MS_PER_S
            beforeMs > at && afterMs <= at
        }
    }

    /** Seconds with one decimal as shown ("7.8 s"): rounded up to the tenth, so 0.0 only at the end. */
    fun tenths(remainingMs: Long): Int = ((remainingMs.coerceAtLeast(0) + TENTH_MS - 1) / TENTH_MS).toInt()

    /** Whole seconds left, rounded up, so 0 only at the end (the Speed clock, L11). */
    fun wholeSeconds(remainingMs: Long): Int = ((remainingMs.coerceAtLeast(0) + RunTiming.MS_PER_S - 1) / RunTiming.MS_PER_S).toInt()

    /** 09: "Found in 4.2 s": the real time taken, rounded to the nearest tenth. */
    fun takenTenths(takenMs: Long): Int = ((takenMs.coerceAtLeast(0) + TENTH_MS / 2) / TENTH_MS).toInt()

    private const val TENTH_MS = 100L
}

/**
 * Board seeds of a run: board k (0, 1, 2 …, a timed-out level counts as a new board) uses
 * SplitMix64(runSeed + k). Board 0 of seed S at level L is exactly make_board(SplitMix64(S), L) of
 * tools/ref, so a debug seed can be checked against the reference. Squint draws from the same rng,
 * after makeBoard.
 */
object BoardSeeds {
    fun rng(runSeed: Long, board: Int): SplitMix64 = SplitMix64(runSeed + board)
}
