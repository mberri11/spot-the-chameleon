package com.simobr.spotthechameleon.feature.play

import android.app.Application
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onRoot
import com.github.takahirom.roborazzi.ExperimentalRoborazziApi
import com.github.takahirom.roborazzi.captureRoboImage
import com.simobr.spotthechameleon.R
import com.simobr.spotthechameleon.core.designsystem.theme.ChameleonTheme
import com.simobr.spotthechameleon.core.domain.TestContent
import com.simobr.spotthechameleon.core.domain.board.Board
import com.simobr.spotthechameleon.core.domain.content.SpeciesPattern
import com.simobr.spotthechameleon.core.domain.level.Channel
import com.simobr.spotthechameleon.core.domain.content.SpeciesArt
import com.simobr.spotthechameleon.feature.play.state.Phase
import com.simobr.spotthechameleon.feature.play.state.PlayMessage
import com.simobr.spotthechameleon.feature.play.state.PlayState
import com.simobr.spotthechameleon.feature.play.state.PlayUiState
import com.simobr.spotthechameleon.feature.play.state.WrongTapAt
import com.simobr.spotthechameleon.feature.play.ui.PlayActions
import com.simobr.spotthechameleon.feature.play.ui.PlayScreen
import org.junit.Rule
import com.simobr.spotthechameleon.FrameVariant
import org.junit.rules.RuleChain
import org.robolectric.ParameterizedRobolectricTestRunner
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

/**
 * Frames 06–12 at 360 × 800 dp, 3×, in each frame's state. Boards are the LOGIC L4 rows the
 * frames use (exact hex); the chameleon tile and squinted tiles are where the specs put them.
 */
@OptIn(ExperimentalRoborazziApi::class)
@RunWith(ParameterizedRobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [36], qualifiers = "w360dp-h800dp-port-xxhdpi", application = Application::class)
class PlayFramesTest(private val variant: FrameVariant) {

    private val compose = createComposeRule()

    @get:Rule
    val rules: RuleChain = variant.around(compose)

    private val noop = PlayActions({}, {}, {}, {}, {}, {})

    /** Frame 09 shows the panther (L9) as the equipped chameleon. */
    private val panther: SpeciesArt = TestContent.species.species.first { it.id == "panther" }.let {
        val c = requireNotNull(it.colors)
        SpeciesArt(c.body, c.accent, c.belly, requireNotNull(SpeciesPattern.fromKey(it.pattern)))
    }

    private fun board(level: Int, grid: Int, blend: Double, channel: Channel, base: String, odd: String, de: Double, oddIndex: Int, timeS: Int) =
        Board(level, grid, blend, channel, 1, base, odd, de, oddIndex, timeS, 1)

    private fun frame(
        name: String,
        play: PlayState,
        remainingMs: Long,
        crickets: Int = 14,
        atMs: Long? = null,
    ) {
        if (atMs != null) compose.mainClock.autoAdvance = false
        compose.setContent {
            ChameleonTheme(reduceMotion = false) {
                PlayScreen(PlayUiState(play, crickets, SQUINT_COST, panther), R.string.mode_hunt, { remainingMs }, noop)
            }
        }
        if (atMs != null) compose.mainClock.advanceTimeBy(atMs)
        compose.onRoot().captureRoboImage(variant.path(name))
    }

    private val l4 = board(4, 3, 15.0, Channel.L, "#759322", "#A2C358", 15.13, 2, 15)
    private val l12 = board(12, 5, 5.5, Channel.C, "#AF784E", "#978172", 5.49, 13, 12)

    @Test
    fun frame06() = frame(
        "06_play-level-4-start-of-board",
        PlayState(4, 3, Phase.PLAYING, l4, "Leaf", 0, 15_000),
        remainingMs = 15_000,
    )

    @Test
    fun frame07() = frame(
        "07_play-level-12-mid-run",
        PlayState(12, 2, Phase.PLAYING, l12, "Bark", 0, 12_000),
        remainingMs = 7_800,
    )

    @Test
    fun frame08() = frame(
        "08_play-level-22-8-8-max-grid",
        PlayState(22, 3, Phase.PLAYING, board(22, 8, 2.2, Channel.H, "#B593DC", "#C08FD3", 2.13, 45, 10), "Blossom", 0, 10_000),
        remainingMs = 6_100,
    )

    /** At 425 ms of the 500 ms sequence: the tongue fully out (the shards have faded by 200 ms). */
    @Test
    fun frame09() = frame(
        "09_reveal-found-it",
        PlayState(12, 2, Phase.REVEAL_FOUND, l12, "Bark", 0, 12_000, message = PlayMessage.Found(42)),
        remainingMs = 7_800,
        atMs = 425,
    )

    /** At 25 ms of the shake: the tile at its −5 dp / −5° extreme, the eye peeking. */
    @Test
    fun frame10() = frame(
        "10_wrong-tap-lose-a-life",
        PlayState(
            9, 2, Phase.PLAYING, board(9, 5, 8.0, Channel.L, "#AE8B63", "#95734B", 8.05, 6, 12), "Bark", 0, 12_000,
            message = PlayMessage.Wrong(2), wrong = WrongTapAt(18, 1),
        ),
        remainingMs = 9_300,
        atMs = 25,
    )

    @Test
    fun frame11() = frame(
        "11_timer-low-last-3-s",
        PlayState(17, 1, Phase.PLAYING, board(17, 7, 3.4, Channel.H, "#D67EA9", "#DD7D92", 3.49, 30, 10), "Blossom", 0, 10_000),
        remainingMs = 2_400,
    )

    /** After the 300 ms fade: 17 of 35 tiles grey (positions from spec 12). */
    @Test
    fun frame12() = frame(
        "12_squint-power-up-active",
        PlayState(
            14, 2, Phase.PLAYING, board(14, 6, 4.5, Channel.L, "#937D57", "#A18A64", 4.42, 21, 12), "Bark", 0, 12_000,
            squintUsed = true, squinted = listOf(0, 3, 5, 6, 8, 11, 13, 14, 16, 19, 24, 26, 27, 29, 32, 34, 35),
        ),
        remainingMs = 8_000,
        crickets = 11,
        atMs = 400,
    )


    companion object {
        @JvmStatic
        @ParameterizedRobolectricTestRunner.Parameters(name = "{0}")
        fun variants(): List<Array<Any>> = FrameVariant.all()
        private const val SQUINT_COST = 3
    }
}
