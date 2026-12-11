package com.simobr.spotthechameleon.feature.crickets

import android.app.Application
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.test.junit4.v2.createComposeRule
import com.github.takahirom.roborazzi.ExperimentalRoborazziApi
import com.github.takahirom.roborazzi.captureScreenRoboImage
import com.simobr.spotthechameleon.core.designsystem.component.ChameleonSheet
import com.simobr.spotthechameleon.core.designsystem.theme.ChameleonColors
import com.simobr.spotthechameleon.core.designsystem.theme.ChameleonTheme
import com.simobr.spotthechameleon.feature.crickets.state.CricketsSheetUiState
import com.simobr.spotthechameleon.feature.crickets.state.LockedModeUiState
import com.simobr.spotthechameleon.feature.crickets.state.VideoState
import com.simobr.spotthechameleon.feature.crickets.ui.CricketsSheetContent
import com.simobr.spotthechameleon.feature.crickets.ui.LockedModeSheetContent
import org.junit.Rule
import com.simobr.spotthechameleon.FrameVariant
import org.junit.rules.RuleChain
import org.robolectric.ParameterizedRobolectricTestRunner
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

/** Roborazzi sheets over the frames' Jungle backdrop, 360 × 800 dp at 3×, after the rise. */
@OptIn(ExperimentalRoborazziApi::class)
@RunWith(ParameterizedRobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [36], qualifiers = "w360dp-h800dp-port-xxhdpi", application = Application::class)
class CricketsFramesTest(private val variant: FrameVariant) {

    private val compose = createComposeRule()

    @get:Rule
    val rules: RuleChain = variant.around(compose)

    private fun sheet(name: String, body: @Composable () -> Unit) {
        compose.mainClock.autoAdvance = false
        compose.setContent {
            ChameleonTheme(reduceMotion = false) {
                Box(Modifier.fillMaxSize().background(ChameleonColors.Jungle))
                ChameleonSheet(onDismiss = {}) { _ -> body() }
            }
        }
        compose.mainClock.advanceTimeBy(SETTLED_MS)
        compose.waitForIdle()
        captureScreenRoboImage(variant.path(name))
    }

    /** Frame 21: 14 crickets, a video loaded, 3 of 5 left today. */
    @Test
    fun frame21() = sheet("21_crickets-sheet") {
        CricketsSheetContent(CricketsSheetUiState(balance = 14, video = VideoState.AVAILABLE, videosLeft = 3), {})
    }

    /** Frame 22: Speed, 14 of 40; the frame draws "Watch a video" enabled (the app keeps it off until P12). */
    @Test
    fun frame22() = sheet("22_locked-mode-sheet") {
        LockedModeSheetContent(LockedModeUiState(balance = 14, price = 40, owned = false), {}, {}, videoEnabled = true)
    }

    /** Frame 25: 2 crickets, no video. */
    @Test
    fun frame25() = sheet("25_edge-no-video-available") {
        CricketsSheetContent(CricketsSheetUiState(balance = 2, video = VideoState.NONE, videosLeft = 5), {})
    }


    companion object {
        @JvmStatic
        @ParameterizedRobolectricTestRunner.Parameters(name = "{0}")
        fun variants(): List<Array<Any>> = FrameVariant.all()
        private const val SETTLED_MS = 2_000L
    }
}
