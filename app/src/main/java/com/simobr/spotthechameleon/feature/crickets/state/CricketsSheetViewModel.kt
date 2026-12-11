package com.simobr.spotthechameleon.feature.crickets.state

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.simobr.spotthechameleon.core.ads.RewardedAds
import com.simobr.spotthechameleon.core.data.crickets.CricketsRepository
import com.simobr.spotthechameleon.core.data.progress.ProgressRepository
import com.simobr.spotthechameleon.core.data.progress.adState
import com.simobr.spotthechameleon.core.domain.ads.AdPolicy
import com.simobr.spotthechameleon.core.domain.crickets.Crickets
import com.simobr.spotthechameleon.core.domain.crickets.Purchase
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import javax.inject.Inject

/** What the 21 video card shows. */
enum class VideoState {
    /** 21: "Watch · 3 of 5 left today". */
    AVAILABLE,

    /** 25: "No videos right now" (no consent, nothing loaded). */
    NONE,

    /** 25 cap variant: "You’ve watched 5 today. More tomorrow." */
    CAP,
}

/** 21 / 25. The numbers come from the rules (L5, L6), never from the screen. */
data class CricketsSheetUiState(
    val balance: Int,
    val video: VideoState,
    val videosLeft: Int,
    val squintCost: Int = Purchase.SQUINT.cost,
    val videoReward: Int = Crickets.REWARDED_REWARD,
    val dailyCap: Int = AdPolicy.REWARDED_DAILY_CAP,
    val levelsPerCricket: Int = Crickets.LEVELS_PER_CRICKET,
    val levelsReward: Int = 1,
    val hideReward: Int = Crickets.HIDE_REWARD,
)

/**
 * 21 Crickets sheet. The video card follows L6: rewarded only with consent, a loaded ad and under
 * the daily cap. Until P12 [RewardedAds] never loads, so the app shows the 25 state.
 */
@HiltViewModel
class CricketsSheetViewModel @Inject constructor(
    crickets: CricketsRepository,
    progress: ProgressRepository,
    private val rewarded: RewardedAds,
    private val policy: AdPolicy,
) : ViewModel() {

    val uiState: StateFlow<CricketsSheetUiState?> = combine(crickets.balance, progress.progress) { balance, p ->
        val ads = p.adState()
        val left = policy.rewardedLeftToday(ads)
        CricketsSheetUiState(
            balance = balance,
            video = when {
                left == 0 -> VideoState.CAP
                policy.canShowRewarded(rewarded.canRequestAds(), rewarded.isLoaded(), ads) -> VideoState.AVAILABLE
                else -> VideoState.NONE
            },
            videosLeft = left,
        )
    }.stateIn(viewModelScope, SharingStarted.Eagerly, null)

    /** P12 shows the rewarded ad here (after this tap only). */
    fun onWatch() = Unit
}
