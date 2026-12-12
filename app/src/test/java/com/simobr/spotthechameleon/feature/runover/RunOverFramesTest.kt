package com.simobr.spotthechameleon.feature.runover

import android.app.Application
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.ui.Modifier
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onRoot
import com.github.takahirom.roborazzi.ExperimentalRoborazziApi
import com.github.takahirom.roborazzi.captureRoboImage
import com.github.takahirom.roborazzi.captureScreenRoboImage
import com.simobr.spotthechameleon.R
import com.simobr.spotthechameleon.core.designsystem.component.ChameleonSheet
import com.simobr.spotthechameleon.core.designsystem.component.NewSpeciesSheetBody
import com.simobr.spotthechameleon.core.designsystem.component.speciesTint
import com.simobr.spotthechameleon.core.designsystem.theme.ChameleonColors
import com.simobr.spotthechameleon.core.designsystem.theme.ChameleonTheme
import com.simobr.spotthechameleon.feature.runover.state.RunOverUiState
import com.simobr.spotthechameleon.feature.runover.ui.RunOverActions
import com.simobr.spotthechameleon.feature.runover.ui.RunOverScreen
import androidx.compose.ui.res.stringResource
import org.junit.Rule
import com.simobr.spotthechameleon.FrameVariant
import org.junit.rules.RuleChain
import org.robolectric.ParameterizedRobolectricTestRunner
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

/** Roborazzi, one image per design frame (file name = frame name), 360 × 800 dp at 3×, after the entry motion. */
@OptIn(ExperimentalRoborazziApi::class)
@RunWith(ParameterizedRobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [36], qualifiers = "w360dp-h800dp-port-xxhdpi", application = Application::class)
class RunOverFramesTest(private val variant: FrameVariant) {

    private val compose = createComposeRule()

    @get:Rule
    val rules: RuleChain = variant.around(compose)

    private val noop = RunOverActions({}, {}, {}, {}, {}, {}, {}, {})

    private fun frame(name: String, state: RunOverUiState) {
        compose.mainClock.autoAdvance = false
        compose.setContent { ChameleonTheme(reduceMotion = false) { RunOverScreen(state, noop) } }
        compose.mainClock.advanceTimeBy(SETTLED_MS) // entry, count-up, badge and the confetti fall are over
        compose.onRoot().captureRoboImage(variant.path(name))
    }

    @Test
    fun frame13() = frame("13_run-over", RunOverSamples.frame13)

    @Test
    fun frame14() = frame("14_run-over-new-best", RunOverSamples.frame14)

    /** The frame shows the sheet over the plain background (no 13 under the scrim). */
    @Test
    fun frame15() {
        val sp = RunOverSamples.parsons
        compose.mainClock.autoAdvance = false
        compose.setContent {
            ChameleonTheme(reduceMotion = false) {
                Box(Modifier.fillMaxSize().background(ChameleonColors.Surface))
                ChameleonSheet(onDismiss = {}) { _ ->
                    NewSpeciesSheetBody(
                        art = sp.art,
                        tint = speciesTint(sp.art),
                        overline = stringResource(R.string.species_new_overline),
                        name = sp.name,
                        latin = sp.latin,
                        body = stringResource(R.string.species_found_level, sp.at),
                        later = stringResource(R.string.species_later),
                        equip = stringResource(R.string.species_equip),
                        onLater = {},
                        onEquip = {},
                    )
                }
            }
        }
        compose.mainClock.advanceTimeBy(SETTLED_MS)
        compose.waitForIdle()
        captureScreenRoboImage(variant.path("15_new-species-found-sheet"))
    }


    companion object {
        @JvmStatic
        @ParameterizedRobolectricTestRunner.Parameters(name = "{0}")
        fun variants(): List<Array<Any>> = FrameVariant.all()
        private const val SETTLED_MS = 2_000L
    }
}
