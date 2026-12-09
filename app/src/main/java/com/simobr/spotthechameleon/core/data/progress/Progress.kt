package com.simobr.spotthechameleon.core.data.progress

import com.simobr.spotthechameleon.core.data.store.LocalDateIsoSerializer
import kotlinx.serialization.Serializable
import java.time.LocalDate

/**
 * LOGIC L10 Progress without the crickets balance and the owned modes (both derived from the
 * Room ledger, kit decision). Dates are ISO strings on disk.
 */
@Serializable
data class Progress(
    val bestLevel: Int = 0,
    /** Smallest blend found in Hunt. */
    val bestEye: Float? = null,
    val foundSpecies: Set<String> = emptySet(),
    val equipped: String = DEFAULT_EQUIPPED,
    @Serializable(with = LocalDateIsoSerializer::class) val dailyLastDate: LocalDate? = null,
    val dailyLastScore: Int? = null,
    val dailyStreak: Int = 0,
    val dailyTotal: Int = 0,
    val rewardedToday: Int = 0,
    @Serializable(with = LocalDateIsoSerializer::class) val rewardedDate: LocalDate? = null,
    val sessions: Int = 0,
    val runsSinceInterstitial: Int = 0,
    val lastFullScreenAdAt: Long = 0,
    val onboarded: Boolean = false,
) {
    companion object {
        const val DEFAULT_EQUIPPED = "veiled"
        const val FILE = "progress.json"
    }
}
