package com.simobr.spotthechameleon.core.designsystem.component

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CornerSize
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Outline
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.clipRect
import androidx.compose.ui.graphics.drawscope.scale
import androidx.compose.ui.graphics.drawscope.translate
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.PathParser
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.min
import kotlin.math.roundToInt
import com.simobr.spotthechameleon.R
import com.simobr.spotthechameleon.core.designsystem.theme.ChameleonAlpha
import com.simobr.spotthechameleon.core.designsystem.theme.ChameleonColors
import com.simobr.spotthechameleon.core.designsystem.theme.ChameleonSizes
import com.simobr.spotthechameleon.core.designsystem.theme.ChameleonTheme
import com.simobr.spotthechameleon.core.designsystem.theme.ChameleonTileGeometry as Geo

/** Habitat textures (Components board): Leaf 1–8, Bark 9–16, Blossom 17+. */
enum class Habitat { Leaf, Bark, Blossom }

/** Tile states (Components board · 3×3 sample). */
enum class BoardMode {
    /** idle: every tile in base colour, the chameleon in its colour. */
    Idle,

    /** found: the chameleon's tile fades to 35 %, cracks into 4 shards, the equipped chameleon sits on it. */
    Found,

    /** wrong + eye peek: the tapped tile is nudged and tinted pink, shake marks; the chameleon peeks. */
    Wrong,

    /** squinted (disabled): [BoardState.squinted] tiles are greyed (#CFCABF), no texture. */
    Squint,
}

/** What a board shows. Which tiles Squint greys is game logic (P06); the board only draws it. */
@Immutable
data class BoardState(
    val n: Int,
    val base: Color,
    val odd: Color,
    val oddIndex: Int,
    val habitat: Habitat,
    val mode: BoardMode = BoardMode.Idle,
    val wrongIndex: Int? = null,
    val squinted: Set<Int> = emptySet(),
)

/** Blossom tile: CSS elliptical border-radius "46% 54% 42% 58% / 52% 44% 56% 48%". */
object BlossomShape : Shape {
    override fun createOutline(size: Size, layoutDirection: LayoutDirection, density: Density): Outline {
        val (w, h) = size
        val rx = Geo.blossomHorizontal.map { it * w } // TL, TR, BR, BL
        val ry = Geo.blossomVertical.map { it * h }
        val path = Path().apply {
            moveTo(rx[0], 0f)
            lineTo(w - rx[1], 0f)
            arcTo(Rect(w - 2 * rx[1], 0f, w, 2 * ry[1]), -90f, 90f, false)
            lineTo(w, h - ry[2])
            arcTo(Rect(w - 2 * rx[2], h - 2 * ry[2], w, h), 0f, 90f, false)
            lineTo(rx[3], h)
            arcTo(Rect(0f, h - 2 * ry[3], 2 * rx[3], h), 90f, 90f, false)
            lineTo(0f, ry[0])
            arcTo(Rect(0f, 0f, 2 * rx[0], 2 * ry[0]), 180f, 90f, false)
            close()
        }
        return Outline.Generic(path)
    }
}

/** The tile shape of a habitat: Leaf 22 % (TOKENS), Bark 20 % (Board template, spec 10), Blossom blob. */
fun tileShape(habitat: Habitat): Shape = when (habitat) {
    // CornerSize(Int) is a percentage of the shorter side; CornerSize(Float) would be pixels.
    Habitat.Leaf -> RoundedCornerShape(CornerSize((Geo.radiusFraction * PERCENT).roundToInt()))
    Habitat.Bark -> RoundedCornerShape(CornerSize((Geo.barkRadiusFraction * PERCENT).roundToInt()))
    Habitat.Blossom -> BlossomShape
}

private const val PERCENT = 100f

/** Textures, verbatim from the Board template (design source): SVG tiles repeated over each tile. */
internal object Texture {
    /** Bark: 20 × 12 cell, three half-circle scales, black stroke 1.1. */
    const val BARK_W = 20f
    const val BARK_H = 12f
    const val BARK_STROKE = 1.1f
    val bark: Path = PathParser()
        .parsePathString("M0 12a10 10 0 0 1 20 0M-10 6a10 10 0 0 1 20 0M10 6a10 10 0 0 1 20 0")
        .toPath()

    /** Blossom speckle: 24 × 24 cell; (cx, cy, r). */
    const val SPECK = 24f
    val speckWhite = listOf(Triple(4f, 5f, 1.6f), Triple(15f, 3f, 1f), Triple(19f, 13f, 1.8f), Triple(8f, 17f, 1.2f))
    val speckBlack = listOf(Triple(11f, 10f, 1.4f), Triple(3f, 20f, 1f), Triple(20f, 21f, 1.1f))

