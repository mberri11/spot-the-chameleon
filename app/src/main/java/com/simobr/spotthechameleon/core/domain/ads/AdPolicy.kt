package com.simobr.spotthechameleon.core.domain.ads

import com.simobr.spotthechameleon.core.domain.run.RunState
import com.simobr.spotthechameleon.core.domain.time.Clock
import java.time.LocalDate

/** What the ad rules need from saved state (L10 fields + the app-open load time). */
data class AdState(
    val sessions: Int,
    val runsSinceInterstitial: Int,
    /** Epoch ms of the last interstitial, rewarded or app-open ad shown; 0 = never. */
    val lastFullScreenAdAtMs: Long,
    /** Epoch ms of the last interstitial shown; 0 = never. */
    val lastInterstitialAtMs: Long,
    val rewardedToday: Int,
    val rewardedDate: LocalDate?,
)

/**
 * Ad pacing predicates, exactly LOGIC L6 (with the 13b and 25 captions). Every predicate first
 * needs UMP consent (canRequestAds()). Time comes only from the injected [clock].
 */
class AdPolicy(private val clock: Clock) {

    /** Rewarded videos watched today (crickets + second chance share the cap). */
    fun rewardedWatchedToday(state: AdState): Int =
        if (state.rewardedDate == clock.today()) state.rewardedToday else 0

    fun rewardedLeftToday(state: AdState): Int = (REWARDED_DAILY_CAP - rewardedWatchedToday(state)).coerceAtLeast(0)

    /** Rewarded (crickets sheet): only after a tap, consent given, ad loaded, under the daily cap. */
    fun canShowRewarded(canRequestAds: Boolean, loaded: Boolean, state: AdState): Boolean =
        canRequestAds && loaded && rewardedLeftToday(state) > 0

    /** Second chance on 13/14: once per run, rewarded loaded and daily cap not reached; else hidden. */
    fun canOfferSecondChance(canRequestAds: Boolean, loaded: Boolean, state: AdState, secondChanceUsed: Boolean): Boolean =
        !secondChanceUsed && canShowRewarded(canRequestAds, loaded, state)

    /**
     * Interstitial: only once a run has exited from 13/14 with Hunt again or Home ([run] is
     * [RunState.Exited]; a board, Today's Hide, onboarding or a sheet never get here). Needs
     * session ≥ 2, ≥ 3 runs since the last one, ≥ 90 s since any full-screen ad, no second chance
     * this run, and an ad already loaded.
     */
    fun canShowInterstitial(canRequestAds: Boolean, loaded: Boolean, run: RunState, state: AdState): Boolean =
        canRequestAds &&
            loaded &&
            run is RunState.Exited &&
            !run.secondChanceUsed &&
            state.sessions >= INTERSTITIAL_MIN_SESSION &&
            state.runsSinceInterstitial >= INTERSTITIAL_MIN_RUNS &&
            sinceMs(state.lastFullScreenAdAtMs) >= FULL_SCREEN_GAP_MS

    /**
     * App open: cold start only, from session 3, while the splash is still showing, the ad loaded
     * within 4 h, and no interstitial in the last 90 s. Never over onboarding.
     */
    fun canShowAppOpen(
        canRequestAds: Boolean,
        coldStart: Boolean,
        splashShowing: Boolean,
        onboarded: Boolean,
        loadedAtMs: Long?,
        state: AdState,
    ): Boolean = canRequestAds &&
        coldStart &&
        splashShowing &&
        onboarded &&
        state.sessions >= APP_OPEN_MIN_SESSION &&
        loadedAtMs != null &&
        sinceMs(loadedAtMs) < APP_OPEN_MAX_AGE_MS &&
        sinceMs(state.lastInterstitialAtMs) >= FULL_SCREEN_GAP_MS

    /** A new session: cold start, or back after ≥ 30 min in the background (CLAUDE.md · Ads). */
    fun isNewSession(backgroundedAtMs: Long?): Boolean =
        backgroundedAtMs == null || sinceMs(backgroundedAtMs) >= SESSION_GAP_MS

    private fun sinceMs(epochMs: Long): Long = clock.nowMs() - epochMs

    companion object {
        const val REWARDED_DAILY_CAP = 5
        const val INTERSTITIAL_MIN_SESSION = 2
        const val INTERSTITIAL_MIN_RUNS = 3
        const val FULL_SCREEN_GAP_MS = 90_000L
        const val APP_OPEN_MIN_SESSION = 3
        const val APP_OPEN_MAX_AGE_MS = 4 * 60 * 60 * 1000L
        const val SESSION_GAP_MS = 30 * 60 * 1000L
    }
}
