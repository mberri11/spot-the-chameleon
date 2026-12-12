package com.simobr.spotthechameleon.feature.onboarding

import android.app.Application
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onRoot
import com.github.takahirom.roborazzi.captureRoboImage
import com.simobr.spotthechameleon.FrameVariant
import com.simobr.spotthechameleon.core.designsystem.theme.ChameleonTheme
import com.simobr.spotthechameleon.core.domain.TestContent
import com.simobr.spotthechameleon.core.domain.board.BoardGenerator
import com.simobr.spotthechameleon.core.domain.content.artOf
import com.simobr.spotthechameleon.core.domain.tutorial.TutorialBoard
import com.simobr.spotthechameleon.feature.onboarding.state.OnboardingUiState
import com.simobr.spotthechameleon.feature.onboarding.state.TutorialPair
import com.simobr.spotthechameleon.feature.onboarding.state.TutorialUiState
import com.simobr.spotthechameleon.feature.onboarding.state.TutorialViewModel
import com.simobr.spotthechameleon.feature.onboarding.ui.OnboardingActions
import com.simobr.spotthechameleon.feature.onboarding.ui.OnboardingScreen
import com.simobr.spotthechameleon.feature.onboarding.ui.TutorialScreen
import org.junit.Rule
import org.junit.Test
import org.junit.rules.RuleChain
import org.junit.runner.RunWith
import org.robolectric.ParameterizedRobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

/**
 * Roborazzi, one image per design frame (file name = frame name), 360 × 800 dp at 3×, plus the
 * small-screen variants. The board is the real tutorial board (layout 0), not the design's
 * hand-picked one.
 */
@RunWith(ParameterizedRobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [36], qualifiers = "w360dp-h800dp-port-xxhdpi", application = Application::class)
class OnboardingFramesTest(private val variant: FrameVariant) {

    private val compose = createComposeRule()

    @get:Rule
    val rules: RuleChain = variant.around(compose)

    private val species = TestContent.species
    private val levels = TestContent.levelTable
    private val board = TutorialBoard(BoardGenerator(levels)).board()
    private val habitat = levels.spec(TutorialBoard.LEVEL).habitat.name

    /** Frame 01: tiles in, waiting for a tap. */
    @Test
    fun frame01() {
        val state = OnboardingUiState(
            layout = 0,
            board = board,
            habitat = habitat,
            boardKey = 0,
            dealing = false,
            playing = true,
            wrongIndex = null,
            wrongSerial = 0,
            equipped = species.artOf("veiled"),
        )
        compose.setContent {
            ChameleonTheme(reduceMotion = false) { OnboardingScreen(state, OnboardingActions({}, {}, {}, {})) }
        }
        compose.onRoot().captureRoboImage(variant.path("01_onboarding-find-it"))
    }

    /** Frame 02: "It hid for 2.1 s", Panther equipped (as drawn), the reveal and the copy settled. */
    @Test
    fun frame02() {
        val state = TutorialUiState(
            board = board,
            habitat = habitat,
            hidSeconds = SAMPLE_HID_S,
            pairs = TutorialViewModel.PAIR_LEVELS.map { TutorialPair(it, TutorialViewModel.blendText(levels.spec(it).blend)) },
            equipped = species.artOf("panther"),
        )
        compose.setContent { ChameleonTheme(reduceMotion = false) { TutorialScreen(state, {}, {}) } }
        compose.onRoot().captureRoboImage(variant.path("02_tutorial-reveal-it-gets-harder"))
    }

    companion object {
        /** The design's sample time. */
        const val SAMPLE_HID_S = 2.1

        @JvmStatic
        @ParameterizedRobolectricTestRunner.Parameters(name = "{0}")
        fun variants(): List<Array<Any>> = FrameVariant.all()
    }
}