    /** Eye peek: 40 × 40 viewBox; odd ring r 18, white r 11, pupil r 5.5 at (23.5, 21). */
    const val PEEK = 40f
    const val PEEK_CX = 20f
    const val PEEK_CY = 21f
    const val PEEK_RING = 18f
    const val PEEK_WHITE = 11f
    const val PEEK_PUPIL_X = 23.5f
    const val PEEK_PUPIL = 5.5f

    /** Shake marks: 100 × 100 viewBox, two brackets "M5 26Q-1 50 5 74M95 26Q101 50 95 74". */
    const val SHAKE = 100f
    val shake = listOf(floatArrayOf(5f, 26f, -1f, 50f, 5f, 74f), floatArrayOf(95f, 26f, 101f, 50f, 95f, 74f))
}

internal fun DrawScope.drawBark(fade: Float = 1f, area: Size = size) {
    val cellW = area.width / Geo.barkRepeatsX
    val cellH = area.height / Geo.barkRepeatsY
    val color = Color.Black.copy(alpha = ChameleonAlpha.barkStroke * fade)
    for (i in 0 until Geo.barkRepeatsX) {
        for (j in 0 until Geo.barkRepeatsY) {
            translate(i * cellW, j * cellH) {
                clipRect(0f, 0f, cellW, cellH) {
                    scale(cellW / Texture.BARK_W, cellH / Texture.BARK_H, pivot = Offset.Zero) {
                        drawPath(Texture.bark, color, style = Stroke(Texture.BARK_STROKE))
                    }
                }
            }
        }
    }
}

internal fun DrawScope.drawSpeckle(fade: Float = 1f, area: Size = size) {
    val cell = area.width / Geo.speckleRepeats
    val k = cell / Texture.SPECK
    val white = Color.White.copy(alpha = ChameleonAlpha.speckleWhite * fade)
    val black = Color.Black.copy(alpha = ChameleonAlpha.speckleBlack * fade)
    for (i in 0 until Geo.speckleRepeats) {
        for (j in 0 until Geo.speckleRepeats) {
            translate(i * cell, j * cell) {
                Texture.speckWhite.forEach { (x, y, r) -> drawCircle(white, r * k, Offset(x * k, y * k)) }
                Texture.speckBlack.forEach { (x, y, r) -> drawCircle(black, r * k, Offset(x * k, y * k)) }
            }
        }
    }
}

/**
 * One tile: fill, habitat texture drawn identically on every tile, optional pink hit overlay.
 * [squinted] tiles are #CFCABF with no texture.
 */
@Composable
fun ChameleonTile(
    color: Color,
    habitat: Habitat,
    modifier: Modifier = Modifier,
    squinted: Boolean = false,
    hit: Boolean = false,
) {
    Box(
        modifier
            .clip(tileShape(habitat))
            .drawBehind {
                drawRect(if (squinted) ChameleonColors.SquintedTile else color)
                if (!squinted) {
                    when (habitat) {
                        Habitat.Leaf -> Unit
                        Habitat.Bark -> drawBark()
                        Habitat.Blossom -> drawSpeckle()
                    }
                }
                if (hit) drawRect(ChameleonColors.Tongue.copy(alpha = ChameleonAlpha.wrongTileOverlay))
            },
    )
}

/**
 * The play board: n × n tiles, 6 dp gap (LOGIC L3), square in the space it gets, plus the overlays
 * of [BoardMode]. Tiles are tappable when [onTileClick] is set. Overlays (eye peek, chameleon) may
 * draw past the board edge, as on the board.
 */
