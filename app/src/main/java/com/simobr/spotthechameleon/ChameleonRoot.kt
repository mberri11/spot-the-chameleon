package com.simobr.spotthechameleon

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.navigation.compose.rememberNavController
import com.simobr.spotthechameleon.core.audio.AmbienceLevel
import com.simobr.spotthechameleon.core.designsystem.theme.ChameleonColors
import com.simobr.spotthechameleon.core.designsystem.theme.ChameleonTheme
import com.simobr.spotthechameleon.navigation.ChameleonNavHost
import com.simobr.spotthechameleon.navigation.PlayScreenSlot
import com.simobr.spotthechameleon.navigation.RunOverScreenSlot
import com.simobr.spotthechameleon.navigation.Route
import com.simobr.spotthechameleon.navigation.nameRes
import com.simobr.spotthechameleon.feature.play.ui.PlayRoute
import com.simobr.spotthechameleon.feature.runover.ui.RunOverRoute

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
            modifier = modifier.fillMaxSize().background(ChameleonColors.Surface),
        )
    }
}

/** The real 06–12. */
val AppPlayScreen = PlayScreenSlot { mode, onRunOver, onOpenCrickets ->
    PlayRoute(modeName = mode.nameRes(), onRunOver = onRunOver, onOpenCrickets = onOpenCrickets)
}

/** The real 13/14 (sheet 15 inside). */
val AppRunOverScreen = RunOverScreenSlot { onHuntAgain, onHome, onSecondChance ->
    RunOverRoute(onHuntAgain = onHuntAgain, onHome = onHome, onSecondChance = onSecondChance)
}
