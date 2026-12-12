package com.simobr.spotthechameleon.feature.onboarding.ui

import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.Modifier
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.simobr.spotthechameleon.feature.onboarding.state.OnboardingExit
import com.simobr.spotthechameleon.feature.onboarding.state.OnboardingViewModel
import com.simobr.spotthechameleon.feature.onboarding.state.TutorialViewModel

/**
 * 01 wired to [OnboardingViewModel]. Back is the system default (leaves the app). [onTutorial]
 * opens 02 with the layout and hid time; [onDone] finishes onboarding (Skip).
 */
@Composable
fun OnboardingRoute(
    onTutorial: (layout: Int, hidMs: Long) -> Unit,
    onDone: () -> Unit,
    modifier: Modifier = Modifier,
    viewModel: OnboardingViewModel = hiltViewModel(),
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val tutorial by rememberUpdatedState(onTutorial)
    val done by rememberUpdatedState(onDone)
    LaunchedEffect(viewModel) {
        viewModel.exits.collect { exit ->
            when (exit) {
                is OnboardingExit.Tutorial -> tutorial(exit.layout, exit.hidMs)
                OnboardingExit.Done -> done()
            }
        }
    }
    // 01 leaves composition once 02 has covered it: deal the next layout for 02's Back.
    DisposableEffect(viewModel) { onDispose { viewModel.onHidden() } }
    val actions = remember(viewModel) {
        OnboardingActions(
            onTileDown = viewModel::onTileDown,
            onDealt = viewModel::onDealt,
            onShowMe = viewModel::onShowMe,
            onSkip = viewModel::onSkip,
        )
    }
    OnboardingScreen(state, actions, modifier)
}

/** 02 wired to [TutorialViewModel]. Back is the NavHost's (→ 01). Next / Skip → [onDone]. */
@Composable
fun TutorialRoute(onDone: () -> Unit, modifier: Modifier = Modifier, viewModel: TutorialViewModel = hiltViewModel()) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val done by rememberUpdatedState(onDone)
    LaunchedEffect(viewModel) { viewModel.done.collect { done() } }
    TutorialScreen(state, onNext = viewModel::onDone, onSkip = viewModel::onDone, modifier = modifier)
}
