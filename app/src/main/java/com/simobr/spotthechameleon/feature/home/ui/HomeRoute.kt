package com.simobr.spotthechameleon.feature.home.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.Modifier
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.simobr.spotthechameleon.core.designsystem.theme.ChameleonColors
import com.simobr.spotthechameleon.core.domain.crickets.Mode
import com.simobr.spotthechameleon.feature.home.state.HomeEvent
import com.simobr.spotthechameleon.feature.home.state.HomeViewModel

/** Where 05 leads (05 caption "Taps"). */
class HomeActions(
    val onPlay: (Mode) -> Unit,
    val onCrickets: () -> Unit,
    val onLocked: (Mode) -> Unit,
    val onHide: () -> Unit,
    val onGuide: () -> Unit,
)

/** 05 wired to [HomeViewModel]. Back is the system default (start destination: leaves the app). */
@Composable
fun HomeRoute(
    actions: HomeActions,
    bottomBar: @Composable () -> Unit,
    modifier: Modifier = Modifier,
    viewModel: HomeViewModel = hiltViewModel(),
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val go by rememberUpdatedState(actions)
    LaunchedEffect(viewModel) {
        viewModel.events.collect { event ->
            when (event) {
                is HomeEvent.Play -> go.onPlay(event.mode)
                HomeEvent.Crickets -> go.onCrickets()
                is HomeEvent.Locked -> go.onLocked(event.mode)
                HomeEvent.Hide -> go.onHide()
                HomeEvent.Guide -> go.onGuide()
            }
        }
    }
    val ui = state
    if (ui == null) {
        Box(modifier.fillMaxSize().background(ChameleonColors.Surface))
        return
    }
    HomeScreen(
        state = ui,
        onChip = viewModel::onChip,
        onStart = viewModel::onStart,
        onCrickets = viewModel::onCrickets,
        onHide = viewModel::onHide,
        onGuide = viewModel::onGuide,
        modifier = modifier,
        bottomBar = bottomBar,
    )
}
