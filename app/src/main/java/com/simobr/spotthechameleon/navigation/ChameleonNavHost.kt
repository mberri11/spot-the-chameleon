package com.simobr.spotthechameleon.navigation

import androidx.activity.compose.BackHandler
import androidx.compose.animation.EnterTransition
import androidx.compose.animation.ExitTransition
import androidx.compose.animation.SharedTransitionLayout
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.SideEffect
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.window.DialogWindowProvider
import androidx.navigation.NavController
import androidx.navigation.NavDestination
import androidx.navigation.NavDestination.Companion.hasRoute
import androidx.navigation.NavGraphBuilder
import androidx.navigation.NavHostController
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.dialog
import androidx.navigation.toRoute
import com.simobr.spotthechameleon.R
import com.simobr.spotthechameleon.core.audio.AmbienceLevel
import com.simobr.spotthechameleon.core.designsystem.component.ChameleonNavigationBar
import com.simobr.spotthechameleon.core.designsystem.component.LeaveDialog
import com.simobr.spotthechameleon.core.designsystem.component.NavItem
import com.simobr.spotthechameleon.core.designsystem.theme.ChameleonMotion
import com.simobr.spotthechameleon.core.designsystem.theme.ChameleonTheme
import com.simobr.spotthechameleon.core.designsystem.theme.LocalSharedTransitionScope
import com.simobr.spotthechameleon.core.designsystem.theme.ProvideNavAnimatedScope
import com.simobr.spotthechameleon.core.designsystem.theme.SharedAxisZ

/**
 * The app's one NavHost. Screens not built yet are placeholders (P05 shell). Back follows the
 * "Back:" line under each artboard and L8 (back on a board pauses: Leave dialog).
 * [onAmbience] gets the ambience level of every new screen (sheets keep the one below them).
 * [playScreen] draws 06–12, [runOverScreen] 13/14, [hideScreens] 16–18, [guideScreens] 19/20 and
 * [sheets] 21/22/25 (the app passes the real ones; tests pass stand-ins).
 */
@Composable
fun ChameleonNavHost(
    navController: NavHostController,
    startDestination: Any,
    onOnboardingDone: () -> Unit,
    onAmbience: (AmbienceLevel) -> Unit,
    playScreen: PlayScreenSlot,
    runOverScreen: RunOverScreenSlot,
    hideScreens: HideScreensSlot,
    guideScreens: GuideScreensSlot,
    sheets: SheetsSlot,
    modifier: Modifier = Modifier,
    homeScreen: HomeScreenSlot = PlaceholderHome,
    onboardingScreens: OnboardingScreensSlot = PlaceholderOnboarding,
    settingsScreen: SettingsScreenSlot = PlaceholderSettings,
    boardBrightness: BoardBrightness = BoardBrightness {},
    extraDestinations: NavGraphBuilder.() -> Unit = {},
) {
    LaunchedEffect(navController) {
        navController.currentBackStackEntryFlow.collect { entry ->
            ambienceFor(entry.destination)?.let(onAmbience)
        }
    }
    val axis = SharedAxisZ(ChameleonTheme.motion)
    val motion = ChameleonTheme.motion
    // 19 → 20 container transform (caption 20) needs one SharedTransitionLayout around the NavHost.
    SharedTransitionLayout(modifier) {
        CompositionLocalProvider(LocalSharedTransitionScope provides this) {
            NavHost(navController = navController, startDestination = startDestination, modifier = Modifier.fillMaxSize()) {
                extraDestinations()
                shellGraph(
                    navController, axis, motion, onOnboardingDone,
                    Screens(homeScreen, playScreen, runOverScreen, hideScreens, guideScreens, sheets, settingsScreen, onboardingScreens),
                    boardBrightness,
                )
            }
        }
    }
}

