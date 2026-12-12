package com.simobr.spotthechameleon.core.designsystem.component

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.tween
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import com.simobr.spotthechameleon.R
import com.simobr.spotthechameleon.core.designsystem.theme.speciesName
import com.simobr.spotthechameleon.core.designsystem.theme.ChameleonMotion
import com.simobr.spotthechameleon.core.domain.fieldguide.NewSpecies
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.union
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.layout
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import com.simobr.spotthechameleon.core.designsystem.theme.ChameleonAlpha
import com.simobr.spotthechameleon.core.designsystem.theme.ChameleonColors
import com.simobr.spotthechameleon.core.designsystem.theme.ChameleonTheme
import com.simobr.spotthechameleon.core.designsystem.theme.ChameleonTileGeometry
import com.simobr.spotthechameleon.core.domain.content.SpeciesArt
import kotlinx.coroutines.launch
import kotlin.math.roundToInt

/**
 * The kit's M3 modal bottom sheet: white, top radius 28, a 32 × 4 handle 12 dp from the top, scrim
 * Ink at 55 %. Back, scrim tap and drag down call [onDismiss]. The rise is M3's own motion.
 * [content] gets `hide(then)`: a button slides the sheet down, then `then` runs (removes it).
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ChameleonSheet(
    onDismiss: () -> Unit,
    modifier: Modifier = Modifier,
    content: @Composable ColumnScope.(hide: (then: () -> Unit) -> Unit) -> Unit,
) {
    val state = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    val scope = rememberCoroutineScope()
    val hide: (() -> Unit) -> Unit = { then ->
        scope.launch { state.hide() }.invokeOnCompletion { if (!state.isVisible) then() }
    }
    val xl = ChameleonTheme.radii.xl
    ModalBottomSheet(
        onDismissRequest = onDismiss,
        modifier = modifier,
        sheetState = state,
        shape = RoundedCornerShape(topStart = xl, topEnd = xl),
        containerColor = ChameleonColors.Card,
        contentColor = ChameleonColors.Ink,
        tonalElevation = ChameleonTheme.elevation.flat,
        scrimColor = ChameleonColors.Ink.copy(alpha = ChameleonAlpha.scrim),
        dragHandle = { SheetHandle() },
        contentWindowInsets = { WindowInsets(0) },
        content = { content(hide) },
    )
}

/** The 32 × 4 handle, 12 dp below the sheet's top edge. */
@Composable
fun SheetHandle(modifier: Modifier = Modifier) {
    val sizes = ChameleonTheme.sizes
    Box(
        modifier
            .padding(top = sizes.sheetHandleTop)
            .size(sizes.sheetHandleWidth, sizes.sheetHandleHeight)
            .background(ChameleonColors.LifeEmpty, RoundedCornerShape(ChameleonTheme.radii.sheetHandle)),
    )
}

/** Species art panel tint (source SP.*.tint), by content id; a species without one gets the unfound tint. */
fun speciesTint(id: String): Color = when (id) {
    "veiled" -> ChameleonColors.SpeciesTintVeiled
    "panther" -> ChameleonColors.SpeciesTintPanther
    "jacksons" -> ChameleonColors.SpeciesTintJacksons
    "carpet" -> ChameleonColors.SpeciesTintCarpet
    "flap_necked" -> ChameleonColors.SpeciesTintFlapNecked
    "parsons" -> ChameleonColors.SpeciesTintParsons
    "brookesia_micra" -> ChameleonColors.SpeciesTintBrookesiaMicra
    else -> ChameleonColors.SpeciesTintUnfound
}

/**
 * A drawn species on its branch, the source's viewBox −4 26 250 96 (15, 20): [modifier] sets the
 * width, the height follows. [drop] 0..1 (draw phase) lowers the chameleon onto the branch, which
 * does not move (15: 250 ms overshoot).
 */
@Composable
fun SpeciesOnBranch(art: SpeciesArt, modifier: Modifier = Modifier, drop: () -> Float = { 1f }, contentDescription: String? = null) {
    val dropBy = ChameleonTheme.sizes.runOverSlide
    Box(
        modifier
            .aspectRatio(ChameleonTileGeometry.sheetArtAspect)
            .semantics { if (contentDescription != null) this.contentDescription = contentDescription },
    ) {
        Box(
            Modifier
                .layout { measurable, constraints ->
                    val w = (constraints.maxWidth * ChameleonTileGeometry.sheetSpeciesWidth).roundToInt()
                    val placeable = measurable.measure(constraints.copy(minWidth = w, maxWidth = w, minHeight = 0))
                    layout(constraints.maxWidth, constraints.maxHeight) {
                        placeable.place((constraints.maxWidth * ChameleonTileGeometry.sheetSpeciesX).roundToInt(), 0)
                    }
                }
                .branchBehind(),
        ) {
            ChameleonArt(
                palette = art.palette(),
                pattern = art.chameleonPattern(),
                contentDescription = null,
                modifier = Modifier
                    .fillMaxWidth()
                    .graphicsLayer { translationY = -dropBy.toPx() * (1f - drop()) },
            )
        }
    }
}

