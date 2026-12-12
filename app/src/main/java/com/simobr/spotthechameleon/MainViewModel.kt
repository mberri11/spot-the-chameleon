package com.simobr.spotthechameleon

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.simobr.spotthechameleon.core.data.onboarding.Onboarding
import com.simobr.spotthechameleon.core.data.progress.ProgressRepository
import com.simobr.spotthechameleon.core.data.settings.LoadedSettings
import com.simobr.spotthechameleon.navigation.Route
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.filterNotNull
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import javax.inject.Inject

/**
 * Launch (00): the splash stays until the first DataStore reads are done (Settings, and Progress
 * for onboarded); no fixed delay. First launch → 01, later → 05.
 */
@HiltViewModel
class MainViewModel @Inject constructor(
    private val progress: ProgressRepository,
    private val settings: LoadedSettings,
    private val onboarding: Onboarding,
) : ViewModel() {

    /** Null while saved state loads (the splash keeps showing). */
    val startRoute: StateFlow<Route?> = flow {
        settings.current.filterNotNull().first()
        emit(if (progress.progress.first().onboarded) Route.Home else Route.Onboarding)
    }.stateIn(viewModelScope, SharingStarted.Eagerly, null)

    fun onOnboardingDone() {
        viewModelScope.launch { onboarding.finish() }
    }
}