/** Every screen plays the ambience, play screens ducked; null for a sheet (keeps the screen below). */
fun ambienceFor(destination: NavDestination): AmbienceLevel? = when {
    destination.navigatorName == DIALOG_NAVIGATOR -> null
    destination.hasRoute<Route.Play>() || destination.hasRoute<Route.HidePlay>() -> AmbienceLevel.DUCKED
    else -> AmbienceLevel.FULL
}

private const val DIALOG_NAVIGATOR = "dialog"

/** 13, 18 and the tabs go "→ 05": pop to Home if it is on the stack, else replace this screen with it. */
fun NavController.backToHome() {
    if (popBackStack<Route.Home>(inclusive = false)) return
    val here = currentDestination?.id
    navigate(Route.Home) { if (here != null) popUpTo(here) { inclusive = true } }
}

/** Top-level tabs: one copy of each, back from a tab returns to Home (05 / 19 captions). */
fun NavController.navigateToTab(tab: Route) {
    if (tab == Route.Home) {
        backToHome()
        return
    }
    navigate(tab) {
        popUpTo<Route.Home> { saveState = true }
        launchSingleTop = true
        restoreState = true
    }
}

@Composable
private fun TabBar(nav: NavController, selected: Route) {
    val tabs = listOf(Route.Home, Route.FieldGuide, Route.Settings)
    ChameleonNavigationBar(
        items = listOf(
            NavItem(R.drawable.ic_leaf, stringResource(R.string.nav_hunt)),
            NavItem(R.drawable.ic_book, stringResource(R.string.nav_field_guide), stringResource(R.string.nav_field_guide_short)),
            NavItem(R.drawable.ic_settings, stringResource(R.string.nav_settings)),
        ),
        selectedIndex = tabs.indexOf(selected),
        onSelect = { nav.navigateToTab(tabs[it]) },
    )
}

@Composable
private fun Route.title(): String = stringResource(label())

@Composable
private fun link(route: Route, onClick: () -> Unit): Link = Link(route.title(), onClick)

