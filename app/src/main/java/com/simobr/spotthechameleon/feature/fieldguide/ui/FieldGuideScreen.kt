package com.simobr.spotthechameleon.feature.fieldguide.ui

import androidx.compose.animation.AnimatedContent
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.union
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import com.simobr.spotthechameleon.R
import com.simobr.spotthechameleon.core.designsystem.component.ChameleonSnackbar
import com.simobr.spotthechameleon.core.designsystem.component.FilterChips
import com.simobr.spotthechameleon.core.designsystem.component.SpeciesCell
import com.simobr.spotthechameleon.core.designsystem.component.speciesTint
import com.simobr.spotthechameleon.core.designsystem.theme.ChameleonColors
import com.simobr.spotthechameleon.core.designsystem.theme.ChameleonTheme
import com.simobr.spotthechameleon.core.designsystem.theme.FadeThrough
import com.simobr.spotthechameleon.core.designsystem.theme.containerKey
import com.simobr.spotthechameleon.core.designsystem.theme.containerTransform
import com.simobr.spotthechameleon.core.domain.fieldguide.GuideCell
import com.simobr.spotthechameleon.core.domain.fieldguide.GuideCondition
import com.simobr.spotthechameleon.core.domain.fieldguide.GuideTab
import com.simobr.spotthechameleon.feature.fieldguide.state.FieldGuideUiState

/**
 * 19 Field Guide, stateless: title and "7 / 24 found", the Hunt / Today's Hide filter chips, the
 * grid (3 columns, 4 at ≥ 600 dp), the snackbar for a cell not found yet, [bottomBar] (the app's
 * NavigationBar). Tab switch: fade-through 200 ms. A found cell is the start of 20's container transform.
 */
@Composable
fun FieldGuideScreen(
    state: FieldGuideUiState,
    onTab: (GuideTab) -> Unit,
    onCell: (GuideCell) -> Unit,
    snackbar: SnackbarHostState,
    modifier: Modifier = Modifier,
    bottomBar: @Composable () -> Unit = {},
) {
    val sizes = ChameleonTheme.sizes
    val spacing = ChameleonTheme.spacing
    val top = WindowInsets.safeDrawing.union(WindowInsets(top = spacing.safeTop)).only(WindowInsetsSides.Top + WindowInsetsSides.Horizontal)
    Column(modifier.fillMaxSize().background(ChameleonColors.Surface)) {
        Column(Modifier.weight(1f).windowInsetsPadding(top)) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.fillMaxWidth().height(sizes.guideHeaderHeight).padding(horizontal = sizes.guideMarginH),
            ) {
                Text(
                    stringResource(R.string.guide_title),
                    style = ChameleonTheme.type.screenTitle,
                    color = ChameleonColors.Ink,
                    modifier = Modifier.weight(1f).semantics { heading() },
                )
                Text(pluralStringResource(R.plurals.guide_counter, state.found, state.found, state.total), style = ChameleonTheme.type.counter, color = ChameleonColors.Jungle)
            }
            FilterChips(
                labels = listOf(
                    stringResource(R.string.guide_tab_hunt, state.huntFound, state.huntSlots),
                    stringResource(R.string.guide_tab_hide, state.hideFound, state.hideSlots),
                ),
                selected = state.tab.ordinal,
                onSelect = { onTab(GuideTab.entries[it]) },
                modifier = Modifier.padding(horizontal = sizes.guideMarginH),
            )
            Box(Modifier.weight(1f)) {
                val fadeThrough = FadeThrough(ChameleonTheme.motion)
                AnimatedContent(state.tab, transitionSpec = fadeThrough.spec(), label = "guide tab") { tab ->
                    Grid(state.cellsOf(tab), onCell)
                }
                SnackbarHost(snackbar, Modifier.align(Alignment.BottomCenter)) { ChameleonSnackbar(it.visuals.message) }
            }
        }
        bottomBar()
    }
}

@Composable
private fun Grid(cells: List<GuideCell>, onCell: (GuideCell) -> Unit) {
    val sizes = ChameleonTheme.sizes
    val margin = ChameleonTheme.spacing.screenMarginCards
    BoxWithConstraints(Modifier.fillMaxSize()) {
        val columns = if (maxWidth >= sizes.guideWideBreakpoint) WIDE_COLUMNS else COLUMNS
        LazyVerticalGrid(
            columns = GridCells.Fixed(columns),
            contentPadding = PaddingValues(start = margin, end = margin, top = sizes.guideGridTop, bottom = sizes.guideGridTop),
            horizontalArrangement = Arrangement.spacedBy(sizes.guideCellGap),
            verticalArrangement = Arrangement.spacedBy(sizes.guideCellGap),
            modifier = Modifier.fillMaxSize(),
        ) {
            items(cells, key = { it.id }) { cell ->
                val condition = conditionText(cell.condition)
                val name = cell.name ?: stringResource(R.string.guide_not_found)
                SpeciesCell(
                    name = name,
                    condition = condition,
                    tint = if (cell.found) speciesTint(cell.art) else ChameleonColors.SpeciesTintUnfound,
                    art = cell.art,
                    equipped = cell.equipped,
                    description = when {
                        cell.equipped -> stringResource(R.string.guide_cell_equipped, name, condition)
                        else -> stringResource(R.string.guide_cell, name, condition)
                    },
                    onClick = { onCell(cell) },
                    // Only a found cell opens 20, so only it takes part in the container transform.
                    modifier = if (cell.found) Modifier.containerTransform(containerKey(SPECIES_KEY, cell.id)) else Modifier,
                )
            }
        }
    }
}

/** "Level 6", "Reach level 21", "3 hides", "1 more hide". */
@Composable
fun conditionText(condition: GuideCondition): String = when (condition) {
    is GuideCondition.Level -> stringResource(R.string.guide_level, condition.level)
    is GuideCondition.ReachLevel -> stringResource(R.string.guide_reach_level, condition.level)
    is GuideCondition.Hides -> pluralStringResource(R.plurals.guide_hides, condition.hides, condition.hides)
    is GuideCondition.MoreHides -> pluralStringResource(R.plurals.guide_more_hides, condition.more, condition.more)
}

/** Container-transform key kind shared with 20. */
internal const val SPECIES_KEY = "species"

private const val COLUMNS = 3
private const val WIDE_COLUMNS = 4
