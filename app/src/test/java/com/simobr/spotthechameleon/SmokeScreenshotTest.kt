package com.simobr.spotthechameleon

import android.app.Application
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onRoot
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.github.takahirom.roborazzi.ExperimentalRoborazziApi
import com.github.takahirom.roborazzi.captureRoboImage
import com.github.takahirom.roborazzi.roborazziSystemPropertyOutputDirectory
import com.simobr.spotthechameleon.navigation.Route
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

/** The app root (05 placeholder) at the design frame size: 360x800 dp at 3x (xxhdpi) = 1080x2400 px. */
@OptIn(ExperimentalRoborazziApi::class)
@RunWith(AndroidJUnit4::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [36], qualifiers = "w360dp-h800dp-port-xxhdpi", application = Application::class)
class SmokeScreenshotTest {

    @get:Rule
    val composeRule = createComposeRule()

    @Test
    fun smoke() {
        composeRule.setContent { ChameleonRoot(startRoute = Route.Home, onOnboardingDone = {}, onAmbience = {}) }
        composeRule.onRoot().captureRoboImage("${roborazziSystemPropertyOutputDirectory()}/_smoke.png")
    }
}