private fun NavGraphBuilder.shellGraph(
    nav: NavHostController,
    axis: SharedAxisZ,
    motion: ChameleonMotion,
    onOnboardingDone: () -> Unit,
    screens: Screens,
    boardBrightness: BoardBrightness,
) {
    val (homeScreen, playScreen, runOverScreen, hideScreens, guideScreens, sheets, settingsScreen, onboardingScreens) = screens
    // Onboarding done (02 Next, Skip on 01 / 02): onboarded = true, then 05 as the only screen.
    // 03 (ads explainer, P12) will sit between them.
    val finishOnboarding = {
        onOnboardingDone()
        nav.navigate(Route.Home) { popUpTo<Route.Onboarding> { inclusive = true } }
    }
    // 01 · Back: system default (leaves app).
    composable<Route.Onboarding> {
        onboardingScreens.Onboarding(
            onTutorial = { layout, hidMs -> nav.navigate(Route.Tutorial(layout, hidMs)) },
            onDone = finishOnboarding,
        )
    }
    // 02 · Back: → 01 (same board, new layout); predictive back previews 01.
    composable<Route.Tutorial> {
        onboardingScreens.Tutorial(onDone = finishOnboarding)
    }
    // 03 · Back: → 02 (also when 01's Skip came straight here). Continue: 04 (UMP, P12) → 05.
    composable<Route.AdsExplainer> {
        BackHandler {
            if (!nav.popBackStack<Route.Tutorial>(inclusive = false)) {
                nav.navigate(Route.Tutorial()) { popUpTo<Route.AdsExplainer> { inclusive = true } }
            }
        }
        PlaceholderScreen(
            Route.AdsExplainer.title(),
            listOf(
                link(Route.Home) { finishOnboarding() },
            ),
        )
    }
    // 05 · start destination. Back: system default (leaves app). 05 ↔ 16: shared-axis Z (16 caption).
    composable<Route.Home>(
        exitTransition = { if (targetState.destination.hasRoute<Route.HideIntro>()) axis.exit(forward = true) else null },
        popEnterTransition = { if (initialState.destination.hasRoute<Route.HideIntro>()) axis.enter(forward = false) else null },
    ) {
        homeScreen.Content(
            HomeNav(
                onPlay = { mode -> nav.navigate(Route.Play(mode)) },
                onCrickets = { nav.navigate(Route.Crickets(noVideo = false)) },
                onLocked = { mode -> nav.navigate(Route.LockedMode(mode)) },
                onHide = { nav.navigate(Route.HideIntro) },
                onGuide = { nav.navigateToTab(Route.FieldGuide) },
            ),
            bottomBar = { TabBar(nav, Route.Home) },
        )
    }
    // 06–12 · Back / ✕: L8 Playing → Paused: Leave run? (Keep → Playing, Leave → 13). The screen owns Back.
    composable<Route.Play> { entry ->
        val play = entry.toRoute<Route.Play>()
        boardBrightness.Apply()
        playScreen.Content(
            mode = play.mode,
            // 13/14 over the board: the board stays below for Second chance.
            onRunOver = { newBest -> nav.navigate(Route.RunOver(newBest, speed = play.mode == PlayMode.SPEED)) },
            onOpenCrickets = { nav.navigate(Route.Crickets(noVideo = false)) },
        )
    }
    // 13 / 14 · Back: → 05 Home (the interstitial rule arrives in P12). Hunt again: a new run of the
    // same mode in place of this one and its board. Second chance (Hunt only): back to the board below.
    composable<Route.RunOver> { entry ->
        val mode = if (entry.toRoute<Route.RunOver>().speed) PlayMode.SPEED else PlayMode.HUNT
        BackHandler { nav.backToHome() }
        runOverScreen.Content(
            onHuntAgain = { nav.navigate(Route.Play(mode)) { popUpTo<Route.Play> { inclusive = true } } },
            onHome = { nav.backToHome() },
            onSecondChance = { nav.popBackStack<Route.Play>(inclusive = false) },
        )
    }
    // 16 · Back: → 05. Start → 17 in place of 16. Played today (or a hide still open) → 18 in place of 16.
    composable<Route.HideIntro>(
        enterTransition = { if (initialState.destination.hasRoute<Route.Home>()) axis.enter(forward = true) else null },
        popExitTransition = { if (targetState.destination.hasRoute<Route.Home>()) axis.exit(forward = false) else null },
    ) {
        BackHandler { nav.backToHome() }
        hideScreens.Intro(
            onBack = { nav.backToHome() },
            onPlay = { nav.navigate(Route.HidePlay) { popUpTo<Route.HideIntro> { inclusive = true } } },
            onResult = { nav.navigate(Route.HideResult) { popUpTo<Route.HideIntro> { inclusive = true } } },
        )
    }
    // 17 · Back / ✕: pause → Leave Today's Hide? (Keep → board, Leave → 18). The screen owns Back.
    composable<Route.HidePlay> {
        boardBrightness.Apply()
        hideScreens.Board(
            onResult = { nav.navigate(Route.HideResult) { popUpTo<Route.HidePlay> { inclusive = true } } },
            onOpenCrickets = { nav.navigate(Route.Crickets(noVideo = false)) },
        )
    }
    // 18 · Back / ✕ / Done: → 05 (no interstitial after Today's Hide).
    composable<Route.HideResult> {
        BackHandler { nav.backToHome() }
        hideScreens.Result(onHome = { nav.backToHome() })
    }
    // 19 · tab. Back: → 05 Hunt tab (Home is under every tab: navigateToTab). A found cell → 20.
    // 19 ↔ 20: container transform from the cell (caption 20); the rest of 19 fades with it.
    composable<Route.FieldGuide>(
        exitTransition = { if (targetState.destination.hasRoute<Route.SpeciesDetail>()) containerFadeOut(motion) else null },
        popEnterTransition = { if (initialState.destination.hasRoute<Route.SpeciesDetail>()) containerFadeIn(motion) else null },
    ) {
        ProvideNavAnimatedScope(this) {
            guideScreens.Guide(
                onOpen = { id -> nav.navigate(Route.SpeciesDetail(id)) },
                bottomBar = { TabBar(nav, Route.FieldGuide) },
            )
        }
    }
    // 20 · Back / ←: → 19. Predictive back seeks the container transform: the page shrinks toward its cell.
    composable<Route.SpeciesDetail>(
        enterTransition = { if (initialState.destination.hasRoute<Route.FieldGuide>()) containerFadeIn(motion) else null },
        popExitTransition = { if (targetState.destination.hasRoute<Route.FieldGuide>()) containerFadeOut(motion) else null },
    ) {
        ProvideNavAnimatedScope(this) {
            guideScreens.Detail(onBack = { nav.popBackStack<Route.SpeciesDetail>(inclusive = true) })
        }
    }
    // 21 / 25 · sheet. Back / scrim / drag: dismiss. The sheet is the kit's own window above this
    // dialog destination, which stays undimmed (one scrim).
    dialog<Route.Crickets> { entry ->
        val sheet = entry.toRoute<Route.Crickets>()
        UndimmedDialog()
        sheets.Crickets(noVideo = sheet.noVideo, onDismiss = { nav.popBackStack<Route.Crickets>(inclusive = true) })
    }
    // 22 · sheet. Back / scrim / drag: dismiss. Unlock → back to 05 with the chip selected.
    dialog<Route.LockedMode> {
        UndimmedDialog()
        sheets.LockedMode(
            onUnlocked = { nav.backToHome() },
            onDismiss = { nav.popBackStack<Route.LockedMode>(inclusive = true) },
        )
    }
    // 23 · tab. Back: → 05 (Home is under every tab: navigateToTab).
    composable<Route.Settings> {
        settingsScreen.Content(bottomBar = { TabBar(nav, Route.Settings) })
    }
}

