package com.simobr.spotthechameleon.feature.fieldguide.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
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
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import com.simobr.spotthechameleon.R
import com.simobr.spotthechameleon.core.designsystem.component.ButtonStyle
import com.simobr.spotthechameleon.core.designsystem.component.ChameleonButton
import com.simobr.spotthechameleon.core.designsystem.component.ChameleonIconButton
import com.simobr.spotthechameleon.core.designsystem.component.FactRow
import com.simobr.spotthechameleon.core.designsystem.component.SpeciesOnBranch
import com.simobr.spotthechameleon.core.designsystem.component.speciesTint
import com.simobr.spotthechameleon.core.designsystem.theme.speciesName
import com.simobr.spotthechameleon.core.designsystem.theme.ChameleonColors
import com.simobr.spotthechameleon.core.designsystem.theme.ChameleonTheme
import com.simobr.spotthechameleon.core.designsystem.theme.containerKey
import com.simobr.spotthechameleon.core.designsystem.theme.containerTransform
import com.simobr.spotthechameleon.feature.fieldguide.state.SpeciesDetailUiState

/**
 * 20 Species detail, stateless: the tinted header with ← and the species on its branch (P07 rule),
 * name, latin, the facts as content has them (Lives in, Size) and how it was found; at the bottom
 * Equip (filled Jungle) or Equipped (tonal, disabled). The page is the end of the container transform
 * from its 19 cell (350 ms; predictive back shrinks it toward the cell).
 */
@Composable
fun SpeciesDetailScreen(state: SpeciesDetailUiState, onBack: () -> Unit, onEquip: () -> Unit, modifier: Modifier = Modifier) {
    val sizes = ChameleonTheme.sizes
    val spacing = ChameleonTheme.spacing
    val type = ChameleonTheme.type
    Column(modifier.containerTransform(containerKey(SPECIES_KEY, state.id)).fillMaxSize().background(ChameleonColors.Surface)) {
        Column(Modifier.weight(1f).verticalScroll(rememberScrollState())) {
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                modifier = Modifier
                    .fillMaxWidth()
                    .background(speciesTint(state.art), ChameleonTheme.shapes.speciesHeader)
                    .windowInsetsPadding(WindowInsets.safeDrawing.union(WindowInsets(top = spacing.safeTop)).only(WindowInsetsSides.Top))
                    .padding(bottom = sizes.speciesArtBottom),
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.fillMaxWidth().height(sizes.playTopBarHeight).padding(horizontal = sizes.playTopBarStart),
                ) {
                    ChameleonIconButton(R.drawable.ic_back, stringResource(R.string.species_back), onBack)
                }
                SpeciesOnBranch(state.art, Modifier.padding(top = sizes.speciesArtTop).width(sizes.speciesArtWidth))
            }
            Text(
                state.name,
                style = type.headline.speciesName(),
                color = ChameleonColors.Ink,
                modifier = Modifier
                    .padding(top = sizes.speciesNameTop, start = spacing.screenMarginText, end = spacing.screenMarginText)
                    .semantics { heading() },
            )
            Text(
                state.latin,
                style = type.latin,
                color = ChameleonColors.Ink2,
                modifier = Modifier.padding(top = sizes.speciesLatinTop, start = spacing.screenMarginText, end = spacing.screenMarginText),
            )
            Column(
                verticalArrangement = Arrangement.spacedBy(sizes.speciesFactGap),
                modifier = Modifier.padding(top = sizes.speciesFactsTop, start = spacing.screenMarginCards, end = spacing.screenMarginCards),
            ) {
                FactRow(R.drawable.ic_globe, stringResource(R.string.species_lives_in), state.range)
                FactRow(R.drawable.ic_ruler, stringResource(R.string.species_size), state.size)
                FactRow(
                    R.drawable.ic_star,
                    stringResource(R.string.species_found),
                    if (state.byHides) {
                        pluralStringResource(R.plurals.species_found_after_hides, state.at, state.at)
                    } else {
                        stringResource(R.string.species_reached_level, state.at)
                    },
                )
            }
        }
        ChameleonButton(
            text = stringResource(if (state.equipped) R.string.species_equipped else R.string.species_equip),
            onClick = onEquip,
            style = if (state.equipped) ButtonStyle.Tonal else ButtonStyle.Primary,
            icon = if (state.equipped) R.drawable.ic_check else null,
            inert = state.equipped,
            modifier = Modifier
                .fillMaxWidth()
                .windowInsetsPadding(WindowInsets.safeDrawing.union(WindowInsets(bottom = spacing.safeBottom)).only(WindowInsetsSides.Bottom))
                .padding(horizontal = spacing.screenMarginCards),
        )
    }
}
