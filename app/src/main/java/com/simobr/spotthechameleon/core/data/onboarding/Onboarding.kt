package com.simobr.spotthechameleon.core.data.onboarding

import com.simobr.spotthechameleon.core.data.progress.ProgressRepository
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.map
import javax.inject.Inject
import javax.inject.Singleton

/**
 * First launch (LOGIC L10 Progress.onboarded): 01 → 02 → 05 until the tutorial is finished or
 * skipped. Reset progress keeps onboarded = true (P04).
 */
@Singleton
class Onboarding @Inject constructor(private val progress: ProgressRepository) {

    /**
     * True while the player has not finished onboarding (01 / 02 are what they can be on). The
     * P12 ad gate reads it: no app open or interstitial during onboarding (LOGIC L6).
     */
    val active: Flow<Boolean> = progress.progress.map { !it.onboarded }.distinctUntilChanged()

    /** Next on 02 or Skip on 01 / 02. */
    suspend fun finish() {
        progress.markOnboarded()
    }
}
