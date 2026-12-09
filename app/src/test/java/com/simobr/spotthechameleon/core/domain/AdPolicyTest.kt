package com.simobr.spotthechameleon.core.domain

import com.simobr.spotthechameleon.core.domain.ads.AdPolicy
import com.simobr.spotthechameleon.core.domain.ads.AdState
import com.simobr.spotthechameleon.core.domain.run.ExitTarget
import com.simobr.spotthechameleon.core.domain.run.OverCause
import com.simobr.spotthechameleon.core.domain.run.RunState
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.LocalDate

/** LOGIC L6, one test per rule, both sides of every boundary. */
class AdPolicyTest {

    private val today = LocalDate.of(2026, 12, 9)
    private val now = 10_000_000_000L
    private val clock = FakeClock(now, today)
    private val policy = AdPolicy(clock)

    private val sec = 1_000L
    private val min = 60 * sec
    private val hour = 60 * min

    /** A state that passes every rule; each test moves one field across its edge. */
    private val ok = AdState(
        sessions = 3,
        runsSinceInterstitial = 3,
        lastFullScreenAdAtMs = now - 90 * sec,
        lastInterstitialAtMs = now - 90 * sec,
        rewardedToday = 4,
        rewardedDate = today,
    )
    private val exited = RunState.Exited(level = 10, lives = 0, secondChanceUsed = false, target = ExitTarget.HUNT_AGAIN)

    private fun interstitial(state: AdState = ok, run: RunState = exited, consent: Boolean = true, loaded: Boolean = true) =
        policy.canShowInterstitial(consent, loaded, run, state)

    private fun appOpen(
        state: AdState = ok,
        consent: Boolean = true,
        coldStart: Boolean = true,
        splash: Boolean = true,
        onboarded: Boolean = true,
        loadedAt: Long? = now - (4 * hour - 1),
    ) = policy.canShowAppOpen(consent, coldStart, splash, onboarded, loadedAt, state)

    // ---- consent first --------------------------------------------------------------------

    @Test
    fun noAdOfAnyKindWithoutConsent() {
        assertTrue(policy.canShowRewarded(true, true, ok))
        assertFalse(policy.canShowRewarded(false, true, ok))
        assertTrue(policy.canOfferSecondChance(true, true, ok, secondChanceUsed = false))
        assertFalse(policy.canOfferSecondChance(false, true, ok, secondChanceUsed = false))
        assertTrue(interstitial())
        assertFalse(interstitial(consent = false))
        assertTrue(appOpen())
        assertFalse(appOpen(consent = false))
    }

    // ---- rewarded ---------------------------------------------------------------------------

    @Test
    fun rewardedSharedCapIsFivePerLocalDay() {
        assertTrue(policy.canShowRewarded(true, true, ok.copy(rewardedToday = 4)))
        assertFalse(policy.canShowRewarded(true, true, ok.copy(rewardedToday = 5)))
        assertEquals(1, policy.rewardedLeftToday(ok.copy(rewardedToday = 4)))
        assertEquals(0, policy.rewardedLeftToday(ok.copy(rewardedToday = 5)))
    }

    @Test
    fun rewardedCapResetsOnANewLocalDate() {
        val yesterday = ok.copy(rewardedToday = 5, rewardedDate = today.minusDays(1))
        assertTrue(policy.canShowRewarded(true, true, yesterday))
        assertEquals(5, policy.rewardedLeftToday(yesterday))
        assertEquals(5, policy.rewardedLeftToday(ok.copy(rewardedToday = 0, rewardedDate = null)))
    }

    @Test
    fun rewardedNeedsALoadedAd() {
        assertFalse(policy.canShowRewarded(true, false, ok))
    }

    @Test
    fun secondChanceOncePerRunAndUnderTheSharedCap() {
        assertTrue(policy.canOfferSecondChance(true, true, ok, secondChanceUsed = false))
        assertFalse(policy.canOfferSecondChance(true, true, ok, secondChanceUsed = true))
        assertFalse(policy.canOfferSecondChance(true, true, ok.copy(rewardedToday = 5), secondChanceUsed = false))
        assertFalse(policy.canOfferSecondChance(true, false, ok, secondChanceUsed = false))
    }

