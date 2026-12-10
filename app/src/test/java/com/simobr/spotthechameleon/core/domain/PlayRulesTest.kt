package com.simobr.spotthechameleon.core.domain

import com.simobr.spotthechameleon.core.domain.board.BoardGenerator
import com.simobr.spotthechameleon.core.domain.level.LevelTable
import com.simobr.spotthechameleon.core.domain.rng.SplitMix64
import com.simobr.spotthechameleon.core.domain.run.BoardSeeds
import com.simobr.spotthechameleon.core.domain.run.Countdown
import com.simobr.spotthechameleon.core.domain.run.Squint
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

/** P06 play rules: Squint, the countdown, board seeds. */
class PlayRulesTest {

    @Test
    fun squintHidesHalfTheOtherTilesRoundedDown() {
        assertEquals(17, Squint.hiddenCount(6)) // frame 12: 17 of 35
        assertEquals(1, Squint.hiddenCount(2))
        assertEquals(31, Squint.hiddenCount(8))
    }

    @Test
    fun squintNeverHidesTheChameleonAndPicksDistinctTiles() {
        for (n in 2..8) {
            for (seed in 0L until 50L) {
                val odd = SplitMix64(seed xor n.toLong()).nextInt(n * n)
                val picked = Squint.pick(SplitMix64(seed), n, odd)
                assertEquals(Squint.hiddenCount(n), picked.size)
                assertEquals(picked.size, picked.toSet().size)
                assertFalse(odd in picked)
                assertTrue(picked.all { it in 0 until n * n })
            }
        }
    }

    @Test
    fun squintIsPinnedToTheSeed() {
        assertEquals(Squint.pick(SplitMix64(42), 6, 21), Squint.pick(SplitMix64(42), 6, 21))
    }

    @Test
    fun ticksAtThreeTwoOneOnly() {
        assertEquals(emptyList<Int>(), Countdown.ticksCrossed(5_000, 3_001))
        assertEquals(listOf(3), Countdown.ticksCrossed(3_010, 3_000))
        assertEquals(listOf(2), Countdown.ticksCrossed(2_016, 1_999))
        assertEquals(listOf(1), Countdown.ticksCrossed(1_001, 990))
        assertEquals(emptyList<Int>(), Countdown.ticksCrossed(990, 0))
        // A long frame crosses two seconds: both ticks, largest first.
        assertEquals(listOf(3, 2), Countdown.ticksCrossed(3_100, 1_900))
    }

    @Test
    fun lowAtThreeSecondsAndTenthsRoundUp() {
        assertFalse(Countdown.isLow(3_001))
        assertTrue(Countdown.isLow(3_000))
        assertEquals(150, Countdown.tenths(15_000))
        assertEquals(78, Countdown.tenths(7_750))
        assertEquals(1, Countdown.tenths(1))
        assertEquals(0, Countdown.tenths(0))
    }

    @Test
    fun boardZeroOfASeedIsTheReferenceBoard() {
        val gen = BoardGenerator(LevelTable(TestContent.levels))
        assertEquals(gen.makeBoard(SplitMix64(42), 12), gen.makeBoard(BoardSeeds.rng(42, 0), 12))
        assertEquals(gen.makeBoard(SplitMix64(43), 12), gen.makeBoard(BoardSeeds.rng(42, 1), 12))
    }
}
