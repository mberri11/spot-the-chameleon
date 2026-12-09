package com.simobr.spotthechameleon.core.designsystem

import android.app.Application
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.github.takahirom.roborazzi.ExperimentalRoborazziApi
import com.github.takahirom.roborazzi.captureRoboImage
import com.github.takahirom.roborazzi.roborazziSystemPropertyOutputDirectory
import com.simobr.spotthechameleon.core.designsystem.catalog.COMPONENTS_SHEET_TAG
import com.simobr.spotthechameleon.core.designsystem.catalog.ComponentsCatalog
import com.simobr.spotthechameleon.core.designsystem.theme.ChameleonTheme
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

/**
 * One tall image with every component state: 360 dp wide at 3x. The window is tall enough that
 * nothing is clipped; the capture is the sheet itself, so the image is as tall as its content.
 */
@OptIn(ExperimentalRoborazziApi::class)
@RunWith(AndroidJUnit4::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [36], qualifiers = "w360dp-h5000dp-port-xxhdpi", application = Application::class)
class ComponentsSheetTest {

    @get:Rule
    val composeRule = createComposeRule()

    @Test
    fun componentsSheet() {
        composeRule.setContent {
            ChameleonTheme(reduceMotion = true) { ComponentsCatalog() }
        }
        composeRule.onNodeWithTag(COMPONENTS_SHEET_TAG)
            .captureRoboImage("${roborazziSystemPropertyOutputDirectory()}/components_sheet.png")
    }
}
