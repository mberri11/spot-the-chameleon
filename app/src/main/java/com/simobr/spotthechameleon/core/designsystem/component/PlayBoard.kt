package com.simobr.spotthechameleon.core.designsystem.component

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.graphics.addOutline
import androidx.compose.ui.graphics.compositeOver
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.clipPath
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.graphics.drawscope.withTransform
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.disabled
import androidx.compose.ui.semantics.onClick
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.Dp
import com.simobr.spotthechameleon.R
import com.simobr.spotthechameleon.core.designsystem.theme.ChameleonAlpha
import com.simobr.spotthechameleon.core.designsystem.theme.ChameleonBorders
import com.simobr.spotthechameleon.core.designsystem.theme.ChameleonColors
import com.simobr.spotthechameleon.core.designsystem.theme.ChameleonMotion
import com.simobr.spotthechameleon.core.designsystem.theme.ChameleonSizes
import com.simobr.spotthechameleon.core.designsystem.theme.ChameleonTheme
import com.simobr.spotthechameleon.core.designsystem.theme.ChameleonTileGeometry as Geo
import kotlin.math.PI
import kotlin.math.floor
import kotlin.math.hypot
import kotlin.math.round
import kotlin.math.sin

/** How the chameleon showed itself (09 found, 11 time out: the same sequence). */
enum class RevealKind { Found, TimedOut }

/** A wrong tap on [index]; [serial] changes on every wrong tap so the same tile can shake twice. */
@Immutable
data class WrongTap(val index: Int, val serial: Int)

/**
 * What the play board shows. Colours are the makeBoard() hex values as opaque sRGB ([hexColor]);
 * the board never computes a colour of its own for a tile in play. [boardKey] changes with every
 * new board (pop-in). [squinted] is in fade order.
 */
@Immutable
data class PlayBoardState(
    val boardKey: Int,
    val n: Int,
    val base: Color,
    val odd: Color,
    val oddIndex: Int,
    val habitat: Habitat,
    val dealing: Boolean = false,
    val squinted: List<Int> = emptyList(),
    val reveal: RevealKind? = null,
    val wrong: WrongTap? = null,
)

/**
 * The play board (06–12). Square; its size is the board plus [ChameleonSizes.tileTouchOutset] on
 * each side, so that every tile's touch target is the tile + 3 dp each side (LOGIC L3).
 *
 * Colour truth: every tile is one opaque sRGB fill with the habitat texture drawn identically on
 * top. No ripple, no pressed overlay, no alpha, no tint, no elevation; a pressed tile only scales.
 * The exceptions happen after a tap has been judged: the wrong tile's pink flash (10), the found
 * tile shown at 35 % as an opaque mix over the panel (09), and squinted tiles fading to grey (12).
 *
 * Touch: a tile reacts on finger DOWN ([onTileDown]); one tap at a time, other fingers ignored.
 * [onDealt] fires once the pop-in has finished (the timer starts on the next frame, 06).
 * [drawOver] draws on top of the board with each tile's rectangle (debug outline).
 */
