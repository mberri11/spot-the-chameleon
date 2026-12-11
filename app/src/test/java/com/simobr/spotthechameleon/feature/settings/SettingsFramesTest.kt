package com.simobr.spotthechameleon.feature.settings

import android.app.Application
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onRoot
import com.github.takahirom.roborazzi.captureRoboImage
import com.simobr.spotthechameleon.FrameVariant
import com.simobr.spotthechameleon.R
import com.simobr.spotthechameleon.core.data.settings.Settings
import com.simobr.spotthechameleon.core.designsystem.component.ChameleonNavigationBar
import com.simobr.spotthechameleon.core.designsystem.component.NavItem
import com.simobr.spotthechameleon.core.designsystem.theme.ChameleonTheme
import com.simobr.spotthechameleon.feature.settings.state.SettingsUiState
import com.simobr.spotthechameleon.feature.settings.ui.SettingsActions
import com.simobr.spotthechameleon.feature.settings.ui.SettingsScreen
import org.junit.Rule
import org.junit.Test
import org.junit.rules.RuleChain
import org.junit.runner.RunWith
import org.robolectric.ParameterizedRobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

/** Roborazzi, frame 23 (file name = frame name), 360 × 800 dp at 3×, plus the small-screen variants. */
@RunWith(ParameterizedRobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [36], qualifiers = "w360dp-h800dp-port-xxhdpi", application = Application::class)
class SettingsFramesTest(private val variant: FrameVariant) {

    private val compose = createComposeRule()

    @get:Rule
    val rules: RuleChain = variant.around(compose)

    /** Frame 23: the defaults (sound and haptics on), Privacy & consent required, "Version 1.0.0". */
    @Test
    fun frame23() {
        val state = SettingsUiState(settings = Settings(), privacyOptions = true, version = FRAME_VERSION)
        compose.setContent {
            ChameleonTheme(reduceMotion = false) {
                SettingsScreen(state, SettingsActions()) {
                    ChameleonNavigationBar(
                        items = listOf(
                            NavItem(R.drawable.ic_leaf, stringResource(R.string.nav_hunt)),
                            NavItem(R.drawable.ic_book, stringResource(R.string.nav_field_guide), stringResource(R.string.nav_field_guide_short)),
                            NavItem(R.drawable.ic_settings, stringResource(R.string.nav_settings)),
                        ),
                        selectedIndex = 2,
                        onSelect = {},
                    )
                }
            }
        }
        compose.onRoot().captureRoboImage(variant.path("23_settings"))
    }

    companion object {
        /** The frame's version; the app shows BuildConfig.VERSION_NAME. */
        private const val FRAME_VERSION = "1.0.0"

        @JvmStatic
        @ParameterizedRobolectricTestRunner.Parameters(name = "{0}")
        fun variants(): List<Array<Any>> = FrameVariant.all()
    }
}
