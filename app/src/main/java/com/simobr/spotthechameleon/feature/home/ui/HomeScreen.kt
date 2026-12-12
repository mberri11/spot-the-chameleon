package com.simobr.spotthechameleon.feature.home.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import com.simobr.spotthechameleon.R
import com.simobr.spotthechameleon.core.designsystem.component.GuideCard
import com.simobr.spotthechameleon.core.designsystem.component.GuideThumb
import com.simobr.spotthechameleon.core.designsystem.component.HeroButton
import com.simobr.spotthechameleon.core.designsystem.component.HideCard
import com.simobr.spotthechameleon.core.designsystem.component.HomeHeader
import com.simobr.spotthechameleon.core.designsystem.component.ModeChip
import com.simobr.spotthechameleon.core.designsystem.component.ModeChipState
import com.simobr.spotthechameleon.core.designsystem.component.speciesTint
import com.simobr.spotthechameleon.core.designsystem.theme.ChameleonColors
import com.simobr.spotthechameleon.core.designsystem.theme.ChameleonTheme
import com.simobr.spotthechameleon.core.domain.crickets.Mode
import com.simobr.spotthechameleon.feature.home.state.HomeUiState

/**
 * 05 Home, stateless. A LazyColumn (caption 26: the Field Guide card scrolls below the fold on a
 * small phone): the Jungle header; the mode chips (they wrap); START HUNTING; the Today's Hide
 * card; the Field Guide card. [bottomBar] is the app's navigation bar.
 */
@Composable
fun HomeScreen(
    state: HomeUiState,
    onChip: (Mode) -> Unit,
    onStart: () -> Unit,
    onCrickets: () -> Unit,
    onHide: () -> Unit,
    onGuide: () -> Unit,
    modifier: Modifier = Modifier,
    bottomBar: @Composable () -> Unit = {},
) {
    val sizes = ChameleonTheme.sizes
    val margin = ChameleonTheme.spacing.screenMarginCards
    Column(modifier.fillMaxSize().background(ChameleonColors.Surface)) {
        LazyColumn(
            verticalArrangement = Arrangement.spacedBy(sizes.homeGap),
            contentPadding = PaddingValues(bottom = margin),
            modifier = Modifier.weight(1f),
        ) {
            item(key = "header") {
                HomeHeader(
                    title = stringResource(R.string.app_name),
                    crickets = state.crickets,
                    onCrickets = onCrickets,
                    equipped = state.equipped,
                    best = when {
                        !state.hasBest -> null
                        state.bestEye != null -> stringResource(R.string.home_best, state.bestLevel, state.bestEye)
                        else -> stringResource(R.string.home_best_level, state.bestLevel)
                    },
                    // Spec: chips 16 dp under the header (240 → 256), 4 dp more than the 12 dp gap between the rest.
                    modifier = Modifier.padding(bottom = margin - sizes.homeGap),
                )
            }
            item(key = "chips") {
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(sizes.homeChipGap),
                    verticalArrangement = Arrangement.spacedBy(sizes.homeChipGap),
                    modifier = Modifier.fillMaxWidth().padding(horizontal = margin),
                ) {
                    ModeChip(
                        text = stringResource(R.string.mode_hunt),
                        state = if (state.selected == Mode.HUNT) ModeChipState.Selected else ModeChipState.Unselected,
                        onClick = { onChip(Mode.HUNT) },
                    )
                    ModeChip(
                        text = if (state.speedUnlocked) {
                            stringResource(R.string.mode_speed)
                        } else {
                            stringResource(R.string.home_mode_locked, stringResource(R.string.mode_speed), state.speedPrice)
                        },
                        state = when {
                            !state.speedUnlocked -> ModeChipState.Locked
                            state.selected == Mode.SPEED -> ModeChipState.Selected
                            else -> ModeChipState.Unselected
                        },
                        onClick = { onChip(Mode.SPEED) },
                    )
                }
            }
            item(key = "start") {
                HeroButton(
                    text = stringResource(R.string.home_start),
                    onClick = onStart,
                    icon = R.drawable.ic_play,
                    modifier = Modifier.fillMaxWidth().padding(horizontal = margin),
                )
            }
            item(key = "hide") {
                val subtitle = if (state.hideDone) {
                    stringResource(R.string.home_hide_score, state.hideScore, state.hideBoards)
                } else {
                    pluralStringResource(R.plurals.home_hide_not_done, state.hideBoards, state.hideBoards)
                }
                HideCard(
                    title = stringResource(R.string.home_hide_title, state.hideDay),
                    subtitle = subtitle,
                    play = if (state.hideDone) null else stringResource(R.string.home_hide_play),
                    description = stringResource(R.string.home_hide_open, state.hideDay, subtitle),
                    onClick = onHide,
                    modifier = Modifier.padding(horizontal = margin),
                )
            }
            item(key = "guide") {
                GuideCard(
                    title = stringResource(R.string.home_guide_title),
                    count = stringResource(R.string.home_guide_count, state.guideFound, state.guideTotal),
                    fraction = if (state.guideTotal == 0) 0f else state.guideFound.toFloat() / state.guideTotal,
                    thumbs = state.thumbs.map { t ->
                        GuideThumb(t.art, if (t.id != null) speciesTint(t.id) else ChameleonColors.SpeciesTintUnfound)
                    },
                    description = pluralStringResource(R.plurals.home_guide_open, state.guideFound, state.guideFound, state.guideTotal),
                    onClick = onGuide,
                    modifier = Modifier.padding(horizontal = margin),
                )
            }
        }
        bottomBar()
    }
}
