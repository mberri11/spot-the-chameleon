package com.simobr.spotthechameleon.core.domain

import com.simobr.spotthechameleon.core.domain.hide.DailyStats
import com.simobr.spotthechameleon.core.domain.hide.HideGate
import com.simobr.spotthechameleon.core.domain.hide.HideRecord
import com.simobr.spotthechameleon.core.domain.hide.HideRules
import com.simobr.spotthechameleon.core.domain.hide.StreakDot.MISSED
import com.simobr.spotthechameleon.core.domain.hide.StreakDot.PLAYED
import com.simobr.spotthechameleon.core.domain.hide.StreakDot.TODAY
import com.simobr.spotthechameleon.core.domain.hide.TodaysHide
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertSame
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.LocalDate
import java.time.LocalTime

class HideRulesTest {

    private val nov29 = LocalDate.of(2026, 11, 29)
    private val nov28 = nov29.minusDays(1)

    @Test
    fun gateIntroResultAndTheKilledHide() {
        assertEquals(HideGate.Intro, HideRules.gate(null, nov29))
        // Played today → 18.
        assertEquals(HideGate.Result(nov29), HideRules.gate(HideRecord(nov29, List(20) { true }, 1, finished = true), nov29))
        // Played yesterday → today's intro.
        assertEquals(HideGate.Intro, HideRules.gate(HideRecord(nov28, List(20) { true }, 1, finished = true), nov29))
        // Killed mid-hide (never finished), even yesterday → 18 with the boards so far, never a replay.
        assertEquals(HideGate.Result(nov28), HideRules.gate(HideRecord(nov28, listOf(true, false), 1), nov29))
        assertEquals(HideGate.Result(nov29), HideRules.gate(HideRecord(nov29, emptyList(), 1), nov29))
    }

    @Test
    fun onceADay() {
        assertTrue(HideRules.canStart(null, nov29))
        assertFalse(HideRules.canStart(HideRecord(nov29, emptyList(), 1), nov29))
        assertFalse(HideRules.canStart(HideRecord(nov29, List(20) { true }, 1, finished = true), nov29))
        assertTrue(HideRules.canStart(HideRecord(nov28, List(20) { true }, 1, finished = true), nov29))
        // A hide still open (never finished) blocks a new one until 18 has finished it.
        assertFalse(HideRules.canStart(HideRecord(nov28, listOf(true), 1), nov29))
    }

    @Test
    fun boardsAreAddedOnlyToTheOpenHideOfItsDate() {
        val open = HideRules.started(nov28, 5)
        assertEquals(HideRecord(nov28, emptyList(), 5), open)
        // Across midnight the hide keeps its date: board results for nov28 still land.
        val one = HideRules.afterBoard(open, nov28, true)
        assertEquals(listOf(true), one!!.results)
        assertSame(one, HideRules.afterBoard(one, nov29, false)) // other date
        val done = one.copy(finished = true)
        assertSame(done, HideRules.afterBoard(done, nov28, false)) // finished
        val full = open.copy(results = List(20) { false })
        assertSame(full, HideRules.afterBoard(full, nov28, true)) // 20 already
        assertNull(HideRules.afterBoard(null, nov28, true))
    }

    @Test
    fun streakPlusOneIfYesterdayElseOneAndTotalAndDayOne() {
        val rec = HideRecord(nov29, List(17) { true } + List(3) { false }, 1)
        val after = HideRules.finished(DailyStats(firstDate = LocalDate.of(2026, 10, 20), lastDate = nov28, lastScore = 18, streak = 5, total = 40), rec)
        assertEquals(DailyStats(LocalDate.of(2026, 10, 20), nov29, 17, 6, 41), after)
        val gap = HideRules.finished(DailyStats(lastDate = nov29.minusDays(2), streak = 5, total = 3), rec)
        assertEquals(1, gap.streak)
        val first = HideRules.finished(DailyStats(), rec)
        assertEquals(DailyStats(nov29, nov29, 17, 1, 1), first)
    }

    @Test
    fun dayNumberCountsFromThePlayersFirstHide() {
        assertEquals(1, HideRules.dayNumber(null, nov29))
        assertEquals(1, HideRules.dayNumber(nov29, nov29))
        assertEquals(41, HideRules.dayNumber(LocalDate.of(2026, 10, 20), nov29))
        assertEquals(1, HideRules.dayNumber(nov29, nov28)) // phone date set back: never below 1
    }

    @Test
    fun streakShownTodayAndTheFrame16Dots() {
        val five = DailyStats(lastDate = nov28, streak = 5, total = 5)
        assertEquals(5, HideRules.streakOn(five, nov29))
        // Frame 16: grey, five green, sun (today not played yet).
        assertEquals(listOf(MISSED, PLAYED, PLAYED, PLAYED, PLAYED, PLAYED, TODAY), HideRules.week(five, nov29))
        // Broken streak: 0 and no green.
        val old = DailyStats(lastDate = nov29.minusDays(2), streak = 5)
        assertEquals(0, HideRules.streakOn(old, nov29))
        assertEquals(List(6) { MISSED } + TODAY, HideRules.week(old, nov29))
        // Played today: today is green too.
        val today = DailyStats(lastDate = nov29, streak = 9)
        assertEquals(List(7) { PLAYED }, HideRules.week(today, nov29))
        assertEquals(List(6) { MISSED } + TODAY, HideRules.week(DailyStats(), nov29))
    }

    @Test
    fun missedBoardsAndShareSquares() {
        val frame18 = List(20) { it + 1 !in setOf(15, 18, 20) }
        assertEquals(listOf(15, 18, 20), HideRules.missed(frame18))
        assertEquals("GGGGGGGGGGGGGG.GG.G.", HideRules.squares(frame18, "G", "."))
        // Left after 3 boards: the 17 never played count as missed.
        val left = listOf(true, false, true)
        assertEquals(listOf(2) + (4..20).toList(), HideRules.missed(left))
        assertEquals(TodaysHide.BOARDS, HideRules.squares(left, "G", ".").length)
    }

    @Test
    fun nextHideIsTheTimeToLocalMidnightRoundedUp() {
        assertEquals(6 * 60 + 12L, HideRules.minutesToNextHide(nov29.atTime(LocalTime.of(17, 48))))
        assertEquals(6 * 60 + 13L, HideRules.minutesToNextHide(nov29.atTime(LocalTime.of(17, 47, 30)))) // rounded up
        assertEquals(1L, HideRules.minutesToNextHide(nov29.atTime(LocalTime.of(23, 59, 59))))
        assertEquals(24 * 60L, HideRules.minutesToNextHide(nov29.atStartOfDay()))
    }

    @Test
    fun playedOnIsAnyHideStartedToday() {
        val today = java.time.LocalDate.of(2026, 12, 11)
        assertEquals(false, HideRules.playedOn(null, today))
        assertEquals(true, HideRules.playedOn(HideRecord(today, emptyList(), 1), today))
        assertEquals(true, HideRules.playedOn(HideRecord(today, listOf(true), 1, finished = true), today))
        assertEquals(false, HideRules.playedOn(HideRecord(today.minusDays(1), listOf(true), 1), today))
    }
}
