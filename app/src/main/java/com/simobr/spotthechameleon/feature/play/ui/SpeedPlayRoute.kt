package com.simobr.spotthechameleon.feature.play.ui

import androidx.activity.compose.BackHandler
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
import com.simobr.spotthechameleon.feature.play.state.Phase
import com.simobr.spotthechameleon.feature.play.state.PlayExit
import com.simobr.spotthechameleon.feature.play.state.SpeedPlayViewModel

/**
 * Speed wired to [SpeedPlayViewModel]: the play screen with the run clock for the lives and no
 * Squint, Back / ✕ → pause (Leave run?), ON_PAUSE → paused, the end → 13 / 14.
 */
@Composable
fun SpeedPlayRoute(
    onRunOver: (newBest: Boolean) -> Unit,
    modifier: Modifier = Modifier,
    viewModel: SpeedPlayViewModel = hiltViewModel(),
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val remaining = viewModel.remainingMs.collectAsStateWithLifecycle()
    val runOver by rememberUpdatedState(onRunOver)

    BackHandler { viewModel.onBack() }
    LifecycleEventEffect(Lifecycle.Event.ON_PAUSE) { viewModel.onPause() }
    LifecycleEventEffect(Lifecycle.Event.ON_RESUME) { viewModel.onResume() }

    // One clock for the whole run: a new board does not restart the frame loop.
    BoardFrameClock(state.play.phase == Phase.PLAYING, boardKey = 0) { viewModel.onFrame(it) }

    LaunchedEffect(viewModel) {
        viewModel.exits.collect { exit -> if (exit is PlayExit.RunOver) runOver(exit.newBest) }
    }

    val actions = remember(viewModel) {
        PlayActions(
            onClose = { viewModel.onBack() },
            onTileDown = { viewModel.onTileDown(it) },
            onDealt = { viewModel.onDealt() },
            onSquint = {},
            onKeep = { viewModel.onKeep() },
            onLeave = { viewModel.onLeave() },
        )
    }
    PlayScreen(state, R.string.mode_speed, { remaining.value }, actions, modifier)
}
