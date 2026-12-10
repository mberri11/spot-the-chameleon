package com.simobr.spotthechameleon.core.domain.run

import com.simobr.spotthechameleon.core.domain.rng.SplitMix64

/**
 * Squint (screen 12, LOGIC L5): costs 3 crickets, once per board. Greys out half of the
 * non-chameleon tiles (rounded down: 17 of 35 on 6×6, as frame 12). The returned order is the
 * random order the tiles fade in.
 */
object Squint {

    /** Tiles hidden on an [n]×[n] board whose chameleon is at [oddIndex]. */
    fun hiddenCount(n: Int): Int = (n * n - 1) / 2

    /**
     * A partial Fisher–Yates shuffle of the non-chameleon tiles with the pinned [rng] (the board's
     * own rng after makeBoard), first [hiddenCount] taken. Never contains [oddIndex].
     */
    fun pick(rng: SplitMix64, n: Int, oddIndex: Int): List<Int> {
        val pool = (0 until n * n).filter { it != oddIndex }.toMutableList()
        val count = hiddenCount(n)
        for (i in 0 until count) {
            val j = i + rng.nextInt(pool.size - i)
            val t = pool[i]
            pool[i] = pool[j]
            pool[j] = t
        }
        return pool.subList(0, count).toList()
    }
}
