package com.simobr.spotthechameleon.navigation

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.size
import androidx.compose.ui.Modifier
import android.app.Application
import androidx.activity.compose.BackHandler
import androidx.activity.ComponentActivity
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.res.stringResource
import com.simobr.spotthechameleon.core.designsystem.component.LeaveDialog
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
    private var onboardingDone = 0
    private var playBacks = 0
    private var endRun: () -> Unit = {}
    private var huntAgain: () -> Unit = {}
    private var home: () -> Unit = {}
    private var secondChance: () -> Unit = {}

    /** Stands in for 06–12 (the real screen needs Hilt; PlaySessionTest covers its rules). */
    private val playStub = PlayScreenSlot { _, onRunOver, _ ->
        BackHandler { playBacks += 1 }
        endRun = { onRunOver(false) }
    }

    /** Stands in for 13/14 (RunOverScreenTest and RunEndTest cover it). */
    private val runOverStub = RunOverScreenSlot { onHuntAgain, onHome, onSecondChance ->
        huntAgain = onHuntAgain
        home = onHome
        secondChance = onSecondChance
    }

    /** Stands in for 16–18 (the real screens need Hilt; HideBookTest / HideSessionTest cover the rules). */
    private val hideStub = object : HideScreensSlot {
        @Composable
        override fun Intro(onBack: () -> Unit, onPlay: () -> Unit, onResult: () -> Unit) = Unit

        @Composable
        override fun Board(onResult: () -> Unit, onOpenCrickets: () -> Unit) {
            // As the real 17: Back pauses (Leave dialog); Leave → 18.
            var paused by remember { mutableStateOf(false) }
            BackHandler(enabled = !paused) { paused = true }
            if (paused) {
                LeaveDialog(
                    title = stringResource(com.simobr.spotthechameleon.R.string.leave_hide_title),
                    body = stringResource(com.simobr.spotthechameleon.R.string.leave_hide_body),
                    keep = stringResource(com.simobr.spotthechameleon.R.string.leave_keep),
                    leave = stringResource(com.simobr.spotthechameleon.R.string.leave_leave),
                    onKeep = { paused = false },
                    onLeave = onResult,
                )
            }
        }

        @Composable
        override fun Result(onHome: () -> Unit) = Unit
    }

    /** Stands in for 19/20 (FieldGuideTest, FieldGuideFramesTest cover them). 20's ← is the system Back here. */
    private val guideStub = object : GuideScreensSlot {
        @Composable
        override fun Guide(onOpen: (speciesId: String) -> Unit, bottomBar: @Composable () -> Unit) = bottomBar()

        @Composable
        override fun Detail(onBack: () -> Unit) = Unit
    }

    /** Stands in for 21/22: something in the sheet's window; Back dismisses it as the real one does. */
    private val sheetsStub = object : SheetsSlot {
        @Composable
        override fun Crickets(noVideo: Boolean, onDismiss: () -> Unit) = Box(Modifier.size(ChameleonTheme.spacing.touchMin))

        @Composable
        override fun LockedMode(onUnlocked: () -> Unit, onDismiss: () -> Unit) = Box(Modifier.size(ChameleonTheme.spacing.touchMin))
    }

    private fun host(start: Route = Route.Home) {
        compose.setContent {
            ChameleonTheme {
                nav = rememberNavController()
                ChameleonNavHost(nav, start, onOnboardingDone = { onboardingDone++ }, onAmbience = { ambience += it }, playScreen = playStub, runOverScreen = runOverStub, hideScreens = hideStub, guideScreens = guideStub, sheets = sheetsStub)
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
        open(Route.Tutorial())
        back()
        assertAt(Route.Onboarding::class)
    }

    @Test
    fun tutorialDoneMarksOnboardedOnceAndMakesHomeTheRoot() {
        host(Route.Onboarding)
        compose.onNodeWithText(text(com.simobr.spotthechameleon.R.string.shell_go).format(text(com.simobr.spotthechameleon.R.string.shell_02))).performClick()
        compose.waitForIdle()
        assertAt(Route.Tutorial::class)
        compose.onNodeWithText(text(com.simobr.spotthechameleon.R.string.shell_go).format(text(com.simobr.spotthechameleon.R.string.shell_05))).performClick()
        compose.waitForIdle()
        assertAt(Route.Home::class)
        assertEquals(1, onboardingDone)
        back()
        assertTrue(compose.activity.isFinishing)
    }

    @Test
    fun skipOn01MarksOnboardedAndGoesHome() {
        host(Route.Onboarding)
        compose.onNodeWithText(text(com.simobr.spotthechameleon.R.string.shell_go).format(text(com.simobr.spotthechameleon.R.string.shell_05))).performClick()
        compose.waitForIdle()
        assertAt(Route.Home::class)
        assertEquals(1, onboardingDone)
        back()
        assertTrue(compose.activity.isFinishing)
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
        open(Route.Tutorial())
        open(Route.AdsExplainer)
        compose.onNodeWithText(text(com.simobr.spotthechameleon.R.string.shell_go).format(text(com.simobr.spotthechameleon.R.string.shell_05))).performClick()
        compose.waitForIdle()
        assertAt(Route.Home::class)
        back()
        assertTrue(compose.activity.isFinishing)
    }

    private fun ui(action: () -> Unit) {
        compose.runOnUiThread(action)
        compose.waitForIdle()
    }

    private fun stack(): List<String> =
        nav.currentBackStack.value.mapNotNull { it.destination.route?.substringAfterLast('.')?.substringBefore('/')?.substringBefore('?') }

    @Test
    fun backOnABoardStaysOnTheBoardAndRunOverSitsOverIt() {
        host()
        open(Route.Play(PlayMode.HUNT))
        back()
        assertAt(Route.Play::class)
        assertEquals(1, playBacks) // the screen got it (→ pause, L8)
        ui { endRun() }
        assertAt(Route.RunOver::class)
        assertTrue(nav.previousBackStackEntry!!.destination.hasRoute(Route.Play::class)) // kept for Second chance
        back()
        assertAt(Route.Home::class) // 13 → 05, the board goes with it
        assertEquals(listOf("Home"), stack())
    }

    @Test
    fun runOverBackAndHomeGoHome() {
        host()
        open(Route.Play(PlayMode.HUNT))
        ui { endRun() }
        back()
        assertAt(Route.Home::class)
        open(Route.Play(PlayMode.HUNT))
        ui { endRun() }
        ui { home() }
        assertAt(Route.Home::class)
        assertEquals(listOf("Home"), stack())
    }

    @Test
    fun secondChanceReturnsToTheSameBoard() {
        host()
        open(Route.Play(PlayMode.HUNT))
        val board = nav.currentBackStackEntry!!.id
        ui { endRun() }
        ui { secondChance() }
        assertAt(Route.Play::class)
        assertEquals(board, nav.currentBackStackEntry!!.id) // the same run, not a new one
    }

    @Test
    fun huntAgainReplacesTheRunAndItsBoard() {
        host()
        open(Route.Play(PlayMode.HUNT))
        val board = nav.currentBackStackEntry!!.id
        ui { endRun() }
        ui { huntAgain() }
        assertAt(Route.Play::class)
        assertTrue(board != nav.currentBackStackEntry!!.id)
        assertEquals(listOf("Home", "Play"), stack())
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
        for (sheet in listOf(Route.Crickets(noVideo = false), Route.Crickets(noVideo = true), Route.LockedMode(PlayMode.SPEED))) {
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