/** The screen around a container transform fades over the same 350 ms; reduced motion: instant. */
private fun containerFadeIn(motion: ChameleonMotion): EnterTransition =
    if (motion.reduced) EnterTransition.None else fadeIn(tween(motion.containerTransform, easing = ChameleonMotion.emphasizedDecelerate))

private fun containerFadeOut(motion: ChameleonMotion): ExitTransition =
    if (motion.reduced) ExitTransition.None else fadeOut(tween(motion.containerTransform, easing = ChameleonMotion.emphasizedDecelerate))

/** Every screen slot of the graph. */
data class Screens(
    val home: HomeScreenSlot,
    val play: PlayScreenSlot,
    val runOver: RunOverScreenSlot,
    val hide: HideScreensSlot,
    val guide: GuideScreensSlot,
    val sheets: SheetsSlot,
    val settings: SettingsScreenSlot,
    val onboarding: OnboardingScreensSlot,
)

/** Draws 01 and 02. 01's Back is the system default; 02's is the NavHost's (→ 01). */
interface OnboardingScreensSlot {
    /** 01: a found tile or "Show me" → [onTutorial]; Skip → [onDone]. */
    @Composable
    fun Onboarding(onTutorial: (layout: Int, hidMs: Long) -> Unit, onDone: () -> Unit)

    /** 02: Next or Skip → [onDone]. */
    @Composable
    fun Tutorial(onDone: () -> Unit)
}

/** Shell stand-in for 01 / 02 (tests): one button per place the design leads to. */
val PlaceholderOnboarding = object : OnboardingScreensSlot {
    @Composable
    override fun Onboarding(onTutorial: (layout: Int, hidMs: Long) -> Unit, onDone: () -> Unit) = PlaceholderScreen(
        stringResource(Route.Onboarding.label()),
        listOf(
            Link(stringResource(Route.Tutorial().label())) { onTutorial(0, 0) },
            Link(stringResource(Route.Home.label())) { onDone() },
        ),
    )

    @Composable
    override fun Tutorial(onDone: () -> Unit) =
        PlaceholderScreen(stringResource(Route.Tutorial().label()), listOf(Link(stringResource(Route.Home.label())) { onDone() }))
}

