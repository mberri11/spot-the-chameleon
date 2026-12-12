package com.simobr.spotthechameleon.debug

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.lifecycle.lifecycleScope
import androidx.navigation.compose.composable
import androidx.navigation.compose.rememberNavController
import com.simobr.spotthechameleon.AppPlayScreen
import com.simobr.spotthechameleon.AppRunOverScreen
import com.simobr.spotthechameleon.AppHideScreens
import com.simobr.spotthechameleon.AppGuideScreens
import com.simobr.spotthechameleon.AppSheets
import com.simobr.spotthechameleon.AppHomeScreen
import com.simobr.spotthechameleon.AppSettingsScreen
import com.simobr.spotthechameleon.navigation.AppBoardBrightness
import com.simobr.spotthechameleon.R
import com.simobr.spotthechameleon.core.audio.AudioController
import com.simobr.spotthechameleon.core.designsystem.theme.ChameleonColors
import com.simobr.spotthechameleon.core.designsystem.theme.ChameleonTheme
import com.simobr.spotthechameleon.navigation.ChameleonNavHost
import com.simobr.spotthechameleon.navigation.Link
import com.simobr.spotthechameleon.navigation.PlaceholderScreen
import com.simobr.spotthechameleon.navigation.Route
import com.simobr.spotthechameleon.navigation.label
import dagger.hilt.android.AndroidEntryPoint
import kotlinx.serialization.Serializable
import kotlinx.coroutines.launch
import javax.inject.Inject

/** The debug start destination: a list of every route. */
@Serializable
data object RouteListRoute

/**
 * Debug only: the real NavHost with a route list on top, so each route can be opened and Back
 * tried. Back from a route follows its own rule; when that would leave the app (01, 05) it comes
 * back here instead.
 * The first entry adds 10 crickets (a "debug" ledger row, [DebugCrickets]).
 * adb shell am start -n com.simobr.spotthechameleon/.debug.RouteListActivity
 */
@AndroidEntryPoint
class RouteListActivity : ComponentActivity() {

    @Inject lateinit var audio: AudioController

    @Inject lateinit var debugCrickets: DebugCrickets

    override fun onCreate(savedInstanceState: Bundle?) {
        val clear = SystemBarStyle.light(android.graphics.Color.TRANSPARENT, android.graphics.Color.TRANSPARENT)
        enableEdgeToEdge(statusBarStyle = clear, navigationBarStyle = clear)
        super.onCreate(savedInstanceState)
        if (android.os.Build.VERSION.SDK_INT >= android.os.Build.VERSION_CODES.Q) {
            window.setNavigationBarContrastEnforced(false)
        }
        setContent {
            ChameleonTheme {
                val nav = rememberNavController()
                ChameleonNavHost(
                    navController = nav,
                    startDestination = RouteListRoute,
                    onOnboardingDone = {},
                    onAmbience = audio::setAmbience,
                    playScreen = AppPlayScreen,
                    runOverScreen = AppRunOverScreen,
                    hideScreens = AppHideScreens,
                    guideScreens = AppGuideScreens,
                    sheets = AppSheets,
                    modifier = Modifier.fillMaxSize().background(ChameleonColors.Surface),
                    homeScreen = AppHomeScreen,
                    settingsScreen = AppSettingsScreen,
                    boardBrightness = AppBoardBrightness,
                ) {
                    composable<RouteListRoute> {
                        PlaceholderScreen(
                            title = stringResource(R.string.routes_title),
                            links = listOf(
                                Link(pluralStringResource(R.plurals.routes_debug_crickets, DebugCrickets.AMOUNT, DebugCrickets.AMOUNT)) {
                                    lifecycleScope.launch { debugCrickets.addTen() }
                                },
                            ) + Route.all.map { route -> Link(stringResource(route.label())) { nav.navigate(route) } },
                        )
                    }
                }
            }
        }
    }
}
