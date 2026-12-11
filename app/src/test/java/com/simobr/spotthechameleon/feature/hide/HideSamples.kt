package com.simobr.spotthechameleon.feature.hide

import com.simobr.spotthechameleon.core.domain.hide.StreakDot
import com.simobr.spotthechameleon.feature.hide.state.HideIntroUiState
import com.simobr.spotthechameleon.feature.hide.state.HideResultUiState
import com.simobr.spotthechameleon.feature.hide.ui.HideResultActions
import java.time.LocalDate

/** The frames' fixed values (specs 16, 18). */
object HideSamples {
    /** 16: Day 41 · Sunday 29 November, streak 5 (yesterday played), today not played. */
    val frame16 = HideIntroUiState(
        day = 41,
        date = LocalDate.of(2026, 11, 29),
        boards = 20,
        seconds = 12,
        reward = 10,
        streak = 5,
        dots = listOf(StreakDot.MISSED) + List(5) { StreakDot.PLAYED } + StreakDot.TODAY,
    )

    /** 18: Day 41, 17 / 20, boards 15, 18 and 20 missed, streak 6, +10, 6 h 12 min to midnight. */
    val frame18 = HideResultUiState(
        day = 41,
        results = List(20) { it + 1 !in setOf(15, 18, 20) },
        found = 17,
        total = 20,
        missed = listOf(15, 18, 20),
        streak = 6,
        crickets = 10,
        nextHideMinutes = 6 * 60 + 12L,
    )

    val noop = HideResultActions({}, {}, {}, {}, {}, {})
}
