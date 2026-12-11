package com.simobr.spotthechameleon.core.domain.hide

import java.time.Duration
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.temporal.ChronoUnit

/**
 * The one Today's Hide of a date, as saved: written when it starts and after every board, so a
 * hide killed mid-way is never played again (it ends with the boards so far). [results] has one
 * entry per board played (true = found). [startedAtMs] keys the +10 reward (once per hide).
 */
data class HideRecord(
    val date: LocalDate,
    val results: List<Boolean>,
    val startedAtMs: Long,
    val finished: Boolean = false,
) {
    val found: Int get() = results.count { it }
}

/** L10 daily fields + the day the player first started a hide (Day 1, Simo P08). */
data class DailyStats(
    val firstDate: LocalDate? = null,
    val lastDate: LocalDate? = null,
    val lastScore: Int? = null,
    val streak: Int = 0,
    val total: Int = 0,
)

/** Where "Today's Hide" leads: the intro (16), or the result of the hide on [date] (18). */
sealed interface HideGate {
    data object Intro : HideGate

    data class Result(val date: LocalDate) : HideGate
}

/** One dot of the 16 streak row: a day of the streak, a day outside it, or today (not played yet). */
enum class StreakDot { PLAYED, MISSED, TODAY }

/**
 * Today's Hide rules around the boards (L7, L10, captions 16 and 18, P08 decisions): once a day,
 * the date it started on, streak, Day number. No anti-cheat for a changed phone date.
 */
object HideRules {

    /** 16 shows 7 dots: the 6 days before today, then today. */
    const val WEEK_DAYS = 7

    /**
     * 16 caption: played today → 18. A hide started and never finished (the app was killed) → 18
     * with the boards so far, never a replay; it keeps the date it started on.
     */
    fun gate(record: HideRecord?, today: LocalDate): HideGate = when {
        record == null -> HideGate.Intro
        !record.finished -> HideGate.Result(record.date)
        record.date == today -> HideGate.Result(record.date)
        else -> HideGate.Intro
    }

    /**
     * 05 card "done": a hide was started on [today] (finished, or left / killed part-way: either way
     * it is never played again today). Not done: no hide today yet, even with an older one still open.
     */
    fun playedOn(record: HideRecord?, today: LocalDate): Boolean = record?.date == today

    /** A hide for [date] may start only if none was started for it and none is still open. */
    fun canStart(record: HideRecord?, date: LocalDate): Boolean = record == null || (record.finished && record.date != date)

    fun started(date: LocalDate, nowMs: Long): HideRecord = HideRecord(date, emptyList(), nowMs)

    /** One more board of the open hide on [date]; anything else (finished, other date, 20 done) is unchanged. */
    fun afterBoard(record: HideRecord?, date: LocalDate, found: Boolean): HideRecord? = when {
        record == null || record.finished || record.date != date || record.results.size >= TodaysHide.BOARDS -> record
        else -> record.copy(results = record.results + found)
    }

    /**
     * L7 on finish or leave, once per hide: streak + 1 if the day before the hide's date was
     * played, else 1; one more hide; last date and score; Day 1 set by the first hide.
     */
    fun finished(stats: DailyStats, record: HideRecord): DailyStats = DailyStats(
        firstDate = stats.firstDate ?: record.date,
        lastDate = record.date,
        lastScore = record.found,
        streak = if (stats.lastDate == record.date.minusDays(1)) stats.streak + 1 else 1,
        total = stats.total + 1,
    )

    /** "Day 41": days since the player's first hide + 1; Day 1 before any hide. */
    fun dayNumber(firstDate: LocalDate?, date: LocalDate): Int =
        if (firstDate == null) 1 else (ChronoUnit.DAYS.between(firstDate, date) + 1).toInt().coerceAtLeast(1)

    /** The streak as it stands on [today]: kept while the last hide was today or yesterday, else 0. */
    fun streakOn(stats: DailyStats, today: LocalDate): Int {
        val last = stats.lastDate ?: return 0
        return if (last == today || last == today.minusDays(1)) stats.streak else 0
    }

    /** 16's dots, oldest first: the current streak's days are played; today is [StreakDot.TODAY] until played. */
    fun week(stats: DailyStats, today: LocalDate): List<StreakDot> {
        val streak = streakOn(stats, today)
        val last = stats.lastDate
        val first = last?.minusDays((streak - 1).toLong())
        return (WEEK_DAYS - 1 downTo 0).map { back ->
            val day = today.minusDays(back.toLong())
            val inStreak = streak > 0 && last != null && first != null && !day.isBefore(first) && !day.isAfter(last)
            when {
                inStreak -> StreakDot.PLAYED
                day == today -> StreakDot.TODAY
                else -> StreakDot.MISSED
            }
        }
    }

    /** 18 "Next hide in 6 h 12 min": whole minutes (rounded up) to the next local midnight. */
    fun minutesToNextHide(now: LocalDateTime): Long {
        val seconds = Duration.between(now, now.toLocalDate().plusDays(1).atStartOfDay()).seconds
        return (seconds + SECONDS_PER_MINUTE - 1) / SECONDS_PER_MINUTE
    }

    private const val SECONDS_PER_MINUTE = 60L

    /** Board numbers (1…20) not found: missed, and those never played when the hide was left. */
    fun missed(results: List<Boolean>): List<Int> = (1..TodaysHide.BOARDS).filter { results.getOrNull(it - 1) != true }

    /** One mark per board, 20 in all (caption 18 share text: found / missed). */
    fun squares(results: List<Boolean>, found: String, missed: String): String =
        (0 until TodaysHide.BOARDS).joinToString("") { if (results.getOrNull(it) == true) found else missed }
}
