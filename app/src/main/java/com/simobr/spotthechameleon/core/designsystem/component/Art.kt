package com.simobr.spotthechameleon.core.designsystem.component

import com.simobr.spotthechameleon.core.designsystem.theme.hexColor
import com.simobr.spotthechameleon.core.domain.content.SpeciesArt
import com.simobr.spotthechameleon.core.domain.content.SpeciesPattern
import androidx.annotation.DrawableRes
import androidx.compose.ui.graphics.vector.rememberVectorPainter
import androidx.compose.ui.graphics.drawscope.translate
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.draw.drawBehind
import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.size
import androidx.compose.material3.Icon
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.graphics.vector.VectorGroup
import androidx.compose.ui.graphics.vector.VectorPath
import androidx.compose.ui.res.vectorResource
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.Dp
import com.simobr.spotthechameleon.R
import com.simobr.spotthechameleon.core.designsystem.theme.ChameleonColors
import com.simobr.spotthechameleon.core.designsystem.theme.ChameleonSizes
import com.simobr.spotthechameleon.core.designsystem.theme.ChameleonTemplateColors
import com.simobr.spotthechameleon.core.designsystem.theme.ChameleonTileGeometry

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

private fun template(pattern: ChameleonPattern): Template = with(ChameleonTemplateColors) {
    when {
        pattern == ChameleonPattern.Bands -> Template(R.drawable.art_pattern_bands, ChameleonPalette(BandsBody, BandsAccent, BandsBelly))
        pattern == ChameleonPattern.Spots -> Template(R.drawable.art_pattern_spots, ChameleonPalette(SpotsBody, SpotsAccent, SpotsBelly))
        pattern == ChameleonPattern.Speckle -> Template(R.drawable.art_pattern_speckle, ChameleonPalette(SpeckleBody, SpeckleAccent, SpeckleBelly))
        else -> Template(R.drawable.art_species_teal, ChameleonPalette(NoneBody, NoneAccent, NoneBelly))
    }
}

/** The drawable ChameleonArt draws for a pattern (for the resolution test). The tongue is [R.drawable.art_tongue] behind it. */
@DrawableRes
fun chameleonTemplateDrawable(pattern: ChameleonPattern, silhouette: Boolean = false): Int =
    if (silhouette) R.drawable.art_pattern_silhouette else template(pattern).id

/**
 * Chameleon · drawing template (Components board): one vector per pattern with tint slots body,
 * accent, belly. The template drawable is drawn in one species' colours (generated
 * [ChameleonTemplateColors]); those colours are swapped for [palette]. [silhouette] draws the
 * not-found-yet silhouette. Width comes from [modifier]; height follows the drawing.
 *
 * [tongue] (kit decision): art_tongue (226 × 90) is drawn BEHIND the species drawable; both are 90
 * units tall, the species takes 182 / 226 of the width, left-aligned. [tongueOut] (read in the
 * draw phase) stretches the tongue from its root, 0 = in, 1 = out (09 flick).
 */
@Composable
fun ChameleonArt(
    palette: ChameleonPalette,
    pattern: ChameleonPattern,
    contentDescription: String?,
    modifier: Modifier = Modifier,
    tongue: Boolean = false,
    silhouette: Boolean = false,
    tongueOut: () -> Float = { 1f },
    branch: Boolean = false,
) {
    if (tongue) {
        val tongueArt = ImageVector.vectorResource(R.drawable.art_tongue)
        Box(
            modifier
                .aspectRatio(tongueArt.viewportWidth / tongueArt.viewportHeight)
                .then(if (branch) Modifier.branchBehind(ChameleonTileGeometry.tongueSpeciesWidthFraction) else Modifier)
                .semantics { if (contentDescription != null) this.contentDescription = contentDescription },
        ) {
            Image(
                imageVector = tongueArt,
                contentDescription = null,
                contentScale = ContentScale.FillBounds,
                modifier = Modifier
                    .fillMaxSize()
                    .graphicsLayer {
                        scaleX = tongueOut()
                        transformOrigin = TransformOrigin(ChameleonTileGeometry.tongueRootFraction, TransformOrigin.Center.pivotFractionY)
                    },
            )
            ChameleonArt(
                palette = palette,
                pattern = pattern,
                contentDescription = null,
                modifier = Modifier.fillMaxWidth(ChameleonTileGeometry.tongueSpeciesWidthFraction),
            )
        }
        return
    }
    val id = chameleonTemplateDrawable(pattern, silhouette)
    val source = ImageVector.vectorResource(id)
    val drawn = remember(source, palette, silhouette, pattern) {
        if (silhouette) {
            source
        } else {
            val from = template(pattern).colors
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
        modifier = modifier
            .aspectRatio(drawn.viewportWidth / drawn.viewportHeight)
            .then(if (branch) Modifier.branchBehind() else Modifier),
    )
}

/**
 * Draws art_branch behind a species drawn at this node's top-left, [speciesWidthFraction] of its
 * width (1 = the species alone; with the tongue overlay the species is 182/226). The branch may
 * reach outside the node (26 u left, past the right edge, 2 u below); it is not clipped.
 */
@Composable
fun Modifier.branchBehind(speciesWidthFraction: Float = 1f): Modifier {
    val painter = rememberVectorPainter(ImageVector.vectorResource(R.drawable.art_branch))
    return drawBehind {
        val u = size.width * speciesWidthFraction / ChameleonTileGeometry.branchSpeciesUnits
        translate(left = -ChameleonTileGeometry.branchLeft * u) {
            with(painter) { draw(Size(ChameleonTileGeometry.branchWidth * u, ChameleonTileGeometry.branchHeight * u)) }
        }
    }
}

/** A drawn species' colours (content/species.json) as a palette. */
fun SpeciesArt.palette(): ChameleonPalette = ChameleonPalette(hexColor(body), hexColor(accent), hexColor(belly))

/** content/species.json pattern → drawing template. */
fun SpeciesArt.chameleonPattern(): ChameleonPattern = when (pattern) {
    SpeciesPattern.BANDS -> ChameleonPattern.Bands
    SpeciesPattern.SPOTS -> ChameleonPattern.Spots
    SpeciesPattern.SPECKLE -> ChameleonPattern.Speckle
    SpeciesPattern.NONE -> ChameleonPattern.None
}
