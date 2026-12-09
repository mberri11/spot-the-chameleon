package com.simobr.spotthechameleon.core.designsystem.modifier

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.interaction.InteractionSource
import androidx.compose.foundation.interaction.collectIsFocusedAsState
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.State
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.drawOutline
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.translate
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.unit.Dp
import com.simobr.spotthechameleon.core.designsystem.theme.ChameleonBorders
import com.simobr.spotthechameleon.core.designsystem.theme.ChameleonColors
import com.simobr.spotthechameleon.core.designsystem.theme.ChameleonMotion
import com.simobr.spotthechameleon.core.designsystem.theme.ChameleonTheme

/** Pressed (or [force]d pressed, for the catalog) from an interaction source. */
@Composable
fun InteractionSource.pressedState(force: Boolean): Boolean {
    val pressed by collectIsPressedAsState()
    return force || pressed
}

/** Focused (or [force]d focused, for the catalog). */
@Composable
fun InteractionSource.focusedState(force: Boolean): Boolean {
    val focused by collectIsFocusedAsState()
    return force || focused
}

/** "Press: scale .97, 100 ms" (Components board). */
@Composable
fun Modifier.pressScale(pressed: Boolean): Modifier {
    val scale: State<Float> = animateFloatAsState(
        targetValue = if (pressed) ChameleonMotion.pressedScale else 1f,
        animationSpec = tween(ChameleonTheme.motion.press, easing = ChameleonMotion.standard),
        label = "pressScale",
    )
    return graphicsLayer {
        scaleX = scale.value
        scaleY = scale.value
    }
}

/** "Focus: 3 dp #10261A ring offset 2 dp", following [shape] outside the bounds. */
fun Modifier.focusRing(focused: Boolean, shape: Shape): Modifier = drawWithContent {
    drawContent()
    if (focused) {
        val ring = ChameleonBorders.focusRing.toPx()
        val out = ChameleonBorders.focusRingOffset.toPx() + ring / 2
        val outline = shape.createOutline(Size(size.width + 2 * out, size.height + 2 * out), layoutDirection, this)
        translate(-out, -out) { drawOutline(outline, ChameleonColors.Ink, style = Stroke(ring)) }
    }
}

/**
 * The surface fill of a [shape], with an optional solid shadow: the same shape in [shadowColor],
 * offset [shadowY] down, no blur (TOKENS.md: Jungle dark = button shadow).
 */
fun Modifier.solidFill(shape: Shape, fill: Color, shadowY: Dp, shadowColor: Color): Modifier = drawBehind {
    val outline = shape.createOutline(size, layoutDirection, this)
    val dy = shadowY.toPx()
    if (dy > 0f) translate(top = dy) { drawOutline(outline, shadowColor) }
    drawOutline(outline, fill)
}