    // ---- interstitial ----------------------------------------------------------------------

    @Test
    fun interstitialOnlyAfterHuntAgainOrHomeOnRunOver() {
        assertTrue(interstitial(run = exited))
        assertTrue(interstitial(run = exited.copy(target = ExitTarget.HOME)))
        assertFalse(interstitial(run = RunState.Over(10, 0, false, OverCause.NO_LIVES)))
        assertFalse(interstitial(run = RunState.Playing(10, 2, false, 5_000)))
        assertFalse(interstitial(run = RunState.Paused(10, 2, false, 5_000)))
    }

    @Test
    fun interstitialNeedsSessionTwo() {
        assertFalse(interstitial(ok.copy(sessions = 1)))
        assertTrue(interstitial(ok.copy(sessions = 2)))
    }

    @Test
    fun interstitialNeedsThreeRunsSinceTheLast() {
        assertFalse(interstitial(ok.copy(runsSinceInterstitial = 2)))
        assertTrue(interstitial(ok.copy(runsSinceInterstitial = 3)))
    }

    @Test
    fun interstitialNeeds90sSinceAnyFullScreenAd() {
        assertFalse(interstitial(ok.copy(lastFullScreenAdAtMs = now - (90 * sec - 1))))
        assertTrue(interstitial(ok.copy(lastFullScreenAdAtMs = now - 90 * sec)))
        assertTrue(interstitial(ok.copy(lastFullScreenAdAtMs = 0)))
    }

    @Test
    fun interstitialNeverAfterASecondChanceThisRun() {
        assertFalse(interstitial(run = exited.copy(secondChanceUsed = true)))
        assertTrue(interstitial(run = exited.copy(secondChanceUsed = false)))
    }

    @Test
    fun interstitialNeedsALoadedAd() {
        assertFalse(interstitial(loaded = false))
    }

    // ---- app open ----------------------------------------------------------------------------

    @Test
    fun appOpenFromSessionThree() {
        assertFalse(appOpen(ok.copy(sessions = 2)))
        assertTrue(appOpen(ok.copy(sessions = 3)))
    }

    @Test
    fun appOpenOnlyOnColdStartWhileTheSplashShows() {
        assertFalse(appOpen(coldStart = false))
        assertFalse(appOpen(splash = false))
        assertTrue(appOpen(coldStart = true, splash = true))
    }

    @Test
    fun appOpenOnlyIfLoadedWithinFourHours() {
        assertTrue(appOpen(loadedAt = now - (4 * hour - 1)))
        assertFalse(appOpen(loadedAt = now - 4 * hour))
        assertFalse(appOpen(loadedAt = null))
    }

    @Test
    fun appOpenNeverWithin90sOfAnInterstitial() {
        assertFalse(appOpen(ok.copy(lastInterstitialAtMs = now - (90 * sec - 1))))
        assertTrue(appOpen(ok.copy(lastInterstitialAtMs = now - 90 * sec)))
        assertTrue(appOpen(ok.copy(lastInterstitialAtMs = 0)))
    }

    @Test
    fun appOpenNeverOverOnboarding() {
        assertFalse(appOpen(onboarded = false))
        assertTrue(appOpen(onboarded = true))
    }

    // ---- session -----------------------------------------------------------------------------

    @Test
    fun aSessionIsAColdStartOrAReturnAfter30Min() {
        assertTrue(policy.isNewSession(backgroundedAtMs = null))
        assertFalse(policy.isNewSession(now - (30 * min - 1)))
        assertTrue(policy.isNewSession(now - 30 * min))
    }

    @Test
    fun timeComesFromTheInjectedClock() {
        val state = ok.copy(lastFullScreenAdAtMs = now)
        assertFalse(interstitial(state))
        clock.nowMs = now + 90 * sec
        assertTrue(interstitial(state))
    }
}
