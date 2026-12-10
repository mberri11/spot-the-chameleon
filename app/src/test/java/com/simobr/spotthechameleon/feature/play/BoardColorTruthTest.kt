package com.simobr.spotthechameleon.feature.play

import android.app.Application
import androidx.compose.foundation.layout.size
import androidx.compose.ui.Modifier
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.graphics.toPixelMap
import androidx.compose.ui.test.captureToImage
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onRoot
import androidx.compose.ui.unit.dp
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.simobr.spotthechameleon.core.designsystem.component.ChameleonPalette
import com.simobr.spotthechameleon.core.designsystem.component.ChameleonPattern
import com.simobr.spotthechameleon.core.designsystem.component.Habitat
import com.simobr.spotthechameleon.core.designsystem.component.PlayBoard
import com.simobr.spotthechameleon.core.designsystem.component.PlayBoardState
import com.simobr.spotthechameleon.core.designsystem.theme.ChameleonColors
import com.simobr.spotthechameleon.core.designsystem.theme.ChameleonSizes
import com.simobr.spotthechameleon.core.designsystem.theme.ChameleonTheme
import com.simobr.spotthechameleon.core.designsystem.theme.hexColor
import com.simobr.spotthechameleon.core.domain.TestContent
import com.simobr.spotthechameleon.core.domain.board.BoardGenerator
import com.simobr.spotthechameleon.core.domain.run.BoardSeeds
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

/**
 * Colour truth (P06 extra 1): render real boards, read back every tile's centre pixel and compare
 * it with the makeBoard() hex, exactly. One level per grid size and habitat.
 *
 * Bark: the tile centre is where two scale strokes of the texture meet (cell point 10, 6 of the
 * 20 × 12 cell), so the fill is read at the nearest texture-free point, the same column, 11/12
 * down the centre cell (y = 0.5833 t). The centre pixel itself is checked to be identical on
 * every base tile (the texture is drawn identically, P06 extra 1).
 */
@RunWith(AndroidJUnit4::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [36], qualifiers = "w360dp-h800dp-port-xxhdpi", application = Application::class)
class BoardColorTruthTest {

    @get:Rule
    val compose = createComposeRule()

    private val generator = BoardGenerator(TestContent.levelTable)
    private val palette = ChameleonPalette(ChameleonColors.Jungle, ChameleonColors.Sun, ChameleonColors.Leaf)

    @Test
    fun everyTileCentreIsTheExactBoardHex() {
        val levels = listOf(1, 3, 6, 9, 13, 17, 21, 30)
        var level by mutableIntStateOf(levels.first())
        val board by derivedStateOf { generator.makeBoard(BoardSeeds.rng(SEED, level), level) }
        compose.setContent {
            val spec = TestContent.levelTable.spec(level)
            ChameleonTheme(reduceMotion = true) {
                PlayBoard(
                    state = PlayBoardState(
                        boardKey = level,
                        n = board.grid,
                        base = hexColor(board.base),
                        odd = hexColor(board.odd),
                        oddIndex = board.oddIndex,
                        habitat = Habitat.valueOf(spec.habitat.name),
                    ),
                    equipped = palette,
                    equippedPattern = ChameleonPattern.Bands,
                    onTileDown = {},
                    onDealt = {},
                    modifier = Modifier.size(BOARD + ChameleonSizes.tileTouchOutset * 2),
                )
            }
        }
        val report = StringBuilder()
        var checked = 0
        for (l in levels) {
            level = l
            compose.waitForIdle()
            val pixels = compose.onRoot().captureToImage().toPixelMap()
            val density = compose.density.density
            val o = ChameleonSizes.tileTouchOutset.value * density
            val g = ChameleonSizes.boardGap.value * density
            val n = board.grid
            val t = (BOARD.value * density - g * (n - 1)) / n
            val bark = TestContent.levelTable.spec(l).habitat.name == "Bark"
            val textured = mutableSetOf<String>()
            for (i in 0 until n * n) {
                val x0 = Math.round(o + (t + g) * (i % n))
                val y0 = Math.round(o + (t + g) * (i / n))
                val cx = (x0 + t / 2).toInt()
                val cy = (y0 + t * (if (bark) BARK_CLEAR_Y else HALF)).toInt()
                val expected = if (i == board.oddIndex) board.odd else board.base
                val got = "#%06X".format(pixels[cx, cy].toArgb() and RGB)
                checked += 1
                if (got != expected) report.append("level $l tile $i: $got != $expected\n")
                if (bark && i != board.oddIndex) textured += "#%06X".format(pixels[cx, (y0 + t / 2).toInt()].toArgb() and RGB)
            }
            if (bark && textured.size != 1) report.append("level $l: textured centre differs between base tiles: $textured\n")
        }
        assertEquals("", report.toString())
        println("Colour truth: $checked tile centres, all exact")
    }

    private companion object {
        const val SEED = 42L
        const val RGB = 0xFFFFFF
        const val HALF = 0.5f

        /** Bark centre cell (row 2 of 5): 11 of its 12 units down → (2 + 11/12) / 5 of the tile. */
        const val BARK_CLEAR_Y = (2f + 11f / 12f) / 5f
        val BOARD = 328.dp
    }
}
