package com.simobr.spotthechameleon.navigation

import android.app.Application
import androidx.activity.compose.BackHandler
import androidx.activity.ComponentActivity
import androidx.compose.ui.test.junit4.v2.createAndroidComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.navigation.NavDestination.Companion.hasRoute
import androidx.navigation.NavHostController
import androidx.navigation.compose.rememberNavController
import androidx.test.espresso.Espresso
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.simobr.spotthechameleon.core.audio.AmbienceLevel
import com.simobr.spotthechameleon.core.designsystem.theme.ChameleonTheme
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.annotation.Config
import kotlin.reflect.KClass

/** The Back line under each artboard + L8 (back on a board pauses), route by route. */
@RunWith(AndroidJUnit4::class)
@Config(sdk = [36], application = Application::class)
class BackTableTest {

    @get:Rule
    val compose = createAndroidComposeRule<ComponentActivity>()

    private lateinit var nav: NavHostController
    private val ambience = mutableListOf<AmbienceLevel>()
    private var playBacks = 0
    private var endRun: () -> Unit = {}

    /** Stands in for 06–12 (the real screen needs Hilt; PlaySessionTest covers its rules). */
    private val playStub = PlayScreenSlot { _, onRunOver, _ ->
        BackHandler { playBacks += 1 }
        endRun = onRunOver
    }

    private fun host(start: Route = Route.Home) {
        compose.setContent {
            ChameleonTheme {
                nav = rememberNavController()
                ChameleonNavHost(nav, start, onOnboardingDone = {}, onAmbience = { ambience += it }, playScreen = playStub)
            }
        }
        compose.waitForIdle()
    }

    private fun go(action: NavHostController.() -> Unit) {
        compose.runOnUiThread { nav.action() }
        compose.waitForIdle()
    }

    private fun open(route: Route) = go { navigate(route) }

    private fun back() {
        compose.runOnUiThread { compose.activity.onBackPressedDispatcher.onBackPressed() }
        compose.waitForIdle()
    }

    private fun assertAt(route: KClass<out Route>) {
        val here = nav.currentDestination!!
        assertTrue("at ${here.route}, expected ${route.simpleName}", here.hasRoute(route))
    }

    private fun text(id: Int) = compose.activity.getString(id)

    @Test
    fun homeIsTheStartAndBackLeavesTheApp() {
        host()
        assertAt(Route.Home::class)
        back()
        assertTrue(compose.activity.isFinishing)
    }

    @Test
    fun onboardingBackLeavesTheApp() {
        host(Route.Onboarding)
        back()
        assertTrue(compose.activity.isFinishing)
    }

    @Test
    fun tutorialBackGoesTo01() {
        host(Route.Onboarding)
        open(Route.Tutorial)
        back()
        assertAt(Route.Onboarding::class)
    }

    @Test
    fun adsExplainerBackGoesTo02EvenAfterSkip() {
        host(Route.Onboarding)
        open(Route.AdsExplainer) // 01 Skip
        back()
        assertAt(Route.Tutorial::class)
        back()
        assertAt(Route.Onboarding::class)
    }

    @Test
    fun adsExplainerContinueMakesHomeTheRoot() {
        host(Route.Onboarding)
        open(Route.Tutorial)
        open(Route.AdsExplainer)
        compose.onNodeWithText(text(com.simobr.spotthechameleon.R.string.shell_go).format(text(com.simobr.spotthechameleon.R.string.shell_05))).performClick()
        compose.waitForIdle()
        assertAt(Route.Home::class)
        back()
        assertTrue(compose.activity.isFinishing)
    }

    @Test
    fun backOnABoardStaysOnTheBoardAndRunOverReplacesIt() {
        host()
        open(Route.Play(PlayMode.HUNT))
        back()
        assertAt(Route.Play::class)
        assertEquals(1, playBacks) // the screen got it (→ pause, L8)
        compose.runOnUiThread { endRun() }
        compose.waitForIdle()
        assertAt(Route.RunOver::class)
        back()
        assertAt(Route.Home::class) // Play was popped: 13 → 05
    }

    @Test
    fun runOverBackGoesHome() {
        host()
        open(Route.Play(PlayMode.HUNT))
        go { navigate(Route.RunOver(newBest = true)) { popUpTo<Route.Play> { inclusive = true } } }
        back()
        assertAt(Route.Home::class)
    }

    @Test
    fun hideBoardBackPausesLeaveGoesToResultThenHome() {
        host()
        open(Route.HideIntro)
        go { navigate(Route.HidePlay) { popUpTo<Route.HideIntro> { inclusive = true } } }
        back()
        compose.onNodeWithText(text(com.simobr.spotthechameleon.R.string.leave_hide_title)).assertExists()
        compose.onNodeWithText(text(com.simobr.spotthechameleon.R.string.leave_leave)).performClick()
        compose.waitForIdle()
        assertAt(Route.HideResult::class)
        back()
        assertAt(Route.Home::class)
    }

    @Test
    fun hideIntroBackGoesHome() {
        host()
        open(Route.HideIntro)
        back()
        assertAt(Route.Home::class)
    }

    @Test
    fun tabsBackGoHomeAndDetailBackGoesToTheGuide() {
        host()
        go { navigateToTab(Route.FieldGuide) }
        open(Route.SpeciesDetail(Route.SAMPLE_SPECIES))
        back()
        assertAt(Route.FieldGuide::class)
        go { navigateToTab(Route.Settings) }
        assertAt(Route.Settings::class)
        back()
        assertAt(Route.Home::class)
        assertFalse(compose.activity.isFinishing)
    }

    @Test
    fun sheetsDismissOnBack() {
        host()
        for (sheet in listOf(Route.Crickets(noVideo = false), Route.Crickets(noVideo = true), Route.LockedMode(PlayMode.SPEED), Route.NewSpecies)) {
            open(sheet)
            assertAt(sheet::class)
            // A sheet is its own window: the system back key goes to it, not to the activity.
            Espresso.pressBack()
            compose.waitForIdle()
            assertAt(Route.Home::class)
        }
    }

    @Test
    fun ambienceFullEverywhereDuckedOnBoardsSheetsKeepTheirScreen() {
        host()
        assertEquals(AmbienceLevel.FULL, ambience.last())
        open(Route.Play(PlayMode.HUNT))
        assertEquals(AmbienceLevel.DUCKED, ambience.last())
        open(Route.Crickets(noVideo = false)) // Squint with too few crickets: the board's level stays
        assertEquals(AmbienceLevel.DUCKED, ambience.last())
        open(Route.HidePlay)
        assertEquals(AmbienceLevel.DUCKED, ambience.last())
        go { navigateToTab(Route.FieldGuide) }
        assertEquals(AmbienceLevel.FULL, ambience.last())
        go { navigateToTab(Route.Home) }
        assertEquals(AmbienceLevel.FULL, ambience.last())
        open(Route.HideResult)
        assertEquals(AmbienceLevel.FULL, ambience.last())
    }

    @Test
    fun onboardingPlaysTheAmbienceToo() {
        host(Route.Onboarding)
        assertEquals(AmbienceLevel.FULL, ambience.last())
        open(Route.AdsExplainer)
        assertEquals(AmbienceLevel.FULL, ambience.last())
    }
}
