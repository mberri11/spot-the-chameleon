package com.simobr.spotthechameleon.navigation

import androidx.activity.compose.BackHandler
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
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
import com.simobr.spotthechameleon.core.designsystem.component.NavItem

/**
 * The app's one NavHost. Every design route is a placeholder for now (P05 shell). Back follows
 * the "Back:" line under each artboard and L8 (back on a board pauses: Leave dialog).
 * [onAmbience] gets the ambience level of every new screen (sheets keep the one below them).
 */
@Composable
fun ChameleonNavHost(
    navController: NavHostController,
    startDestination: Any,
    onOnboardingDone: () -> Unit,
    onAmbience: (AmbienceLevel) -> Unit,
    modifier: Modifier = Modifier,
    extraDestinations: NavGraphBuilder.() -> Unit = {},
) {
    LaunchedEffect(navController) {
        navController.currentBackStackEntryFlow.collect { entry ->
            ambienceFor(entry.destination)?.let(onAmbience)
        }
    }
    NavHost(navController = navController, startDestination = startDestination, modifier = modifier) {
        extraDestinations()
        shellGraph(navController, onOnboardingDone)
    }
}

/** Home full, play screens ducked, other screens off; null for a sheet (keeps the screen below). */
fun ambienceFor(destination: NavDestination): AmbienceLevel? = when {
    destination.navigatorName == DIALOG_NAVIGATOR -> null
    destination.hasRoute<Route.Home>() -> AmbienceLevel.FULL
    destination.hasRoute<Route.Play>() || destination.hasRoute<Route.HidePlay>() -> AmbienceLevel.DUCKED
    else -> AmbienceLevel.OFF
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

private fun NavGraphBuilder.shellGraph(nav: NavHostController, onOnboardingDone: () -> Unit) {
    // 01 · Back: system default (leaves app).
    composable<Route.Onboarding> {
        PlaceholderScreen(
            Route.Onboarding.title(),
            listOf(
                link(Route.Tutorial) { nav.navigate(Route.Tutorial) },
                link(Route.AdsExplainer) { nav.navigate(Route.AdsExplainer) },
            ),
        )
    }
    // 02 · Back: → 01.
    composable<Route.Tutorial> {
        PlaceholderScreen(Route.Tutorial.title(), listOf(link(Route.AdsExplainer) { nav.navigate(Route.AdsExplainer) }))
    }
    // 03 · Back: → 02 (also when 01's Skip came straight here). Continue: 04 (UMP, P12) → 05.
    composable<Route.AdsExplainer> {
        BackHandler {
            if (!nav.popBackStack<Route.Tutorial>(inclusive = false)) {
                nav.navigate(Route.Tutorial) { popUpTo<Route.AdsExplainer> { inclusive = true } }
            }
        }
        PlaceholderScreen(
            Route.AdsExplainer.title(),
            listOf(
                link(Route.Home) {
                    onOnboardingDone()
                    nav.navigate(Route.Home) { popUpTo<Route.Onboarding> { inclusive = true } }
                },
            ),
        )
    }
    // 05 · start destination. Back: system default (leaves app).
    composable<Route.Home> {
        PlaceholderScreen(
            Route.Home.title(),
            listOf(
                link(Route.Play(PlayMode.HUNT)) { nav.navigate(Route.Play(PlayMode.HUNT)) },
                link(Route.Crickets(noVideo = false)) { nav.navigate(Route.Crickets(noVideo = false)) },
                link(Route.LockedMode(PlayMode.SPEED)) { nav.navigate(Route.LockedMode(PlayMode.SPEED)) },
                link(Route.LockedMode(PlayMode.WALLPAPER)) { nav.navigate(Route.LockedMode(PlayMode.WALLPAPER)) },
                link(Route.HideIntro) { nav.navigate(Route.HideIntro) },
                link(Route.FieldGuide) { nav.navigateToTab(Route.FieldGuide) },
            ),
            bottomBar = { TabBar(nav, Route.Home) },
        )
    }
    // 06–12 · Back / ✕: L8 Playing → Paused: Leave run? (Keep → Playing, Leave → 13).
    composable<Route.Play> { entry ->
        val play = entry.toRoute<Route.Play>()
        var paused by rememberSaveable { mutableStateOf(false) }
        val toRunOver = { newBest: Boolean ->
            nav.navigate(Route.RunOver(newBest)) { popUpTo<Route.Play> { inclusive = true } }
        }
        BackHandler(enabled = !paused) { paused = true }
        PlaceholderScreen(
            play.title(),
            listOf(
                link(Route.RunOver(newBest = false)) { toRunOver(false) },
                link(Route.RunOver(newBest = true)) { toRunOver(true) },
                link(Route.Crickets(noVideo = false)) { nav.navigate(Route.Crickets(noVideo = false)) },
            ),
        )
        if (paused) {
            LeaveDialog(
                title = stringResource(R.string.leave_run_title),
                body = stringResource(R.string.leave_run_body),
                onKeep = { paused = false },
                onLeave = {
                    paused = false
                    toRunOver(false)
                },
            )
        }
    }
    // 13 / 14 · Back: → 05 Home (the interstitial rule arrives in P12).
    composable<Route.RunOver> { entry ->
        val over = entry.toRoute<Route.RunOver>()
        BackHandler { nav.backToHome() }
        val again = { nav.navigate(Route.Play(PlayMode.HUNT)) { popUpTo<Route.RunOver> { inclusive = true } } }
        PlaceholderScreen(
            over.title(),
            listOf(
                link(Route.Play(PlayMode.HUNT), again),
                Link(stringResource(R.string.shell_second_chance), again),
                link(Route.Home) { nav.backToHome() },
                link(Route.NewSpecies) { nav.navigate(Route.NewSpecies) },
            ),
        )
    }
    // 15 · sheet. Back / scrim: same as Later (dismiss).
    dialog<Route.NewSpecies> {
        PlaceholderSheet(Route.NewSpecies.title(), emptyList())
    }
    // 16 · Back: → 05.
    composable<Route.HideIntro> {
        PlaceholderScreen(
            Route.HideIntro.title(),
            listOf(
                link(Route.HidePlay) { nav.navigate(Route.HidePlay) { popUpTo<Route.HideIntro> { inclusive = true } } },
                link(Route.HideResult) { nav.navigate(Route.HideResult) { popUpTo<Route.HideIntro> { inclusive = true } } },
            ),
        )
    }
    // 17 · Back / ✕: pause → Leave Today's Hide? (Keep → board, Leave → 18).
    composable<Route.HidePlay> {
        var paused by rememberSaveable { mutableStateOf(false) }
        val toResult = { nav.navigate(Route.HideResult) { popUpTo<Route.HidePlay> { inclusive = true } } }
        BackHandler(enabled = !paused) { paused = true }
        PlaceholderScreen(
            Route.HidePlay.title(),
            listOf(
                link(Route.HideResult) { toResult() },
                link(Route.Crickets(noVideo = false)) { nav.navigate(Route.Crickets(noVideo = false)) },
            ),
        )
        if (paused) {
            LeaveDialog(
                title = stringResource(R.string.leave_hide_title),
                body = stringResource(R.string.leave_hide_body),
                onKeep = { paused = false },
                onLeave = {
                    paused = false
                    toResult()
                },
            )
        }
    }
    // 18 · Back / ✕ / Done: → 05 (no interstitial after Today's Hide).
    composable<Route.HideResult> {
        BackHandler { nav.backToHome() }
        PlaceholderScreen(
            Route.HideResult.title(),
            listOf(
                link(Route.Home) { nav.backToHome() },
                link(Route.NewSpecies) { nav.navigate(Route.NewSpecies) },
            ),
        )
    }
    // 19 · tab. Back: → 05 Hunt tab (Home is under every tab: navigateToTab).
    composable<Route.FieldGuide> {
        PlaceholderScreen(
            Route.FieldGuide.title(),
            listOf(
                link(Route.SpeciesDetail(Route.SAMPLE_SPECIES)) { nav.navigate(Route.SpeciesDetail(Route.SAMPLE_SPECIES)) },
            ),
            bottomBar = { TabBar(nav, Route.FieldGuide) },
        )
    }
    // 20 · Back: → 19.
    composable<Route.SpeciesDetail> { entry ->
        PlaceholderScreen(entry.toRoute<Route.SpeciesDetail>().title(), emptyList())
    }
    // 21 / 25 · sheet. Back / scrim / drag: dismiss.
    dialog<Route.Crickets> { entry ->
        val sheet = entry.toRoute<Route.Crickets>()
        PlaceholderSheet(
            sheet.title(),
            if (sheet.noVideo) {
                emptyList()
            } else {
                listOf(
                    link(Route.Crickets(noVideo = true)) {
                        nav.navigate(Route.Crickets(noVideo = true)) { popUpTo<Route.Crickets> { inclusive = true } }
                    },
                )
            },
        )
    }
    // 22 · sheet. Back / scrim / drag: dismiss. Unlock → back to 05 with the chip selected.
    dialog<Route.LockedMode> { entry ->
        val sheet = entry.toRoute<Route.LockedMode>()
        PlaceholderSheet(
            sheet.title(),
            listOf(
                link(Route.Home) { nav.popBackStack() },
                link(Route.Crickets(noVideo = true)) {
                    nav.navigate(Route.Crickets(noVideo = true)) { popUpTo<Route.LockedMode> { inclusive = true } }
                },
            ),
        )
    }
    // 23 · tab. Back: → 05 (Home is under every tab: navigateToTab).
    composable<Route.Settings> {
        PlaceholderScreen(Route.Settings.title(), emptyList(), bottomBar = { TabBar(nav, Route.Settings) })
    }
}
