package com.simobr.spotthechameleon.core.data.reset

import com.simobr.spotthechameleon.core.data.crickets.CricketsRepository
import com.simobr.spotthechameleon.core.data.db.ChameleonDatabase
import com.simobr.spotthechameleon.core.data.di.IoDispatcher
import com.simobr.spotthechameleon.core.data.progress.Progress
import com.simobr.spotthechameleon.core.data.progress.ProgressRepository
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.withContext
import javax.inject.Inject

/**
 * 23 Settings · Reset progress: wipes the ledger (clearAllTables) and the game progress in
 * Progress, then re-inserts the install +6. Keeps onboarded = true, Settings, UMP consent (stored
 * by the UMP SDK, not by us) and the ad pacing fields (sessions, runsSinceInterstitial,
 * rewardedToday, rewardedDate, lastFullScreenAdAt): reset is about game progress, not ad pacing,
 * so it never unlocks more rewarded videos the same day. Afterwards the app is a fresh install
 * that skips onboarding.
 */
class ResetProgress @Inject constructor(
    private val db: ChameleonDatabase,
    private val progress: ProgressRepository,
    private val ledger: CricketsRepository,
    @IoDispatcher private val io: CoroutineDispatcher,
) {
    suspend operator fun invoke() {
        withContext(io) { db.clearAllTables() }
        progress.update { kept ->
            Progress(
                onboarded = true,
                sessions = kept.sessions,
                runsSinceInterstitial = kept.runsSinceInterstitial,
                rewardedToday = kept.rewardedToday,
                rewardedDate = kept.rewardedDate,
                lastFullScreenAdAt = kept.lastFullScreenAdAt,
            )
        }
        ledger.ensureInstallGrant()
    }
}
