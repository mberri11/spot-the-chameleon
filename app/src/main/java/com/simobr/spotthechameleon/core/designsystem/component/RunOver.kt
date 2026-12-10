package com.simobr.spotthechameleon.core.designsystem.component

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.graphics.drawscope.scale
import androidx.compose.ui.graphics.drawscope.translate
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.text.style.TextAlign
import com.simobr.spotthechameleon.R
import com.simobr.spotthechameleon.core.designsystem.theme.ChameleonColors
import com.simobr.spotthechameleon.core.designsystem.theme.ChameleonConfetti
import com.simobr.spotthechameleon.core.designsystem.theme.ChameleonMotion
import com.simobr.spotthechameleon.core.designsystem.theme.ChameleonTheme
import com.simobr.spotthechameleon.core.domain.rng.SplitMix64

/**
 * A 13/14 stat: value (DynaPuff 28/34) over a caption, card radius 20, padding 14 × 8.
 * [crickets] = the Sun-soft card; [ring] = 14's 2 dp gold ring on a stat that beat the best.
 */
@Composable
fun StatCard(value: String, label: String, modifier: Modifier = Modifier, crickets: Boolean = false, ring: Boolean = false) {
    val shape = ChameleonTheme.shapes.lg
    val sizes = ChameleonTheme.sizes
    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(sizes.statGap),
        modifier = modifier
            .background(if (crickets) ChameleonColors.SunSoft else ChameleonColors.Card, shape)
            .then(if (ring) Modifier.border(sizes.statRing, ChameleonColors.Sun, shape) else Modifier)
            .padding(horizontal = sizes.statPaddingH, vertical = sizes.statPaddingV),
    ) {
        Text(value, style = ChameleonTheme.type.headline, color = ChameleonColors.Ink, maxLines = 1, textAlign = TextAlign.Center)
        Text(label, style = ChameleonTheme.type.caption, color = ChameleonColors.Ink2, textAlign = TextAlign.Center)
    }
}

/** 14 "NEW BEST": Sun pill 32 dp, filled 18 dp star, 700 13/16. [scale] is read in the draw phase. */
@Composable
fun NewBestBadge(text: String, modifier: Modifier = Modifier, scale: () -> Float = { 1f }) {
    val sizes = ChameleonTheme.sizes
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(sizes.badgeGap),
        modifier = modifier
            .graphicsLayer {
                val s = scale()
                scaleX = s
                scaleY = s
            }
            .height(sizes.chipHeight)
            .background(ChameleonColors.Sun, ChameleonTheme.shapes.full)
            .padding(horizontal = sizes.badgePaddingH),
    ) {
        ChameleonIcon(R.drawable.ic_star, contentDescription = null, tint = ChameleonColors.Ink, size = sizes.chipIcon, filled = true)
        Text(text, style = ChameleonTheme.type.badge, color = ChameleonColors.Ink)
    }
}

private class Piece(val vx: Float, val vy: Float, val rotation: Float, val scale: Float, val color: Color)

/**
 * 14: [ChameleonMotion.confettiCount] pieces burst from [origin] (px in this canvas) and fall under
 * gravity; [progress] 0..1 over the fall is read in the draw phase. Not drawn at 0 or 1.
 */
@Composable
fun Confetti(progress: () -> Float, origin: () -> Offset, modifier: Modifier = Modifier) {
    val colors = listOf(ChameleonColors.Leaf, ChameleonColors.Jungle, ChameleonColors.Sun, ChameleonColors.Tongue)
    val pieces = remember {
        val rng = SplitMix64(ChameleonConfetti.SEED)
        fun between(a: Float, b: Float) = a + (b - a) * rng.nextDouble().toFloat()
        List(ChameleonMotion.confettiCount) { i ->
            Piece(
                vx = between(-ChameleonConfetti.spreadX, ChameleonConfetti.spreadX),
                vy = -between(ChameleonConfetti.liftMin, ChameleonConfetti.liftMax),
                rotation = between(0f, FULL_TURN),
                scale = between(ChameleonConfetti.scaleMin, ChameleonConfetti.scaleMax),
                color = colors[i % colors.size],
            )
        }
    }
    val sizes = ChameleonTheme.sizes
    val corner = ChameleonTheme.radii.confetti
    Canvas(modifier) {
        val t = progress()
        if (t <= 0f || t >= 1f) return@Canvas
        val o = origin()
        val piece = Size(sizes.confettiWidth.toPx(), sizes.confettiHeight.toPx())
        val r = CornerRadius(corner.toPx())
        pieces.forEach { p ->
            val x = o.x + p.vx * size.width * t
            val y = o.y + (p.vy * t + ChameleonConfetti.gravity * t * t / 2) * size.height
            translate(x, y) {
                rotate(p.rotation + FULL_TURN * ChameleonConfetti.spinTurns * t, Offset.Zero) {
                    scale(p.scale, Offset.Zero) {
                        drawRoundRect(p.color, Offset(-piece.width / 2, -piece.height / 2), piece, r)
                    }
                }
            }
        }
    }
}

private const val FULL_TURN = 360f
