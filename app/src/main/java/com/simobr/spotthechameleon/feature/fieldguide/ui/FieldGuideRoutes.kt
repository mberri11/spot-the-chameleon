package com.simobr.spotthechameleon.feature.fieldguide.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.SnackbarHostState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalResources
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.simobr.spotthechameleon.R
import com.simobr.spotthechameleon.core.designsystem.theme.ChameleonColors
import com.simobr.spotthechameleon.core.domain.fieldguide.GuideCondition
import com.simobr.spotthechameleon.feature.fieldguide.state.FieldGuideEvent
import com.simobr.spotthechameleon.feature.fieldguide.state.FieldGuideViewModel
import com.simobr.spotthechameleon.feature.fieldguide.state.SpeciesDetailViewModel

/** 19 wired to [FieldGuideViewModel]: a found cell → [onOpen] (20), any other → the snackbar. Back is the NavHost's (→ 05). */
@Composable
fun FieldGuideRoute(
    onOpen: (String) -> Unit,
    bottomBar: @Composable () -> Unit,
    modifier: Modifier = Modifier,
    viewModel: FieldGuideViewModel = hiltViewModel(),
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val open by rememberUpdatedState(onOpen)
    val snackbar = remember { SnackbarHostState() }
    val resources = LocalResources.current
    LaunchedEffect(viewModel) {
        viewModel.events.collect { event ->
            when (event) {
                is FieldGuideEvent.Open -> open(event.id)
                is FieldGuideEvent.Locked -> {
                    snackbar.currentSnackbarData?.dismiss()
                    snackbar.showSnackbar(conditionText(resources, event.condition))
                }
            }
        }
    }
    val ui = state
    if (ui == null) {
        Box(modifier.fillMaxSize().background(ChameleonColors.Surface))
        return
    }
    FieldGuideScreen(ui, viewModel::onTab, viewModel::onCell, snackbar, modifier, bottomBar)
}

/** 20 wired to [SpeciesDetailViewModel]. No page for this species (not found, a TODO slot) → [onBack]. */
@Composable
fun SpeciesDetailRoute(onBack: () -> Unit, modifier: Modifier = Modifier, viewModel: SpeciesDetailViewModel = hiltViewModel()) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val back by rememberUpdatedState(onBack)
    val loaded = state
    val species = loaded?.species
    if (species == null) {
        if (loaded != null) LaunchedEffect(Unit) { back() }
        Box(modifier.fillMaxSize().background(ChameleonColors.Surface))
        return
    }
    SpeciesDetailScreen(species, onBack, viewModel::onEquip, modifier)
}

private fun conditionText(resources: android.content.res.Resources, condition: GuideCondition): String = when (condition) {
    is GuideCondition.Level -> resources.getString(R.string.guide_level, condition.level)
    is GuideCondition.ReachLevel -> resources.getString(R.string.guide_reach_level, condition.level)
    is GuideCondition.Hides -> resources.getQuantityString(R.plurals.guide_hides, condition.hides, condition.hides)
    is GuideCondition.MoreHides -> resources.getQuantityString(R.plurals.guide_more_hides, condition.more, condition.more)
}
