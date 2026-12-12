package com.simobr.spotthechameleon.core.designsystem.component

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.SubcomposeLayout
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.Constraints
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.simobr.spotthechameleon.core.designsystem.theme.ChameleonColors
import com.simobr.spotthechameleon.core.designsystem.theme.ChameleonTheme
import kotlin.math.min

/**
 * 01 / 02 page dots: 8 dp dots 8 dp apart, the current page a 24 × 8 Jungle pill, the others
 * #C4CCBF. One accessibility node reading [description] ("Page 1 of 3").
 */
@Composable
fun PageDots(count: Int, current: Int, description: String, modifier: Modifier = Modifier) {
    val sizes = ChameleonTheme.sizes
    val shape = RoundedCornerShape(ChameleonTheme.radii.pageDot)
    Row(
        horizontalArrangement = Arrangement.spacedBy(sizes.pageDotGap),
        verticalAlignment = Alignment.CenterVertically,
        modifier = modifier.clearAndSetSemantics { contentDescription = description },
    ) {
        repeat(count) { i ->
            Box(
                Modifier
                    .size(if (i == current) sizes.pageDotCurrent else sizes.pageDot, sizes.pageDot)
                    .background(if (i == current) ChameleonColors.Jungle else ChameleonColors.PageDotOff, shape),
            )
        }
    }
}

/**
 * 02 "It gets harder every level": one base / chameleon pair, two 36 dp swatches 4 dp apart
 * (radius 8) over its 600 12/16 label "Level 12 · 5.5". Width comes from [modifier].
 */
@Composable
fun SwatchPair(base: Color, odd: Color, label: String, modifier: Modifier = Modifier) {
    val sizes = ChameleonTheme.sizes
    val shape = RoundedCornerShape(ChameleonTheme.radii.swatch)
    Column(verticalArrangement = Arrangement.spacedBy(sizes.swatchLabelGap), modifier = modifier.semantics(mergeDescendants = true) {}) {
        Row(horizontalArrangement = Arrangement.spacedBy(sizes.swatchGap), modifier = Modifier.fillMaxWidth()) {
            Box(Modifier.weight(1f).height(sizes.swatchHeight).background(base, shape))
            Box(Modifier.weight(1f).height(sizes.swatchHeight).background(odd, shape))
        }
        Text(label, style = ChameleonTheme.type.swatchLabel, color = ChameleonColors.Ink2)
    }
}

/**
 * 01 / 02 board panel: the PlayPanel band, full width, with the square board centred 16 dp in
 * (L3: board = min(width, height) − 32 dp), then [below] (02's "It gets harder" section). The
 * band is as tall as the board allows: the height left after [below], never wider than the
 * screen. [board] gets the board's side (tiles only; PlayBoard adds its 3 dp touch outset).
 */
@Composable
fun OnboardingBoardArea(
    modifier: Modifier = Modifier,
    below: @Composable () -> Unit = {},
    board: @Composable (side: Dp) -> Unit,
) {
    val inset = ChameleonTheme.sizes.boardInset
    SubcomposeLayout(modifier) { c ->
        val under = subcompose(SLOT_BELOW, below).map { it.measure(c.copy(minWidth = c.maxWidth, minHeight = 0)) }
        val underHeight = under.sumOf { it.height }
        val band = min(c.maxWidth, c.maxHeight - underHeight).coerceAtLeast(0)
        val side = (band.toDp() - inset * 2).coerceAtLeast(0.dp)
        val panel = subcompose(SLOT_PANEL) {
            Box(Modifier.background(ChameleonColors.PlayPanel), contentAlignment = Alignment.Center) { board(side) }
        }.map { it.measure(Constraints.fixed(c.maxWidth, band)) }
        layout(c.maxWidth, c.maxHeight) {
            panel.forEach { it.place(0, 0) }
            var y = band
            under.forEach {
                it.place(0, y)
                y += it.height
            }
        }
    }
}

private const val SLOT_BELOW = "below"
private const val SLOT_PANEL = "panel"
