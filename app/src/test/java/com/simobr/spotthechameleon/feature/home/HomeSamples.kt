package com.simobr.spotthechameleon.feature.home

import com.simobr.spotthechameleon.core.data.hide.HideSnapshot
import com.simobr.spotthechameleon.core.data.progress.Progress
import com.simobr.spotthechameleon.core.domain.TestContent
import com.simobr.spotthechameleon.core.domain.crickets.Mode
import com.simobr.spotthechameleon.core.domain.hide.DailyStats
import com.simobr.spotthechameleon.feature.home.state.HomeUiState
import com.simobr.spotthechameleon.feature.home.state.HomeViewModel
import java.time.LocalDate

/** Frame 05's state, built through [HomeViewModel.stateOf] from saved progress. */
object HomeSamples {
    val today: LocalDate = LocalDate.of(2026, 12, 11)

    /** Found in this order (newest last): the card shows Parson's, Flap-necked, Brookesia micra, Carpet. */
    val found = linkedSetOf("veiled", "panther", "jacksons", "carpet", "brookesia_micra", "flap_necked", "parsons")

    val progress = Progress(bestLevel = 19, bestEye = 2.8f, foundSpecies = found, equipped = "panther", onboarded = true)

    /** Day 41: the first hide was 40 days ago; none today. */
    val hide = HideSnapshot(today, record = null, stats = DailyStats(firstDate = today.minusDays(40)), equipped = "panther")

    val frame05: HomeUiState = HomeViewModel.stateOf(progress, balance = 14, modes = setOf(Mode.HUNT), hide = hide, selected = Mode.HUNT, entries = TestContent.species.species)
}
