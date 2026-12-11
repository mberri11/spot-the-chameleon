package com.simobr.spotthechameleon.navigation

import android.app.Activity
import android.content.Context
import android.content.ContextWrapper
import android.view.WindowManager
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.ui.platform.LocalContext
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.ViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewModelScope
import com.simobr.spotthechameleon.core.data.settings.SettingsRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import javax.inject.Inject

/** Settings → Brightness boost, for the play screens. */
@HiltViewModel
class BoardBrightnessViewModel @Inject constructor(settings: SettingsRepository) : ViewModel() {
    val boost: StateFlow<Boolean> = settings.settings.map { it.brightnessBoost }.stateIn(viewModelScope, SharingStarted.Eagerly, false)
}

/** Draws nothing: the play screens (06–12, 17) call it so the boost follows the setting. */
fun interface BoardBrightness {
    @Composable
    fun Apply()
}

/** The app's: Brightness boost from Settings (DataStore). */
val AppBoardBrightness = BoardBrightness {
    val viewModel: BoardBrightnessViewModel = hiltViewModel()
    val boost by viewModel.boost.collectAsStateWithLifecycle()
    WindowBrightnessBoost(boost)
}

/**
 * Caption 23 "Brightness boost: window brightness 1.0 while a board is on screen": while [on] and
 * this is composed, the window's screenBrightness is 1.0; the value it had is restored when the
 * screen leaves (or the setting is off).
 */
@Composable
fun WindowBrightnessBoost(on: Boolean) {
    val activity = LocalContext.current.findActivity() ?: return
    DisposableEffect(activity, on) {
        if (!on) return@DisposableEffect onDispose { }
        val window = activity.window
        val before = window.attributes.screenBrightness
        window.attributes = window.attributes.apply { screenBrightness = WindowManager.LayoutParams.BRIGHTNESS_OVERRIDE_FULL }
        onDispose { window.attributes = window.attributes.apply { screenBrightness = before } }
    }
}

private tailrec fun Context.findActivity(): Activity? = when (this) {
    is Activity -> this
    is ContextWrapper -> baseContext.findActivity()
    else -> null
}