@Composable
fun PlayBoard(
    state: PlayBoardState,
    equipped: ChameleonPalette,
    equippedPattern: ChameleonPattern,
    onTileDown: (Int) -> Unit,
    onDealt: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    drawOver: (DrawScope.(tile: (Int) -> Rect) -> Unit)? = null,
) {
    val motion = ChameleonTheme.motion
    val n = state.n
    val shape = tileShape(state.habitat)

    // Pop-in: one clock for the whole deal (rows start 40 ms apart).
    val dealTotal = (n - 1) * motion.tilePopStagger + motion.tilePopIn
    val deal = remember(state.boardKey) { Animatable(if (state.dealing) 0f else dealTotal.toFloat()) }
    val dealtNow by rememberUpdatedState(onDealt)
    LaunchedEffect(state.boardKey, state.dealing) {
        if (state.dealing) {
            deal.animateTo(dealTotal.toFloat(), tween(dealTotal, easing = LinearEasing))
            dealtNow()
        }
    }

    val press = remember { Animatable(1f) }
    var pressed by remember { mutableIntStateOf(NONE) }
    LaunchedEffect(pressed) {
        press.animateTo(if (pressed == NONE) 1f else ChameleonMotion.pressedScale, tween(motion.press, easing = ChameleonMotion.standard))
    }

    val revealTotal = motion.revealTongueDelay + motion.revealTongue
    val reveal = remember(state.boardKey, state.reveal) { Animatable(0f) }
    LaunchedEffect(state.boardKey, state.reveal) {
        if (state.reveal != null) reveal.animateTo(revealTotal.toFloat(), tween(revealTotal, easing = LinearEasing))
    }

    val wrongTotal = maxOf(motion.wrongShake, motion.eyePeek)
    val wrong = remember(state.wrong) { Animatable(if (state.wrong == null) wrongTotal.toFloat() else 0f) }
    LaunchedEffect(state.wrong) {
        if (state.wrong != null) wrong.animateTo(wrongTotal.toFloat(), tween(wrongTotal, easing = LinearEasing))
    }

    val squintKey = state.squinted
    val squint = remember(state.boardKey, squintKey) { Animatable(0f) }
    LaunchedEffect(state.boardKey, squintKey) {
        if (squintKey.isNotEmpty()) squint.animateTo(motion.squintFade.toFloat(), tween(motion.squintFade, easing = LinearEasing))
    }
    val fadeOrder = remember(squintKey) { squintKey.withIndex().associate { (k, i) -> i to k } }

    val current by rememberUpdatedState(state)
    val tapsOn by rememberUpdatedState(enabled)
    val tileDown by rememberUpdatedState(onTileDown)

    BoxWithConstraints(modifier) {
        val outsetDp = ChameleonSizes.tileTouchOutset
        val gapDp = ChameleonSizes.boardGap
        val boardDp = maxWidth - outsetDp * 2
        val tDp = (boardDp - gapDp * (n - 1)) / n
        fun originDp(i: Int): Pair<Dp, Dp> = (outsetDp + (tDp + gapDp) * (i % n)) to (outsetDp + (tDp + gapDp) * (i / n))

        Canvas(
            Modifier
                .fillMaxSize()
                .pointerInput(n) {
                    awaitEachGesture {
                        val down = awaitFirstDown(requireUnconsumed = false)
                        val cell = (size.width.toFloat() - 2 * outsetDp.toPx() + gapDp.toPx()) / n
                        val col = floor(down.position.x / cell).toInt()
                        val row = floor(down.position.y / cell).toInt()
                        val s = current
                        val index = row * n + col
                        val hit = col in 0 until n && row in 0 until n && index !in s.squinted
                        if (hit && tapsOn) {
                            down.consume()
                            pressed = index
                            tileDown(index)
                        }
                        // One tap at a time: wait until every finger is up; extra fingers do nothing.
                        do {
                            val event = awaitPointerEvent()
                            event.changes.forEach { it.consume() }
                        } while (event.changes.any { it.pressed })
                        pressed = NONE
                    }
                },
        ) {
            val o = outsetDp.toPx()
            val g = gapDp.toPx()
            val t = (size.width - 2 * o - g * (n - 1)) / n
            // Whole-pixel origins: the texture rasterises the same on every tile (no sub-pixel phase).
            fun origin(i: Int) = Offset(round(o + (t + g) * (i % n)), round(o + (t + g) * (i / n)))
            val tileSize = Size(t, t)
            val outline = Path().apply { addOutline(shape.createOutline(tileSize, layoutDirection, this@Canvas)) }
            val s = current
            val dealMs = deal.value
            val revealMs = reveal.value
            val wrongMs = wrong.value
            val squintMs = squint.value
            val hitIndex = s.wrong?.index
            val slot = if (s.squinted.isEmpty()) 0f else motion.squintFade.toFloat() / s.squinted.size

            for (i in 0 until n * n) {
                val row = i / n
                val popLocal = dealMs - row * motion.tilePopStagger
                if (popLocal < 0f) continue // this row has not popped in yet
                val popP = if (motion.tilePopIn == 0) 1f else (popLocal / motion.tilePopIn).coerceIn(0f, 1f)
                var scale = ChameleonMotion.tilePopFrom + (1f - ChameleonMotion.tilePopFrom) * ChameleonMotion.emphasizedDecelerate.transform(popP)
                if (i == pressed) scale *= press.value

                val isOdd = i == s.oddIndex
                var fill = if (isOdd) s.odd else s.base
                var texture = 1f
                fadeOrder[i]?.let { k ->
                    val p = if (slot == 0f) 1f else ((squintMs - k * slot) / slot).coerceIn(0f, 1f)
                    fill = lerp(fill, ChameleonColors.SquintedTile, p)
                    texture = 1f - p
                }
                if (isOdd && s.reveal != null) {
                    // 09: the found tile stays as a 35 % ghost; drawn as one opaque colour.
                    fill = s.odd.copy(alpha = ChameleonAlpha.revealedTile).compositeOver(ChameleonColors.PlayPanel)
                    texture = ChameleonAlpha.revealedTile
                }
                var dx = 0f
                var rot = 0f
                var flash = false
                if (i == hitIndex && wrongMs < motion.wrongShake) {
                    val wave = sin(2 * PI * ChameleonMotion.wrongShakeCycles * wrongMs / motion.wrongShake).toFloat()
                    dx = ChameleonSizes.wrongTileNudge.toPx() * wave
                    rot = Geo.wrongTileRotation * wave
                    flash = true
                }
                val at = origin(i)
                withTransform({
                    translate(at.x + dx, at.y)
                    rotate(rot, pivot = Offset(t / 2, t / 2))
                    scale(scale, scale, pivot = Offset(t / 2, t / 2))
                }) {
                    clipPath(outline) {
                        drawRect(fill, size = tileSize)
                        if (texture > 0f) {
                            when (s.habitat) {
                                Habitat.Leaf -> Unit
                                Habitat.Bark -> drawBark(texture, tileSize)
                                Habitat.Blossom -> drawSpeckle(texture, tileSize)
                            }
                        }
                        if (flash) drawRect(ChameleonColors.Tongue.copy(alpha = ChameleonAlpha.wrongTileOverlay), size = tileSize)
                    }
                }
            }

            if (hitIndex != null && wrongMs < motion.wrongShake) drawShakeMarks(origin(hitIndex), t)
            if (s.wrong != null && wrongMs < motion.eyePeek) drawEyePeek(s.odd, origin(s.oddIndex), t)
            if (s.reveal != null && revealMs < motion.revealShards) {
                drawShards(s.odd, origin(s.oddIndex), t, revealMs / motion.revealShards)
            }
            drawOver?.invoke(this) { i -> Rect(origin(i), tileSize) }
        }

        // Accessibility: one node per tile (TalkBack double-tap = the same tap).
        for (i in 0 until n * n) {
            val (x, y) = originDp(i)
            val label = stringResource(R.string.ds_tile, i + 1, n * n)
            val off = i in state.squinted
            Box(
                Modifier
                    .offset(x, y)
                    .size(tDp)
                    .semantics {
                        contentDescription = label
                        role = Role.Button
                        if (off || !enabled) disabled()
                        onClick { if (!off && enabled) tileDown(i); true }
                    },
            )
        }

        if (state.reveal != null) {
            val (x, y) = originDp(state.oddIndex)
            RevealArt(equipped, equippedPattern, x, y, tDp) { reveal.value }
        }
    }
}

