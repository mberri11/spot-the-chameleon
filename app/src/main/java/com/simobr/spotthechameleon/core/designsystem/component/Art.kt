package com.simobr.spotthechameleon.core.designsystem.component

import androidx.annotation.DrawableRes
import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.size
import androidx.compose.material3.Icon
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.graphics.vector.VectorGroup
import androidx.compose.ui.graphics.vector.VectorPath
import androidx.compose.ui.res.vectorResource
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.unit.Dp
import com.simobr.spotthechameleon.R
import com.simobr.spotthechameleon.core.designsystem.theme.ChameleonColors
import com.simobr.spotthechameleon.core.designsystem.theme.ChameleonSizes
import com.simobr.spotthechameleon.core.designsystem.theme.ChameleonTemplateColors

/**
 * Rebuilds a vector with the same paths: every solid colour goes through [color], and with
 * [fillStrokes] a stroke-only path is also filled with its stroke colour (the kit draws filled
 * hearts and the filled play icon from the same outline icons with fill=currentColor).
 */
internal fun ImageVector.rebuilt(fillStrokes: Boolean = false, color: (Color) -> Color = { it }): ImageVector {
    val builder = ImageVector.Builder(
        name = name,
        defaultWidth = defaultWidth,
        defaultHeight = defaultHeight,
        viewportWidth = viewportWidth,
        viewportHeight = viewportHeight,
        tintColor = tintColor,
        tintBlendMode = tintBlendMode,
        autoMirror = autoMirror,
    )

    fun Brush?.mapped(): Brush? = if (this is SolidColor) SolidColor(color(value)) else this

    fun walk(group: VectorGroup) {
        group.forEach { node ->
            when (node) {
                is VectorGroup -> {
                    builder.addGroup(
                        name = node.name,
                        rotate = node.rotation,
                        pivotX = node.pivotX,
                        pivotY = node.pivotY,
                        scaleX = node.scaleX,
                        scaleY = node.scaleY,
                        translationX = node.translationX,
                        translationY = node.translationY,
                        clipPathData = node.clipPathData,
                    )
                    walk(node)
                    builder.clearGroup()
                }
                is VectorPath -> {
                    val stroke = node.stroke.mapped()
                    val addFill = fillStrokes && node.fill == null && stroke != null
                    builder.addPath(
                        pathData = node.pathData,
                        pathFillType = node.pathFillType,
                        name = node.name,
                        fill = if (addFill) stroke else node.fill.mapped(),
                        fillAlpha = if (addFill) node.strokeAlpha else node.fillAlpha,
                        stroke = stroke,
                        strokeAlpha = node.strokeAlpha,
                        strokeLineWidth = node.strokeLineWidth,
                        strokeLineCap = node.strokeLineCap,
                        strokeLineJoin = node.strokeLineJoin,
                        strokeLineMiter = node.strokeLineMiter,
                        trimPathStart = node.trimPathStart,
                        trimPathEnd = node.trimPathEnd,
                        trimPathOffset = node.trimPathOffset,
                    )
                }
            }
        }
    }
    walk(root)
    return builder.build()
}

/**
 * A UI icon (24 dp, 2 dp stroke, round caps) tinted with one colour. [filled] fills the outline
 * with the same colour, as the board does for a full life and the START HUNTING play icon.
 * Icon-only buttons must pass a [contentDescription].
 */
@Composable
fun ChameleonIcon(
    @DrawableRes id: Int,
    contentDescription: String?,
    modifier: Modifier = Modifier,
    tint: Color = ChameleonColors.Ink,
    size: Dp = ChameleonSizes.icon,
    filled: Boolean = false,
) {
    val vector = ImageVector.vectorResource(id)
    val drawn = if (filled) remember(vector) { vector.rebuilt(fillStrokes = true) } else vector
    Icon(imageVector = drawn, contentDescription = contentDescription, tint = tint, modifier = modifier.size(size))
}

/** A species' three tint slots. The pattern slot is the [ChameleonPattern]; it is drawn in [accent]. */
@Immutable
data class ChameleonPalette(val body: Color, val accent: Color, val belly: Color)

/** content/species.json "pattern": bands | spots | speckle | none. */
enum class ChameleonPattern { Bands, Spots, Speckle, None }

private class Template(@DrawableRes val id: Int, val colors: ChameleonPalette)

private fun template(pattern: ChameleonPattern, tongue: Boolean): Template = with(ChameleonTemplateColors) {
    when {
        // The only tongue drawing in the kit is the banded mascot (see P02 report).
        tongue -> Template(R.drawable.art_mascot_tongue, ChameleonPalette(TongueBody, TongueAccent, TongueBelly))
        pattern == ChameleonPattern.Bands -> Template(R.drawable.art_pattern_bands, ChameleonPalette(BandsBody, BandsAccent, BandsBelly))
        pattern == ChameleonPattern.Spots -> Template(R.drawable.art_pattern_spots, ChameleonPalette(SpotsBody, SpotsAccent, SpotsBelly))
        pattern == ChameleonPattern.Speckle -> Template(R.drawable.art_pattern_speckle, ChameleonPalette(SpeckleBody, SpeckleAccent, SpeckleBelly))
        else -> Template(R.drawable.art_species_teal, ChameleonPalette(NoneBody, NoneAccent, NoneBelly))
    }
}

/** The drawable ChameleonArt draws for a pattern (for the resolution test). */
@DrawableRes
fun chameleonTemplateDrawable(pattern: ChameleonPattern, tongue: Boolean = false, silhouette: Boolean = false): Int =
    if (silhouette) R.drawable.art_pattern_silhouette else template(pattern, tongue).id

/**
 * Chameleon · drawing template (Components board): one vector per pattern with tint slots body,
 * accent, belly. The template drawable is drawn in one species' colours (generated
 * [ChameleonTemplateColors]); those colours are swapped for [palette]. [silhouette] draws the
 * not-found-yet silhouette. Width comes from [modifier]; height follows the drawing.
 */
@Composable
fun ChameleonArt(
    palette: ChameleonPalette,
    pattern: ChameleonPattern,
    contentDescription: String?,
    modifier: Modifier = Modifier,
    tongue: Boolean = false,
    silhouette: Boolean = false,
) {
    val id = chameleonTemplateDrawable(pattern, tongue, silhouette)
    val source = ImageVector.vectorResource(id)
    val drawn = remember(source, palette, silhouette, pattern, tongue) {
        if (silhouette) {
            source
        } else {
            val from = template(pattern, tongue).colors
            source.rebuilt { c ->
                when (c) {
                    from.body -> palette.body
                    from.accent -> palette.accent
                    from.belly -> palette.belly
                    else -> c
                }
            }
        }
    }
    Image(
        imageVector = drawn,
        contentDescription = contentDescription,
        contentScale = ContentScale.Fit,
        modifier = modifier.aspectRatio(drawn.viewportWidth / drawn.viewportHeight),
    )
}
