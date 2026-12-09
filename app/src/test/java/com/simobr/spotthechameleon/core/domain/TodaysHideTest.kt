package com.simobr.spotthechameleon.core.domain

import com.simobr.spotthechameleon.core.domain.board.BoardGenerator
import com.simobr.spotthechameleon.core.domain.hide.TodaysHide
import com.simobr.spotthechameleon.core.domain.rng.fnv1a64
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotEquals
import org.junit.Test
import java.time.LocalDate

class TodaysHideTest {

    private val hide = TodaysHide(BoardGenerator(TestContent.levelTable))

    @Test
    fun seedIsFnvOfHideDashYyyymmdd() {
        assertEquals(20261203, TodaysHide.yyyymmdd(LocalDate.of(2026, 12, 3)))
        assertEquals(20270101, TodaysHide.yyyymmdd(LocalDate.of(2027, 1, 1)))
        assertEquals(fnv1a64("hide-20261203"), TodaysHide.seed(20261203))
    }

    @Test
    fun boardBUsesHuntLevelBPlus2() {
        assertEquals(3, TodaysHide.levelFor(1))
        assertEquals(16, TodaysHide.levelFor(14)) // 17: "board 14 uses level-16 difficulty"
        assertEquals(22, TodaysHide.levelFor(20))
        assertEquals((3..22).toList(), hide.boards(LocalDate.of(2026, 12, 3)).map { it.level })
    }

    @Test
    fun twentyBoardsTwelveSecondsNoLives() {
        assertEquals(20, TodaysHide.BOARDS)
        assertEquals(12, TodaysHide.SECONDS_PER_BOARD)
        assertEquals(20, hide.boards(20261203).size)
    }

    @Test
    fun sameDateSameBoardsOtherDateOtherBoards() {
        val day = LocalDate.of(2026, 12, 9)
        assertEquals(hide.boards(day), hide.boards(day))
        assertNotEquals(hide.boards(day), hide.boards(day.plusDays(1)))
    }

    @Test(expected = IllegalArgumentException::class)
    fun boardOutsideOneToTwentyIsRejected() {
        TodaysHide.levelFor(21)
    }
}