/** 09: the equipped chameleon pops out of the tile (0.4 → 1.08 → 1) and flicks its tongue. */
@Composable
private fun RevealArt(
    palette: ChameleonPalette,
    pattern: ChameleonPattern,
    tileX: Dp,
    tileY: Dp,
    t: Dp,
    elapsed: () -> Float,
) {
    val motion = ChameleonTheme.motion
    val w = (t * Geo.revealWidthFraction).coerceIn(ChameleonSizes.revealArtMin, ChameleonSizes.revealArtMax)
    val h = w * TONGUE_ART_H / TONGUE_ART_W
    ChameleonArt(
        palette = palette,
        pattern = pattern,
        contentDescription = null,
        tongue = true,
        tongueOut = {
            val local = elapsed() - motion.revealTongueDelay
            if (motion.revealTongue == 0 || local <= 0f) {
                0f
            } else {
                // Out and back: 0 → 1 → 0 over the flick.
                sin(PI * (local / motion.revealTongue).coerceIn(0f, 1f)).toFloat()
            }
        },
        modifier = Modifier
            .offset(tileX + t / 2 - w * Geo.revealLeftFraction, tileY + t * Geo.revealTopTileFraction - h * Geo.revealTopArtFraction)
            .width(w)
            .graphicsLayer {
                val s = popScale(elapsed() - motion.revealPopDelay, motion.revealPop)
                scaleX = s
                scaleY = s
                transformOrigin = TransformOrigin(Geo.revealLeftFraction, Geo.revealTopArtFraction)
            },
    )
}

