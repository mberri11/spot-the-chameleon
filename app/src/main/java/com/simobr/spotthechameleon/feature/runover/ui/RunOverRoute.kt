package com.simobr.spotthechameleon.feature.runover.ui

import android.content.Context
import android.content.Intent
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.simobr.spotthechameleon.R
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
    val context = LocalContext.current
    val actions = remember(viewModel, context) {
        RunOverActions(
            onSecondChance = viewModel::onSecondChance,
            onShare = { viewModel.uiState.value?.eye?.let { shareEye(context, it) } },
            onHuntAgain = { onHuntAgain() },
            onHome = { home() },
            onIntroDone = viewModel::onIntroDone,
            onSheetLater = viewModel::onSheetLater,
            onSheetEquip = viewModel::onSheetEquip,
        )
    }
    state?.let { RunOverScreen(it, actions, modifier) }
}

/** "Share my eye": text only through the Sharesheet (the design source has no share card). */
fun shareEye(context: Context, eye: Float) {
    context.startActivity(Intent.createChooser(shareEyeIntent(context, eye), null))
}

fun shareEyeIntent(context: Context, eye: Float): Intent = Intent(Intent.ACTION_SEND)
    .setType("text/plain")
    .putExtra(Intent.EXTRA_TEXT, context.getString(R.string.run_over_share_text, eye))
