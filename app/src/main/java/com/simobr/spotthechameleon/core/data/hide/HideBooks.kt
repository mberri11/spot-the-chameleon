package com.simobr.spotthechameleon.core.data.hide

import androidx.lifecycle.SavedStateHandle
import com.simobr.spotthechameleon.core.data.content.ContentRepository
import com.simobr.spotthechameleon.core.domain.hide.DailyStats
import java.time.LocalDate
import javax.inject.Inject
import javax.inject.Singleton

/**
 * Picks the book a hide screen uses: the stored one, or — when the saved state carries
 * [ARG_LAB_DATE] (the debug Hide lab's intent extra) — the lab's memory book for that date.
 */
@Singleton
class HideBooks @Inject constructor(
    private val stored: StoredHideBook,
    private val content: ContentRepository,
) {
    private var lab: MemoryHideBook? = null
    private var labDate: LocalDate? = null

    fun of(savedState: SavedStateHandle): HideBook {
        val date = savedState.get<String>(ARG_LAB_DATE)?.let(LocalDate::parse) ?: return stored
        return lab?.takeIf { labDate == date } ?: openLab(date)
    }

    /** A fresh lab hide for [date]: [stats] before it, [crickets] to Squint with. Nothing is saved. */
    fun openLab(date: LocalDate, stats: DailyStats = DailyStats(), crickets: Int = LAB_CRICKETS): MemoryHideBook =
        MemoryHideBook(date, content.species.species, stats, crickets).also {
            lab = it
            labDate = date
        }

    companion object {
        /** Debug only: run 16 → 17 → 18 for this ISO date in memory. */
        const val ARG_LAB_DATE = "hide_lab_date"

        /** Frame 17's chip. */
        const val LAB_CRICKETS = 14
    }
}
