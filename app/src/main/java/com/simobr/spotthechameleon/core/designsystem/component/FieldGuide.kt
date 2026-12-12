package com.simobr.spotthechameleon.core.designsystem.component

import androidx.annotation.DrawableRes
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import com.simobr.spotthechameleon.core.designsystem.theme.speciesName
import com.simobr.spotthechameleon.core.designsystem.theme.ChameleonColors
import com.simobr.spotthechameleon.core.designsystem.theme.ChameleonTheme
import com.simobr.spotthechameleon.core.domain.content.SpeciesArt

/**
 * 19 · Field Guide cell (104 × 116 at 360 dp, radius 20): the species tint, its art (84 × 44 box,
 * 10 dp in), the name in a two-line box, the condition under it. [art] null = not found yet: the
 * grey silhouette, Ink 3 name. [equipped]: a 2 dp Jungle ring inside the cell. The whole cell is
 * one touch target (≥ 48 dp) read as one item.
 */
@Composable
fun SpeciesCell(
    name: String,
    condition: String,
    tint: Color,
    art: SpeciesArt?,
    equipped: Boolean,
    description: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val sizes = ChameleonTheme.sizes
    val shape = ChameleonTheme.shapes.lg
    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        modifier = modifier
            .clip(shape)
            .background(tint)
            .then(if (equipped) Modifier.border(sizes.guideEquippedRing, ChameleonColors.Jungle, shape) else Modifier)
            .clickable(onClick = onClick)
            .clearAndSetSemantics {
                contentDescription = description
                role = Role.Button
                selected = equipped
            }
            .heightIn(min = sizes.guideCellHeight)
            .padding(top = sizes.guideCellPadding, bottom = sizes.guideCellPadding),
    ) {
        Box(Modifier.size(sizes.guideCellArtWidth, sizes.guideCellArtHeight), contentAlignment = Alignment.Center) {
            if (art != null) {
                ChameleonArt(art.palette(), art.chameleonPattern(), contentDescription = null, modifier = Modifier.fillMaxWidth())
            } else {
                ChameleonArt(
                    palette = ChameleonPalette(ChameleonColors.Ink, ChameleonColors.Ink, ChameleonColors.Ink),
                    pattern = ChameleonPattern.None,
                    contentDescription = null,
                    silhouette = true,
                    modifier = Modifier.fillMaxWidth(),
                )
            }
        }
        Text(
            name,
            style = ChameleonTheme.type.cellName.speciesName(),
            color = if (art != null) ChameleonColors.Ink else ChameleonColors.Ink3,
            textAlign = TextAlign.Center,
            // No line cap: the box is two lines tall at least; at 320 dp × font 1.3 a hyphenated
            // name ("Flap-/necked/chameleon") needs a third line rather than being cut.
            modifier = Modifier
                .padding(top = sizes.guideCellNameTop, start = sizes.guideCellNamePaddingH, end = sizes.guideCellNamePaddingH)
                .heightIn(min = sizes.guideCellNameHeight),
        )
        Text(
            condition,
            style = ChameleonTheme.type.cellCond,
            color = ChameleonColors.Ink2,
            textAlign = TextAlign.Center,
            modifier = Modifier.padding(top = sizes.guideCellCondTop, start = sizes.guideCellNamePaddingH, end = sizes.guideCellNamePaddingH),
        )
    }
}

/** 20 · fact row: white, radius 16, 60 dp, a 22 dp Jungle icon 16 dp in, label (12/16 Ink 2) over value (600 15/20). */
@Composable
fun FactRow(@DrawableRes icon: Int, label: String, value: String, modifier: Modifier = Modifier) {
    val sizes = ChameleonTheme.sizes
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(sizes.speciesFactTextStart),
        modifier = modifier
            .fillMaxWidth()
            .clip(ChameleonTheme.shapes.mdLarge)
            .background(ChameleonColors.Card)
            .semantics(mergeDescendants = true) {}
            .heightIn(min = sizes.speciesFactHeight)
            .padding(horizontal = sizes.speciesFactPaddingH, vertical = sizes.speciesFactPaddingV),
    ) {
        ChameleonIcon(icon, contentDescription = null, tint = ChameleonColors.Jungle, size = sizes.speciesFactIcon)
        Column {
            Text(label, style = ChameleonTheme.type.caption, color = ChameleonColors.Ink2)
            Text(value, style = ChameleonTheme.type.fact, color = ChameleonColors.Ink)
        }
    }
}

/** 19 · the filter chips row (single select). */
@Composable
fun FilterChips(labels: List<String>, selected: Int, onSelect: (Int) -> Unit, modifier: Modifier = Modifier) {
    // A FlowRow so a chip that no longer fits at 320 dp / font 1.3 drops to its own line.
    Box(contentAlignment = Alignment.CenterStart, modifier = modifier.heightIn(min = ChameleonTheme.spacing.touchMin)) {
        FlowRow(
            horizontalArrangement = Arrangement.spacedBy(ChameleonTheme.sizes.guideChipsGap),
            verticalArrangement = Arrangement.spacedBy(ChameleonTheme.sizes.guideChipsGap),
            itemVerticalAlignment = Alignment.CenterVertically,
        ) {
            labels.forEachIndexed { i, label ->
                ModeChip(
                    text = label,
                    state = if (i == selected) ModeChipState.Selected else ModeChipState.Unselected,
                    onClick = { onSelect(i) },
                )
            }
        }
    }
}
