package com.simobr.spotthechameleon.feature.crickets.ui

import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.rememberUpdatedState
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.simobr.spotthechameleon.core.designsystem.component.ChameleonSheet
import com.simobr.spotthechameleon.feature.crickets.state.CricketsSheetViewModel
import com.simobr.spotthechameleon.feature.crickets.state.LockedModeViewModel
import com.simobr.spotthechameleon.feature.crickets.state.VideoState

/**
 * 21 (25 when no video can be shown) as the kit's bottom sheet. [noVideo] forces the 25 state (the
 * route list's 25 entry). Back, scrim and drag → [onDismiss].
 */
@Composable
fun CricketsSheetRoute(noVideo: Boolean, onDismiss: () -> Unit, viewModel: CricketsSheetViewModel = hiltViewModel()) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    ChameleonSheet(onDismiss = onDismiss) {
        state?.let { s ->
            val shown = if (noVideo && s.video == VideoState.AVAILABLE) s.copy(video = VideoState.NONE) else s
            CricketsSheetContent(shown, viewModel::onWatch)
        }
    }
}

/**
 * 22 (Speed) as the kit's bottom sheet. Unlock: success haptic, the sheet slides down, then
 * [onUnlocked] (→ 05 with the chip selected). Back, scrim and drag → [onDismiss].
 */
@Composable
fun LockedModeSheetRoute(onUnlocked: () -> Unit, onDismiss: () -> Unit, viewModel: LockedModeViewModel = hiltViewModel()) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val unlocked by rememberUpdatedState(onUnlocked)
    ChameleonSheet(onDismiss = onDismiss) { hide ->
        LaunchedEffect(viewModel) { viewModel.unlocked.collect { hide { unlocked() } } }
        state?.let { s -> LockedModeSheetContent(s, viewModel::onUnlock, viewModel::onWatch) }
    }
}
