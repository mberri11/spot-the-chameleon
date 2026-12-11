package com.simobr.spotthechameleon.feature.play.ui

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.Modifier
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LifecycleEventEffect
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.simobr.spotthechameleon.R
import com.simobr.spotthechameleon.core.designsystem.theme.ChameleonColors
import com.simobr.spotthechameleon.feature.play.state.HidePlayExit
import com.simobr.spotthechameleon.feature.play.state.HidePlayViewModel
import com.simobr.spotthechameleon.feature.play.state.Phase

/**
 * 17 wired to [HidePlayViewModel]: the play screen with "14 / 20" for lives, Back / ✕ → pause
 * ("Leave Today's Hide?"), ON_PAUSE → paused, and the exits (18, sheet 21).
 */
@Composable
fun HidePlayRoute(
    onResult: () -> Unit,
    onOpenCrickets: () -> Unit,
    modifier: Modifier = Modifier,
    viewModel: HidePlayViewModel = hiltViewModel(),
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val remaining = viewModel.remainingMs.collectAsStateWithLifecycle()
    val result by rememberUpdatedState(onResult)
    val openCrickets by rememberUpdatedState(onOpenCrickets)

    BackHandler { viewModel.onBack() }
    LifecycleEventEffect(Lifecycle.Event.ON_PAUSE) { viewModel.onPause() }
    LifecycleEventEffect(Lifecycle.Event.ON_RESUME) { viewModel.onResume() }

    LaunchedEffect(viewModel) {
        viewModel.exits.collect { exit ->
            when (exit) {
                HidePlayExit.RESULT -> result()
                HidePlayExit.CRICKETS -> openCrickets()
            }
        }
    }

    val ui = state
    if (ui == null) {
        // The start is being saved (one write): the surface only, no board yet.
        Box(modifier.fillMaxSize().background(ChameleonColors.Surface))
        return
    }
    BoardFrameClock(ui.play.phase == Phase.PLAYING, ui.play.boardKey) { viewModel.onFrame(it) }
    val actions = remember(viewModel) {
        PlayActions(
            onClose = { viewModel.onBack() },
            onTileDown = { viewModel.onTileDown(it) },
            onDealt = { viewModel.onDealt() },
            onSquint = { viewModel.onSquint() },
            onKeep = { viewModel.onKeep() },
            onLeave = { viewModel.onLeave() },
        )
    }
    PlayScreen(ui, R.string.mode_hide, { remaining.value }, actions, modifier, copy = PlayCopy.HIDE)
}