@Composable
fun TileBoard(
    state: BoardState,
    modifier: Modifier = Modifier,
    gap: Dp = ChameleonSizes.boardGap,
    equipped: ChameleonPalette? = null,
    equippedPattern: ChameleonPattern = ChameleonPattern.Bands,
    onTileClick: ((Int) -> Unit)? = null,
) {
    BoxWithConstraints(modifier.aspectRatio(1f)) {
        val n = state.n
        val board = min(maxWidth, maxHeight)
        val t = (board - gap * (n - 1)) / n
        fun x(i: Int): Dp = (t + gap) * (i % n)
        fun y(i: Int): Dp = (t + gap) * (i / n)
        val wrong = state.mode == BoardMode.Wrong
        val found = state.mode == BoardMode.Found
        for (i in 0 until n * n) {
            val isOdd = i == state.oddIndex
            val isHit = wrong && i == state.wrongIndex
            val label = stringResource(R.string.ds_tile, i + 1, n * n)
            ChameleonTile(
                color = if (isOdd) state.odd else state.base,
                habitat = state.habitat,
                squinted = state.mode == BoardMode.Squint && i in state.squinted,
                hit = isHit,
                modifier = Modifier
                    .offset(x(i), y(i))
                    .size(t)
                    .graphicsLayer {
                        if (found && isOdd) alpha = ChameleonAlpha.revealedTile
                        if (isHit) {
                            translationX = ChameleonSizes.wrongTileNudge.toPx()
                            rotationZ = Geo.wrongTileRotation
                        }
                    }
                    .then(
                        if (onTileClick != null) {
                            Modifier
                                .clickable(interactionSource = null, indication = null, role = Role.Button) { onTileClick(i) }
                                .semantics { contentDescription = label }
                        } else {
                            Modifier
                        },
                    ),
            )
        }
        if (wrong) {
            state.wrongIndex?.let { ShakeMarks(x(it) - ChameleonSizes.shakeMarkOverhang, y(it), t) }
            EyePeek(state.odd, x(state.oddIndex), y(state.oddIndex), t)
        }
        if (found) {
            Shards(state.odd, x(state.oddIndex), y(state.oddIndex), t)
            if (equipped != null) {
                RevealedChameleon(equipped, equippedPattern, x(state.oddIndex), y(state.oddIndex), t)
            }
        }
    }
}

@Composable
private fun ShakeMarks(left: Dp, top: Dp, t: Dp) {
    val width = t + ChameleonSizes.shakeMarkOverhang * 2
    Canvas(Modifier.offset(left, top).size(width, t)) {
        val sx = size.width / Texture.SHAKE
        val sy = size.height / Texture.SHAKE
        val path = Path()
        Texture.shake.forEach { p ->
            path.moveTo(p[0] * sx, p[1] * sy)
            path.quadraticTo(p[2] * sx, p[3] * sy, p[4] * sx, p[5] * sy)
        }
        drawPath(
            path,
            ChameleonColors.Ink.copy(alpha = ChameleonAlpha.shakeMark),
            style = Stroke(ChameleonTheme.borders.shakeMark.toPx(), cap = StrokeCap.Round),
        )
    }
}

@Composable
private fun EyePeek(odd: Color, tileX: Dp, tileY: Dp, t: Dp) {
    val s = t * Geo.peekFraction
    Canvas(Modifier.offset(tileX + (t - s) / 2, tileY - s * Geo.peekRaise).size(s)) {
        val k = size.width / Texture.PEEK
        val c = Offset(Texture.PEEK_CX * k, Texture.PEEK_CY * k)
        drawCircle(odd, Texture.PEEK_RING * k, c)
        drawCircle(ChameleonColors.Card, Texture.PEEK_WHITE * k, c)
        drawCircle(ChameleonColors.Ink, Texture.PEEK_PUPIL * k, Offset(Texture.PEEK_PUPIL_X * k, c.y))
    }
}

@Composable
private fun Shards(odd: Color, tileX: Dp, tileY: Dp, t: Dp) {
    val s = maxOf(ChameleonSizes.shardMin, t * Geo.shardFraction)
    Geo.shards.forEach { (dx, dy, deg) ->
        Box(
            Modifier
                .offset(tileX + t * dx, tileY + t * dy)
                .size(s)
                .rotate(deg)
                .clip(RoundedCornerShape(ChameleonTheme.radii.shard))
                .background(odd),
        )
    }
}

@Composable
private fun RevealedChameleon(palette: ChameleonPalette, pattern: ChameleonPattern, tileX: Dp, tileY: Dp, t: Dp) {
    val w = (t * Geo.revealWidthFraction).coerceIn(ChameleonSizes.revealArtMin, ChameleonSizes.revealArtMax)
    val h = w * TONGUE_ART_H / TONGUE_ART_W
    ChameleonArt(
        palette = palette,
        pattern = pattern,
        contentDescription = null,
        tongue = true,
        modifier = Modifier
            .offset(tileX + t / 2 - w * Geo.revealLeftFraction, tileY + t * Geo.revealTopTileFraction - h * Geo.revealTopArtFraction)
            .width(w),
    )
}

/** art_mascot_tongue viewport (226 × 90). */
internal const val TONGUE_ART_W = 226f
internal const val TONGUE_ART_H = 90f

