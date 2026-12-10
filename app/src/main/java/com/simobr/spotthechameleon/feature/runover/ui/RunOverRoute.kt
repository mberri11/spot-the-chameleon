package com.simobr.spotthechameleon.feature.runover.ui

import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.Modifier
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.simobr.spotthechameleon.feature.runover.state.RunOverExit
import com.simobr.spotthechameleon.feature.runover.state.RunOverViewModel

/**
 * 13 / 14 wired to [RunOverViewModel]. Back is the NavHost's (→ 05). [onSecondChance] returns to
 * the board below (the run deals the same level with 1 life).
 */
@Composable
fun RunOverRoute(
    onHuntAgain: () -> Unit,
    onHome: () -> Unit,
    onSecondChance: () -> Unit,
    modifier: Modifier = Modifier,
    viewModel: RunOverViewModel = hiltViewModel(),
) {
    val home by rememberUpdatedState(onHome)
    val secondChance by rememberUpdatedState(onSecondChance)
    if (!viewModel.hasRun) {
        LaunchedEffect(Unit) { home() }
        return
    }
    LaunchedEffect(viewModel) {
        viewModel.onEntered()
        viewModel.exits.collect { if (it == RunOverExit.SECOND_CHANCE) secondChance() }
    }
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    var share by remember { mutableStateOf<ShareRequest?>(null) }
    val actions = remember(viewModel) {
        RunOverActions(
            onSecondChance = viewModel::onSecondChance,
            onShare = {
                viewModel.uiState.value?.let { s -> s.eye?.let { share = ShareRequest(s.equipped, it, s.levelReached) } }
            },
            onHuntAgain = { onHuntAgain() },
            onHome = { home() },
            onIntroDone = viewModel::onIntroDone,
            onCricketsCounted = viewModel::onCricketsCounted,
            onSheetLater = viewModel::onSheetLater,
            onSheetEquip = viewModel::onSheetEquip,
        )
    }
    state?.let { RunOverScreen(it, actions, modifier) }
    EyeSharer(share) { share = null }
}
