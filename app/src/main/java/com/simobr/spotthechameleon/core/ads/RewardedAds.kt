package com.simobr.spotthechameleon.core.ads

import javax.inject.Inject
import javax.inject.Singleton

/** What 13/14 need from the ad layer for Second chance. The AdMob + UMP version arrives in P12. */
interface RewardedAds {
    /** UMP canRequestAds(). */
    fun canRequestAds(): Boolean

    /** A rewarded ad is loaded and ready to show. */
    fun isLoaded(): Boolean

    /** Shows the loaded ad after a tap; true only from onUserEarnedReward. */
    suspend fun show(): Boolean
}

/** Until P12: never loaded, so Second chance stays hidden (13 caption). */
@Singleton
class NoRewardedAds @Inject constructor() : RewardedAds {
    override fun canRequestAds(): Boolean = false

    override fun isLoaded(): Boolean = false

    override suspend fun show(): Boolean = false
}
