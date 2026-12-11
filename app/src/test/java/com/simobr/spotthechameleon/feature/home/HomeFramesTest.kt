package com.simobr.spotthechameleon.feature.home

import android.app.Application
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onRoot
import com.github.takahirom.roborazzi.captureRoboImage
import com.simobr.spotthechameleon.FrameVariant
import com.simobr.spotthechameleon.R
import com.simobr.spotthechameleon.core.designsystem.component.ChameleonNavigationBar
import com.simobr.spotthechameleon.core.designsystem.component.NavItem
import com.simobr.spotthechameleon.core.designsystem.theme.ChameleonTheme
import com.simobr.spotthechameleon.feature.home.ui.HomeScreen
import org.junit.Rule
import org.junit.Test
import org.junit.rules.RuleChain
import org.junit.runner.RunWith
import org.robolectric.ParameterizedRobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

/** Roborazzi, frame 05 (file name = frame name), 360 × 800 dp at 3×, plus the small-screen variants. */
@RunWith(ParameterizedRobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [36], qualifiers = "w360dp-h800dp-port-xxhdpi", application = Application::class)
class HomeFramesTest(private val variant: FrameVariant) {

    private val compose = createComposeRule()

    @get:Rule
    val rules: RuleChain = variant.around(compose)

    /** Frame 05: 14 crickets, best level 19 · eye 2.8, Panther equipped, Hunt selected, Speed locked, Day 41 not done, 7 / 24. */
    @Test
    fun frame05() {
        compose.setContent {
            ChameleonTheme(reduceMotion = false) {
                HomeScreen(HomeSamples.frame05, {}, {}, {}, {}, {}) {
                    ChameleonNavigationBar(
                        items = listOf(
                            NavItem(R.drawable.ic_leaf, stringResource(R.string.nav_hunt)),
                            NavItem(R.drawable.ic_book, stringResource(R.string.nav_field_guide), stringResource(R.string.nav_field_guide_short)),
                            NavItem(R.drawable.ic_settings, stringResource(R.string.nav_settings)),
                        ),
                        selectedIndex = 0,
                        onSelect = {},
                    )
                }
            }
        }
        compose.onRoot().captureRoboImage(variant.path("05_home-daily-not-done"))
    }

    companion object {
        @JvmStatic
        @ParameterizedRobolectricTestRunner.Parameters(name = "{0}")
        fun variants(): List<Array<Any>> = FrameVariant.all()
    }
}
