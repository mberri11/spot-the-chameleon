package com.simobr.spotthechameleon.feature.play.ui

import androidx.activity.compose.BackHandler
import androidx.annotation.StringRes
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LifecycleEventEffect
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.simobr.spotthechameleon.feature.play.state.Phase
import com.simobr.spotthechameleon.feature.play.state.PlayExit
import com.simobr.spotthechameleon.feature.play.state.PlayUiState
import com.simobr.spotthechameleon.feature.play.state.PlayViewModel

/**
 * 06–12 wired to [PlayViewModel]: the frame-time timer, Back / ✕ → pause (L8), ON_PAUSE → paused,
 * and the one-shot exits (13 Run over, 21 crickets sheet).
 */
@Composable
fun PlayRoute(
    @StringRes modeName: Int,
    onRunOver: (newBest: Boolean) -> Unit,
    onOpenCrickets: () -> Unit,
    modifier: Modifier = Modifier,
    viewModel: PlayViewModel = hiltViewModel(),
    drawOverBoard: (DrawScope.(tile: (Int) -> Rect) -> Unit)? = null,
    overlay: @Composable (PlayUiState) -> Unit = {},
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val remaining = viewModel.remainingMs.collectAsStateWithLifecycle()
    val runOver by rememberUpdatedState(onRunOver)
    val openCrickets by rememberUpdatedState(onOpenCrickets)

    // Back on a board is never "leave the screen": it pauses (L8); ignored while dealing or revealing.
    BackHandler { viewModel.onBack() }
    // L8 / caption 06: ON_PAUSE → Paused. This screen's lifecycle also pauses under sheet 21;
    // ON_RESUME then resumes a sheet pause (the other pauses wait for "Keep hunting").
    LifecycleEventEffect(Lifecycle.Event.ON_PAUSE) { viewModel.onPause() }
    LifecycleEventEffect(Lifecycle.Event.ON_RESUME) { viewModel.onResume() }

    BoardFrameClock(state.play.phase == Phase.PLAYING, state.play.boardKey, viewModel::onFrame)

    LaunchedEffect(viewModel) {
        viewModel.exits.collect { exit ->
            when (exit) {
                is PlayExit.RunOver -> runOver(exit.newBest)
                PlayExit.Crickets -> openCrickets()
            }
        }
    }

    val actions = remember(viewModel) {
        PlayActions(
            onClose = viewModel::onBack,
            onTileDown = viewModel::onTileDown,
            onDealt = viewModel::onDealt,
            onSquint = viewModel::onSquint,
            onKeep = viewModel::onKeep,
            onLeave = viewModel::onLeave,
        )
    }
    PlayScreen(state, modeName, { remaining.value }, actions, modifier, drawOverBoard)
    overlay(state)
}

/**
 * The board timer runs on frame time (monotonic), only while [playing]; a new board, a pause or a
 * stop restarts the loop, so the first frame after it only sets the baseline.
 */
@Composable
internal fun BoardFrameClock(playing: Boolean, boardKey: Int, onFrame: (Long) -> Unit) {
    val frame by rememberUpdatedState(onFrame)
    LaunchedEffect(playing, boardKey) {
        if (!playing) return@LaunchedEffect
        var last = NO_FRAME
        while (true) {
            withFrameNanos { now ->
                if (last != NO_FRAME) frame(now - last)
                last = now
            }
        }
    }
}

private const val NO_FRAME = -1L
