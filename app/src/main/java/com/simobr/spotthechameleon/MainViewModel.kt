package com.simobr.spotthechameleon

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.simobr.spotthechameleon.core.data.progress.ProgressRepository
import com.simobr.spotthechameleon.navigation.Route
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import javax.inject.Inject

/** Launch: the splash stays until saved state says where to start (00: first launch → 01, later → 05). */
@HiltViewModel
class MainViewModel @Inject constructor(private val progress: ProgressRepository) : ViewModel() {

    /** Null while Progress loads (splash keeps showing). */
    val startRoute: StateFlow<Route?> = flow {
        emit(if (progress.progress.first().onboarded) Route.Home else Route.Onboarding)
    }.stateIn(viewModelScope, SharingStarted.Eagerly, null)

    fun onOnboardingDone() {
        viewModelScope.launch { progress.markOnboarded() }
    }
}
