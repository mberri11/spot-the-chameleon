package com.simobr.spotthechameleon.feature.hide

import android.app.Application
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onRoot
import com.github.takahirom.roborazzi.ExperimentalRoborazziApi
import com.github.takahirom.roborazzi.captureRoboImage
import com.simobr.spotthechameleon.R
import com.simobr.spotthechameleon.core.designsystem.theme.ChameleonTheme
import com.simobr.spotthechameleon.core.domain.board.Board
import com.simobr.spotthechameleon.core.domain.level.Channel
import com.simobr.spotthechameleon.feature.hide.ui.HideIntroScreen
import com.simobr.spotthechameleon.feature.hide.ui.HideResultScreen
import com.simobr.spotthechameleon.feature.play.state.BoardCount
import com.simobr.spotthechameleon.feature.play.state.Phase
import com.simobr.spotthechameleon.feature.play.state.PlayMessage
import com.simobr.spotthechameleon.feature.play.state.PlayState
import com.simobr.spotthechameleon.feature.play.state.PlayUiState
import com.simobr.spotthechameleon.feature.play.ui.PlayActions
import com.simobr.spotthechameleon.feature.play.ui.PlayCopy
import com.simobr.spotthechameleon.feature.play.ui.PlayScreen
import com.simobr.spotthechameleon.feature.runover.RunOverSamples
import org.junit.Rule
import com.simobr.spotthechameleon.FrameVariant
import org.junit.rules.RuleChain
import org.robolectric.ParameterizedRobolectricTestRunner
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

/** Frames 16–18 at 360 × 800 dp, 3×, in each frame's state (file name = frame name). */
@OptIn(ExperimentalRoborazziApi::class)
@RunWith(ParameterizedRobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [36], qualifiers = "w360dp-h800dp-port-xxhdpi", application = Application::class)
class HideFramesTest(private val variant: FrameVariant) {

    private val compose = createComposeRule()

    @get:Rule
    val rules: RuleChain = variant.around(compose)

    private fun shot(name: String) = compose.onRoot().captureRoboImage(variant.path(name))

    @Test
    fun frame16() {
        compose.setContent { ChameleonTheme(reduceMotion = false) { HideIntroScreen(HideSamples.frame16, onBack = {}, onStart = {}) } }
        shot("16_today-s-hide-intro")
    }

    /** LOGIC L4 row "17 (board 14 = level 16)": 6×6 Bark, chroma, #BD8C73 / #CE835C; the chameleon where spec 17 puts it. */
    @Test
    fun frame17() {
        val board = Board(16, 6, 3.7, Channel.C, 1, "#BD8C73", "#CE835C", 3.74, oddIndex = 9, timeS = 12, attempts = 1)
        val play = PlayState(
            level = 16, lives = 0, phase = Phase.PLAYING, board = board, habitat = "Bark", boardKey = 13, boardTimeMs = 12_000,
            message = PlayMessage.FoundSoFar(12), progress = BoardCount(14, 20),
        )
        compose.setContent {
            ChameleonTheme(reduceMotion = false) {
                PlayScreen(
                    PlayUiState(play, crickets = 14, squintCost = 3, equipped = RunOverSamples.panther),
                    R.string.mode_hide,
                    { 6_600L },
                    PlayActions({}, {}, {}, {}, {}, {}),
                    copy = PlayCopy.HIDE,
                )
            }
        }
        shot("17_today-s-hide-board-14-of-20")
    }

    /** After the squares have filled (19 × 30 ms + 200 ms). */
    @Test
    fun frame18() {
        compose.mainClock.autoAdvance = false
        compose.setContent { ChameleonTheme(reduceMotion = false) { HideResultScreen(HideSamples.frame18, HideSamples.noop) } }
        compose.mainClock.advanceTimeBy(SETTLED_MS)
        shot("18_today-s-hide-result")
    }


    companion object {
        @JvmStatic
        @ParameterizedRobolectricTestRunner.Parameters(name = "{0}")
        fun variants(): List<Array<Any>> = FrameVariant.all()
        private const val SETTLED_MS = 1_500L
    }
}