/** Where 05 leads (05 caption "Taps"): START HUNTING, the crickets chip, a locked chip, Today's Hide, the Field Guide card. */
class HomeNav(
    val onPlay: (PlayMode) -> Unit,
    val onCrickets: () -> Unit,
    val onLocked: (PlayMode) -> Unit,
    val onHide: () -> Unit,
    val onGuide: () -> Unit,
)

/** Draws 05. Back is the system default (start destination). */
fun interface HomeScreenSlot {
    @Composable
    fun Content(nav: HomeNav, bottomBar: @Composable () -> Unit)
}

/** Draws 23. Back is the NavHost's (→ 05). */
fun interface SettingsScreenSlot {
    @Composable
    fun Content(bottomBar: @Composable () -> Unit)
}

/** Shell stand-in for 05 (tests, debug): one button per place the design leads to. */
val PlaceholderHome = HomeScreenSlot { nav, bottomBar ->
    PlaceholderScreen(
        stringResource(Route.Home.label()),
        listOf(
            Link(stringResource(Route.Play(PlayMode.HUNT).label())) { nav.onPlay(PlayMode.HUNT) },
            Link(stringResource(Route.Crickets(noVideo = false).label())) { nav.onCrickets() },
            Link(stringResource(Route.LockedMode(PlayMode.SPEED).label())) { nav.onLocked(PlayMode.SPEED) },
            Link(stringResource(Route.HideIntro.label())) { nav.onHide() },
            Link(stringResource(Route.FieldGuide.label())) { nav.onGuide() },
        ),
        bottomBar = bottomBar,
    )
}

/** Shell stand-in for 23 (tests). */
val PlaceholderSettings = SettingsScreenSlot { bottomBar ->
    PlaceholderScreen(stringResource(Route.Settings.label()), emptyList(), bottomBar = bottomBar)
}

/** Draws 06–12 for a [PlayMode]; Over → [onRunOver] (14 when newBest), too few crickets for Squint → [onOpenCrickets]. */
fun interface PlayScreenSlot {
    @Composable
    fun Content(mode: PlayMode, onRunOver: (newBest: Boolean) -> Unit, onOpenCrickets: () -> Unit)
}

/** Draws 16, 17 and 18 (sheet 15 over 18). Back on 16 and 18 is the NavHost's; 17 owns Back (pause). */
interface HideScreensSlot {
    @Composable
    fun Intro(onBack: () -> Unit, onPlay: () -> Unit, onResult: () -> Unit)

    @Composable
    fun Board(onResult: () -> Unit, onOpenCrickets: () -> Unit)

    @Composable
    fun Result(onHome: () -> Unit)
}

/** Draws 13/14 (and sheet 15 over it). Back is the NavHost's. */
fun interface RunOverScreenSlot {
    @Composable
    fun Content(onHuntAgain: () -> Unit, onHome: () -> Unit, onSecondChance: () -> Unit)
}

/** Draws 19 and 20. Back on 19 is the NavHost's (→ 05); 20 owns its ← (Back → 19). */
interface GuideScreensSlot {
    @Composable
    fun Guide(onOpen: (speciesId: String) -> Unit, bottomBar: @Composable () -> Unit)

    @Composable
    fun Detail(onBack: () -> Unit)
}

/** Draws the sheets 21 / 25 and 22 (Speed). Each owns its window: Back, scrim and drag → onDismiss. */
interface SheetsSlot {
    @Composable
    fun Crickets(noVideo: Boolean, onDismiss: () -> Unit)

    @Composable
    fun LockedMode(onUnlocked: () -> Unit, onDismiss: () -> Unit)
}

/** The dialog destination's own window draws nothing and dims nothing: the sheet brings the scrim. */
@Composable
private fun UndimmedDialog() {
    val window = (LocalView.current.parent as? DialogWindowProvider)?.window
    SideEffect { window?.setDimAmount(0f) }
}
