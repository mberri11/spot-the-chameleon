package com.simobr.spotthechameleon

import android.graphics.Color
import android.os.Build
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.viewModels
import androidx.compose.runtime.getValue
import androidx.core.splashscreen.SplashScreen.Companion.installSplashScreen
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.simobr.spotthechameleon.core.audio.AudioController
import com.simobr.spotthechameleon.core.haptics.Haptics
import dagger.hilt.android.AndroidEntryPoint
import javax.inject.Inject

@AndroidEntryPoint
class MainActivity : ComponentActivity() {

    @Inject lateinit var audio: AudioController

    @Inject lateinit var haptics: Haptics

    private val viewModel: MainViewModel by viewModels()

    override fun onCreate(savedInstanceState: Bundle?) {
        val splash = installSplashScreen()
        // Edge-to-edge: transparent system bars with dark icons; the app paints its own token
        // background behind the status bar and the 3-button / gesture navigation bar.
        val clear = SystemBarStyle.light(Color.TRANSPARENT, Color.TRANSPARENT)
        enableEdgeToEdge(statusBarStyle = clear, navigationBarStyle = clear)
        super.onCreate(savedInstanceState)
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) window.isNavigationBarContrastEnforced = false
        splash.setKeepOnScreenCondition { viewModel.startRoute.value == null }
        splash.setOnExitAnimationListener { it.playExit() }
        haptics.attach(window.decorView)
        setContent {
            val start by viewModel.startRoute.collectAsStateWithLifecycle()
            start?.let { route ->
                ChameleonRoot(
                    startRoute = route,
                    onOnboardingDone = viewModel::onOnboardingDone,
                    onAmbience = audio::setAmbience,
                )
            }
        }
    }
}
