package com.simobr.spotthechameleon.feature.hide.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.simobr.spotthechameleon.core.designsystem.theme.ChameleonColors
import com.simobr.spotthechameleon.feature.hide.state.HideIntroExit
import com.simobr.spotthechameleon.feature.hide.state.HideIntroViewModel
import com.simobr.spotthechameleon.feature.hide.state.HideResultExit
import com.simobr.spotthechameleon.feature.hide.state.HideResultViewModel

/** 16 wired to [HideIntroViewModel]. Back is the caller's (→ 05). */
@Composable
fun HideIntroRoute(
    onBack: () -> Unit,
    onPlay: () -> Unit,
    onResult: () -> Unit,
    modifier: Modifier = Modifier,
    viewModel: HideIntroViewModel = hiltViewModel(),
) {
    val play by rememberUpdatedState(onPlay)
    val result by rememberUpdatedState(onResult)
    LaunchedEffect(viewModel) {
        viewModel.exits.collect { exit ->
            when (exit) {
                HideIntroExit.PLAY -> play()
                HideIntroExit.RESULT -> result()
            }
        }
    }
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val ui = state
    if (ui == null) {
        Box(modifier.fillMaxSize().background(ChameleonColors.Surface))
    } else {
        HideIntroScreen(ui, onBack, viewModel::onStart, modifier)
    }
}

/** 18 wired to [HideResultViewModel] (sheet 15 inside, the share). Back / ✕ / Done → 05 are the caller's. */
@Composable
fun HideResultRoute(
    onHome: () -> Unit,
    modifier: Modifier = Modifier,
    viewModel: HideResultViewModel = hiltViewModel(),
) {
    val home by rememberUpdatedState(onHome)
    LaunchedEffect(viewModel) {
        viewModel.exits.collect { if (it == HideResultExit.HOME) home() }
    }
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    var share by remember { mutableStateOf<HideShareRequest?>(null) }
    val ui = state
    if (ui == null) {
        Box(modifier.fillMaxSize().background(ChameleonColors.Surface))
    } else {
        LaunchedEffect(Unit) { viewModel.onEntered() }
        val actions = remember(viewModel) {
            HideResultActions(
                onClose = { home() },
                onShare = {
                    viewModel.uiState.value?.let { s -> share = HideShareRequest(s.day, s.results, s.found, s.total, s.streak) }
                },
                onDone = { home() },
                onIntroDone = viewModel::onIntroDone,
                onSheetLater = viewModel::onSheetLater,
                onSheetEquip = viewModel::onSheetEquip,
            )
        }
        HideResultScreen(ui, actions, modifier)
    }
    HideSharer(share) { share = null }
}