/** 0.4 → 1.08 (first 60 %, decelerating) → 1 (rest). Before the pop starts the art is not drawn (scale 0). */
private fun popScale(local: Float, duration: Int): Float {
    if (duration == 0) return 1f
    if (local < 0f) return 0f
    val p = (local / duration).coerceIn(0f, 1f)
    return if (p < ChameleonMotion.revealPopPeakAt) {
        val e = ChameleonMotion.emphasizedDecelerate.transform(p / ChameleonMotion.revealPopPeakAt)
        ChameleonMotion.revealPopFrom + (ChameleonMotion.revealPopPeak - ChameleonMotion.revealPopFrom) * e
    } else {
        val e = ChameleonMotion.standard.transform((p - ChameleonMotion.revealPopPeakAt) / (1f - ChameleonMotion.revealPopPeakAt))
        ChameleonMotion.revealPopPeak + (1f - ChameleonMotion.revealPopPeak) * e
    }
}

private fun DrawScope.drawShakeMarks(tile: Offset, t: Float) {
    val over = ChameleonSizes.shakeMarkOverhang.toPx()
    val w = t + 2 * over
    val sx = w / Texture.SHAKE
    val sy = t / Texture.SHAKE
    val path = Path()
    Texture.shake.forEach { p ->
        path.moveTo(tile.x - over + p[0] * sx, tile.y + p[1] * sy)
        path.quadraticTo(tile.x - over + p[2] * sx, tile.y + p[3] * sy, tile.x - over + p[4] * sx, tile.y + p[5] * sy)
    }
    drawPath(
        path,
        ChameleonColors.Ink.copy(alpha = ChameleonAlpha.shakeMark),
        style = Stroke(ChameleonBorders.shakeMark.toPx(), cap = StrokeCap.Round),
    )
}

private fun DrawScope.drawEyePeek(odd: Color, tile: Offset, t: Float) {
    val s = t * Geo.peekFraction
    val left = tile.x + (t - s) / 2
    val top = tile.y - s * Geo.peekRaise
    val k = s / Texture.PEEK
    val c = Offset(left + Texture.PEEK_CX * k, top + Texture.PEEK_CY * k)
    drawCircle(odd, Texture.PEEK_RING * k, c)
    drawCircle(ChameleonColors.Card, Texture.PEEK_WHITE * k, c)
    drawCircle(ChameleonColors.Ink, Texture.PEEK_PUPIL * k, Offset(left + Texture.PEEK_PUPIL_X * k, c.y))
}

/** 09: four shards of the tile fly out 12 dp and fade over [p] 0 → 1. */
private fun DrawScope.drawShards(odd: Color, tile: Offset, t: Float, p: Float) {
    val s = maxOf(ChameleonSizes.shardMin.toPx(), t * Geo.shardFraction)
    val flight = ChameleonSizes.shardFlight.toPx() * p
    val centre = Offset(tile.x + t / 2, tile.y + t / 2)
    val radius = ChameleonTheme.radii.shard.toPx()
    Geo.shards.forEach { (dx, dy, deg) ->
        val home = Offset(tile.x + t * dx, tile.y + t * dy)
        val dir = home + Offset(s / 2, s / 2) - centre
        val len = hypot(dir.x, dir.y).coerceAtLeast(1f)
        val at = home + dir * (flight / len)
        rotate(deg, pivot = at + Offset(s / 2, s / 2)) {
            drawRoundRect(odd, topLeft = at, size = Size(s, s), cornerRadius = CornerRadius(radius), alpha = 1f - p)
        }
    }
}

private const val NONE = -1

/**
 * The pause cover: while a board is paused (Leave dialog, app paused, sheet 21) the board is
 * hidden under an opaque panel with the pause icon, so a pause cannot be used to look longer.
 * No frame draws it; it uses the play panel colour and the kit's ic_pause.
 */
@Composable
fun PauseCover(contentDescription: String, modifier: Modifier = Modifier) {
    Box(
        contentAlignment = Alignment.Center,
        modifier = modifier
            .background(ChameleonColors.PlayPanel)
            .pointerInput(Unit) { awaitEachGesture { awaitFirstDown(requireUnconsumed = false).consume() } }
            .semantics { this.contentDescription = contentDescription },
    ) {
        ChameleonIcon(R.drawable.ic_pause, contentDescription = null, tint = ChameleonColors.Ink2, size = ChameleonSizes.pauseCoverIcon)
    }
}
