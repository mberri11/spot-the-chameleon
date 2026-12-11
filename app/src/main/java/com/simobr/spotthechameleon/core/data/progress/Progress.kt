package com.simobr.spotthechameleon.core.data.progress

import com.simobr.spotthechameleon.core.domain.ads.AdState
import com.simobr.spotthechameleon.core.data.store.LocalDateIsoSerializer
import kotlinx.serialization.Serializable
import java.time.LocalDate

/** [com.simobr.spotthechameleon.core.domain.hide.HideRecord] on disk. */
@Serializable
data class StoredHide(
    @Serializable(with = LocalDateIsoSerializer::class) val date: LocalDate,
    val results: List<Boolean> = emptyList(),
    val startedAtMs: Long = 0,
    val finished: Boolean = false,
)

/**
 * LOGIC L10 Progress without the crickets balance and the owned modes (both derived from the
 * Room ledger, kit decision). Dates are ISO strings on disk.
 */
@Serializable
data class Progress(
    val bestLevel: Int = 0,
    /** Smallest blend found in Hunt. */
    val bestEye: Float? = null,
    /** L11: the most boards found in one Speed run (0 = none yet). */
    val speedBest: Int = 0,
    /** Veiled is the starter: found from install (and after reset), so sheet 15 never shows for it. */
    val foundSpecies: Set<String> = setOf(STARTER_SPECIES),
    val equipped: String = DEFAULT_EQUIPPED,
    @Serializable(with = LocalDateIsoSerializer::class) val dailyLastDate: LocalDate? = null,
    val dailyLastScore: Int? = null,
    val dailyStreak: Int = 0,
    val dailyTotal: Int = 0,
    /** Day 1 of "Day 41" (16, 18): the date of the player's first hide (Simo, P08). */
    @Serializable(with = LocalDateIsoSerializer::class) val dailyFirstDate: LocalDate? = null,
    /** The hide of the last date started, saved at its start and after every board (P08). */
    val hide: StoredHide? = null,
    val rewardedToday: Int = 0,
    @Serializable(with = LocalDateIsoSerializer::class) val rewardedDate: LocalDate? = null,
    val sessions: Int = 0,
    val runsSinceInterstitial: Int = 0,
    val lastFullScreenAdAt: Long = 0,
    val onboarded: Boolean = false,
) {
    companion object {
        const val DEFAULT_EQUIPPED = "veiled"

        /** The species a new player starts with, equipped and found (P07 review). */
        const val STARTER_SPECIES = DEFAULT_EQUIPPED
        const val FILE = "progress.json"
    }
}

/** What the ad rules need from saved progress (L10 fields). */
fun Progress.adState(): AdState = AdState(
    sessions = sessions,
    runsSinceInterstitial = runsSinceInterstitial,
    lastFullScreenAdAtMs = lastFullScreenAdAt,
    rewardedToday = rewardedToday,
    rewardedDate = rewardedDate,
)
