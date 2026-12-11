package com.simobr.spotthechameleon.core.data.hide

import com.simobr.spotthechameleon.core.data.progress.Progress
import com.simobr.spotthechameleon.core.data.progress.StoredHide
import com.simobr.spotthechameleon.core.domain.crickets.SpendDecision
import com.simobr.spotthechameleon.core.domain.hide.DailyStats
import com.simobr.spotthechameleon.core.domain.hide.HideRecord
import kotlinx.coroutines.flow.Flow
import java.time.LocalDate

/** What 16 and 18 read: today's date, the last hide started, the daily stats and the equipped species. */
data class HideSnapshot(
    val today: LocalDate,
    val record: HideRecord?,
    val stats: DailyStats,
    val equipped: String,
)

/**
 * A hide finished or left ([HideBook.finish]). [firstTime] = this call finished it (the stats,
 * species and reward were written now); false when it was already finished (18 opened again).
 * [newSpecies]: content ids found by this finish, in sheet-15 queue order.
 */
data class HideFinish(
    val record: HideRecord,
    val stats: DailyStats,
    val firstTime: Boolean,
    val newSpecies: List<String>,
)

/**
 * Where Today's Hide is kept. The app uses [StoredHideBook] (Progress + the crickets ledger); the
 * debug Hide lab uses [MemoryHideBook] (nothing reaches real progress). Writes are applied in the
 * order they are called, and survive the screen that called them.
 */
interface HideBook {
    fun today(): LocalDate

    val snapshot: Flow<HideSnapshot>

    /** Crickets balance (17's chip). */
    val crickets: Flow<Int>

    /**
     * Saves a new hide for [date] (its start) and returns it; null when one was already started
     * for that date or is still open (a killed hide is never replayed).
     */
    suspend fun start(date: LocalDate): HideRecord?

    /** Saves one more board of the open hide on [date]. Queued in call order; returns at once. */
    fun recordBoard(date: LocalDate, found: Boolean)

    /**
     * Finishes the last hide started (finish or leave, L7): streak, total, last date/score, Day 1,
     * species due (L9), and the +10 once per hide. Idempotent. Null when there is no hide.
     */
    suspend fun finish(): HideFinish?

    /** Sheet 15 over 18: Equip. */
    suspend fun equip(speciesId: String)

    /** Squint on a hide board: the same ledger spend as Hunt (caption 17: "allowed, same cost"). */
    suspend fun spendSquint(): SpendDecision
}

fun StoredHide.toDomain(): HideRecord = HideRecord(date, results, startedAtMs, finished)

fun HideRecord.toStored(): StoredHide = StoredHide(date, results, startedAtMs, finished)

fun Progress.dailyStats(): DailyStats = DailyStats(dailyFirstDate, dailyLastDate, dailyLastScore, dailyStreak, dailyTotal)

fun Progress.withDaily(stats: DailyStats): Progress = copy(
    dailyFirstDate = stats.firstDate,
    dailyLastDate = stats.lastDate,
    dailyLastScore = stats.lastScore,
    dailyStreak = stats.streak,
    dailyTotal = stats.total,
)
