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
import com.simobr.spotthechameleon.navigation.Route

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
            modifier = modifier.fillMaxSize().background(ChameleonColors.Surface),
        )
    }
}