/**
 * 15 body (below the handle): the tinted art panel, overline, name, latin, the unlock line, then
 * Later (outline) and Equip (primary). [drop] 0..1 (draw phase) lowers the chameleon onto the
 * branch, which does not move.
 */
@Composable
fun NewSpeciesSheetBody(
    art: SpeciesArt,
    tint: Color,
    overline: String,
    name: String,
    latin: String,
    body: String,
    later: String,
    equip: String,
    onLater: () -> Unit,
    onEquip: () -> Unit,
    modifier: Modifier = Modifier,
    drop: () -> Float = { 1f },
) {
    val sizes = ChameleonTheme.sizes
    val type = ChameleonTheme.type
    val margin = ChameleonTheme.spacing.screenMarginCards
    Column(
        modifier
            .fillMaxWidth()
            .windowInsetsPadding(
                WindowInsets.navigationBars.union(WindowInsets(bottom = sizes.sheetBottom)).only(WindowInsetsSides.Bottom),
            ),
    ) {
        Box(
            contentAlignment = Alignment.Center,
            modifier = Modifier
                .padding(top = sizes.sheetArtTop, start = margin, end = margin)
                .fillMaxWidth()
                .background(tint, RoundedCornerShape(ChameleonTheme.radii.sheetArt))
                .padding(vertical = sizes.sheetArtPadding),
        ) {
            SpeciesOnBranch(art, Modifier.width(sizes.sheetArtWidth), drop)
        }
        Column(
            verticalArrangement = Arrangement.spacedBy(sizes.sheetTextGap),
            modifier = Modifier.padding(top = sizes.sheetTextTop, start = ChameleonTheme.spacing.screenMarginText, end = ChameleonTheme.spacing.screenMarginText),
        ) {
            Text(overline, style = type.overline, color = ChameleonColors.Jungle)
            Text(name, style = type.sheetTitle.speciesName(), color = ChameleonColors.Ink, modifier = Modifier.semantics { heading() })
            Text(latin, style = type.latin, color = ChameleonColors.Ink2)
            Text(body, style = type.body, color = ChameleonColors.Ink, modifier = Modifier.padding(top = sizes.sheetTextGap))
        }
        Row(
            horizontalArrangement = Arrangement.spacedBy(sizes.buttonGap),
            modifier = Modifier.padding(top = sizes.sheetButtonsTop, start = margin, end = margin),
        ) {
            ChameleonButton(later, onLater, Modifier.weight(1f), style = ButtonStyle.Outline)
            ChameleonButton(equip, onEquip, Modifier.weight(1f), style = ButtonStyle.Primary)
        }
    }
}

/**
 * Sheet 15 for [species], over 13/14 or 18 (the host shows it once its own entry has finished).
 * The chameleon drops onto the branch (250 ms overshoot); Later / Equip slide the sheet down
 * first, then call back. Back, scrim tap and drag down = [onLater]. Chime + double tick are the
 * host's (its ViewModel).
 */
@Composable
fun FoundSpeciesSheet(species: NewSpecies, onLater: () -> Unit, onEquip: () -> Unit) {
    val motion = ChameleonTheme.motion
    val drop = remember(species.id) { Animatable(0f) }
    LaunchedEffect(species.id) { drop.animateTo(1f, tween(motion.speciesDrop, easing = ChameleonMotion.overshoot)) }
    ChameleonSheet(onDismiss = onLater) { hide ->
        NewSpeciesSheetBody(
            art = species.art,
            tint = speciesTint(species.id),
            overline = stringResource(R.string.species_new_overline),
            name = species.name,
            latin = species.latin,
            body = if (species.byHides) {
                pluralStringResource(R.plurals.species_found_hides, species.at, species.at)
            } else {
                stringResource(R.string.species_found_level, species.at)
            },
            later = stringResource(R.string.species_later),
            equip = stringResource(R.string.species_equip),
            onLater = { hide(onLater) },
            onEquip = { hide(onEquip) },
            drop = { drop.value },
        )
    }
}
