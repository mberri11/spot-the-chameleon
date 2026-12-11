package com.simobr.spotthechameleon.feature.settings.state

import android.app.Activity
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.simobr.spotthechameleon.BuildConfig
import com.simobr.spotthechameleon.core.ads.PrivacyOptions
import com.simobr.spotthechameleon.core.data.content.Licences
import com.simobr.spotthechameleon.core.data.reset.ResetProgress
import com.simobr.spotthechameleon.core.data.settings.Settings
import com.simobr.spotthechameleon.core.data.settings.SettingsRepository
import com.simobr.spotthechameleon.core.haptics.Haptics
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.receiveAsFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import javax.inject.Inject

/** The dialog open over 23, if any. */
sealed interface SettingsDialog {
    /** "Reset all progress?" Cancel / Reset. */
    data object Reset : SettingsDialog

    /** About: version, fonts, support e-mail. */
    data object About : SettingsDialog

    /** The OFL texts. */
    data class FontLicences(val text: String) : SettingsDialog
}

/** 23: the four L10 Settings, whether the Privacy & consent row shows, the app version, the open dialog. */
data class SettingsUiState(
    val settings: Settings,
    val privacyOptions: Boolean,
    val version: String,
    val dialog: SettingsDialog? = null,
)

/** What 23 asks the platform for (needs the Activity). */
sealed interface SettingsEvent {
    data object PrivacyForm : SettingsEvent
    data object PrivacyPolicy : SettingsEvent
    data object Email : SettingsEvent
}

/**
 * 23 Settings: Sound, Haptics, Colour-vision friendly and Brightness boost write DataStore (tick on
 * every toggle, caption 23). Reset progress is the P04 reset, behind its confirm dialog.
 */
@HiltViewModel
class SettingsViewModel @Inject constructor(
    private val repo: SettingsRepository,
    private val reset: ResetProgress,
    private val licences: Licences,
    private val privacy: PrivacyOptions,
    private val haptics: Haptics,
) : ViewModel() {

    private val dialog = MutableStateFlow<SettingsDialog?>(null)
    private val privacyRequired = privacy.required()

    val uiState: StateFlow<SettingsUiState?> = combine(repo.settings, dialog) { s, d ->
        SettingsUiState(settings = s, privacyOptions = privacyRequired, version = BuildConfig.VERSION_NAME, dialog = d)
    }.stateIn(viewModelScope, SharingStarted.Eagerly, null)

    private val _events = Channel<SettingsEvent>(Channel.BUFFERED)
    val events: Flow<SettingsEvent> = _events.receiveAsFlow()

    fun onSound(on: Boolean) = toggle { repo.setSound(on) }

    fun onHaptics(on: Boolean) = toggle { repo.setHaptics(on) }

    fun onCvdFriendly(on: Boolean) = toggle { repo.setCvdFriendly(on) }

    fun onBrightnessBoost(on: Boolean) = toggle { repo.setBrightnessBoost(on) }

    fun onPrivacyConsent() {
        _events.trySend(SettingsEvent.PrivacyForm)
    }

    /** UMP's own form; needs the Activity (the route passes it). */
    fun showPrivacyForm(activity: Activity) = privacy.show(activity)

    fun onPrivacyPolicy() {
        _events.trySend(SettingsEvent.PrivacyPolicy)
    }

    fun onEmail() {
        _events.trySend(SettingsEvent.Email)
    }

    fun onAbout() {
        dialog.value = SettingsDialog.About
    }

    fun onFontLicences() {
        viewModelScope.launch { dialog.value = SettingsDialog.FontLicences(licences.fontLicences()) }
    }

    fun onReset() {
        dialog.value = SettingsDialog.Reset
    }

    /** Reset confirmed: the P04 reset (keeps onboarding, Settings, consent, ad pacing; Veiled stays found). */
    fun onResetConfirmed() {
        dialog.value = null
        viewModelScope.launch { reset() }
    }

    fun onDismissDialog() {
        dialog.value = null
    }

    private fun toggle(write: suspend () -> Unit) {
        haptics.tick()
        viewModelScope.launch { write() }
    }
}
