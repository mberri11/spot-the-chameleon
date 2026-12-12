package com.simobr.spotthechameleon

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.navigation.compose.rememberNavController
import com.simobr.spotthechameleon.core.audio.AmbienceLevel
import com.simobr.spotthechameleon.core.designsystem.theme.ChameleonColors
import com.simobr.spotthechameleon.core.designsystem.theme.ChameleonTheme
import com.simobr.spotthechameleon.core.domain.crickets.Mode
import com.simobr.spotthechameleon.feature.home.ui.HomeActions
import com.simobr.spotthechameleon.feature.home.ui.HomeRoute
import com.simobr.spotthechameleon.feature.settings.ui.SettingsRoute
import com.simobr.spotthechameleon.navigation.AppBoardBrightness
import com.simobr.spotthechameleon.navigation.ChameleonNavHost
import com.simobr.spotthechameleon.feature.onboarding.ui.OnboardingRoute
import com.simobr.spotthechameleon.feature.onboarding.ui.TutorialRoute
import com.simobr.spotthechameleon.navigation.HomeScreenSlot
import com.simobr.spotthechameleon.navigation.OnboardingScreensSlot
import com.simobr.spotthechameleon.navigation.SettingsScreenSlot
import com.simobr.spotthechameleon.navigation.GuideScreensSlot
import com.simobr.spotthechameleon.navigation.HideScreensSlot
import com.simobr.spotthechameleon.navigation.SheetsSlot
import com.simobr.spotthechameleon.feature.crickets.ui.CricketsSheetRoute
import com.simobr.spotthechameleon.feature.crickets.ui.LockedModeSheetRoute
import com.simobr.spotthechameleon.feature.fieldguide.ui.FieldGuideRoute
import com.simobr.spotthechameleon.feature.fieldguide.ui.SpeciesDetailRoute
import com.simobr.spotthechameleon.navigation.PlayMode
import com.simobr.spotthechameleon.navigation.PlayScreenSlot
import com.simobr.spotthechameleon.navigation.RunOverScreenSlot
import com.simobr.spotthechameleon.navigation.Route
import com.simobr.spotthechameleon.navigation.nameRes
import com.simobr.spotthechameleon.feature.play.ui.PlayRoute
import com.simobr.spotthechameleon.feature.play.ui.SpeedPlayRoute
import com.simobr.spotthechameleon.feature.runover.ui.RunOverRoute
import com.simobr.spotthechameleon.feature.hide.ui.HideIntroRoute
import com.simobr.spotthechameleon.feature.hide.ui.HideResultRoute
import com.simobr.spotthechameleon.feature.play.ui.HidePlayRoute

/** App root: the theme, the app background edge to edge, the NavHost. */
@Composable
fun ChameleonRoot(
    startRoute: Route,
    onOnboardingDone: () -> Unit,
    onAmbience: (AmbienceLevel) -> Unit,
    modifier: Modifier = Modifier,
) {
    ChameleonTheme {
        ChameleonNavHost(
            navController = rememberNavController(),
            startDestination = startRoute,
            onOnboardingDone = onOnboardingDone,
            onAmbience = onAmbience,
            playScreen = AppPlayScreen,
            runOverScreen = AppRunOverScreen,
            hideScreens = AppHideScreens,
            guideScreens = AppGuideScreens,
            sheets = AppSheets,
            modifier = modifier.fillMaxSize().background(ChameleonColors.Surface),
            homeScreen = AppHomeScreen,
            settingsScreen = AppSettingsScreen,
            onboardingScreens = AppOnboardingScreens,
            boardBrightness = AppBoardBrightness,
        )
    }
}

/** The real 05. */
val AppHomeScreen = HomeScreenSlot { nav, bottomBar ->
    HomeRoute(
        actions = HomeActions(
            onPlay = { mode -> nav.onPlay(mode.toPlayMode()) },
            onCrickets = nav.onCrickets,
            onLocked = { mode -> nav.onLocked(mode.toPlayMode()) },
            onHide = nav.onHide,
            onGuide = nav.onGuide,
        ),
        bottomBar = bottomBar,
    )
}

private fun Mode.toPlayMode(): PlayMode = PlayMode.entries.first { it.mode == this }

/** The real 01 and 02. */
val AppOnboardingScreens = object : OnboardingScreensSlot {
    @Composable
    override fun Onboarding(onTutorial: (layout: Int, hidMs: Long) -> Unit, onDone: () -> Unit) =
        OnboardingRoute(onTutorial = onTutorial, onDone = onDone)

    @Composable
    override fun Tutorial(onDone: () -> Unit) = TutorialRoute(onDone = onDone)
}

/** The real 23. */
val AppSettingsScreen = SettingsScreenSlot { bottomBar -> SettingsRoute(bottomBar = bottomBar) }

/** The real 06–12. */
val AppPlayScreen = PlayScreenSlot { mode, onRunOver, onOpenCrickets ->
    when (mode) {
        PlayMode.HUNT -> PlayRoute(modeName = mode.nameRes(), onRunOver = onRunOver, onOpenCrickets = onOpenCrickets)
        PlayMode.SPEED -> SpeedPlayRoute(onRunOver = onRunOver)
    }
}

/** The real 13/14 (sheet 15 inside). */
val AppRunOverScreen = RunOverScreenSlot { onHuntAgain, onHome, onSecondChance ->
    RunOverRoute(onHuntAgain = onHuntAgain, onHome = onHome, onSecondChance = onSecondChance)
}

/** The real 16, 17 and 18 (sheet 15 inside 18). */
val AppHideScreens = object : HideScreensSlot {
    @Composable
    override fun Intro(onBack: () -> Unit, onPlay: () -> Unit, onResult: () -> Unit) =
        HideIntroRoute(onBack = onBack, onPlay = onPlay, onResult = onResult)

    @Composable
    override fun Board(onResult: () -> Unit, onOpenCrickets: () -> Unit) =
        HidePlayRoute(onResult = onResult, onOpenCrickets = onOpenCrickets)

    @Composable
    override fun Result(onHome: () -> Unit) = HideResultRoute(onHome = onHome)
}

/** The real 19 and 20. */
val AppGuideScreens = object : GuideScreensSlot {
    @Composable
    override fun Guide(onOpen: (speciesId: String) -> Unit, bottomBar: @Composable () -> Unit) =
        FieldGuideRoute(onOpen = onOpen, bottomBar = bottomBar)

    @Composable
    override fun Detail(onBack: () -> Unit) = SpeciesDetailRoute(onBack = onBack)
}

/** The real 21 / 25 and 22. */
val AppSheets = object : SheetsSlot {
    @Composable
    override fun Crickets(noVideo: Boolean, onDismiss: () -> Unit) = CricketsSheetRoute(noVideo = noVideo, onDismiss = onDismiss)

    @Composable
    override fun LockedMode(onUnlocked: () -> Unit, onDismiss: () -> Unit) =
        LockedModeSheetRoute(onUnlocked = onUnlocked, onDismiss = onDismiss)
}
