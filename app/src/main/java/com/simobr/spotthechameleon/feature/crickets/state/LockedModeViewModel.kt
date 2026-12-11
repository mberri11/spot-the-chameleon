package com.simobr.spotthechameleon.feature.crickets.state

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.simobr.spotthechameleon.core.data.crickets.CricketsRepository
import com.simobr.spotthechameleon.core.domain.crickets.Crickets
import com.simobr.spotthechameleon.core.domain.crickets.Mode
import com.simobr.spotthechameleon.core.domain.crickets.Purchase
import com.simobr.spotthechameleon.core.domain.crickets.SpendDecision
import com.simobr.spotthechameleon.core.haptics.Haptics
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.receiveAsFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import javax.inject.Inject

/** 22: the balance against the price, and whether the mode is already owned. */
data class LockedModeUiState(
    val balance: Int,
    val price: Int,
    val owned: Boolean,
    val videoReward: Int = Crickets.REWARDED_REWARD,
) {
    val canUnlock: Boolean get() = !owned && Crickets.canAfford(balance, Purchase.UNLOCK_SPEED)
    val toGo: Int get() = (price - balance).coerceAtLeast(0)
    val shown: Int get() = balance.coerceAtMost(price)
}

/**
 * 22 Locked mode sheet (Speed only: Wallpaper Hunt is cut, L11). Unlock goes through the P04 spend
 * transaction: one unlock_speed row, refused when owned or short. Success haptic, then [unlocked].
 */
@HiltViewModel
class LockedModeViewModel @Inject constructor(
    private val crickets: CricketsRepository,
    private val haptics: Haptics,
) : ViewModel() {

    val uiState: StateFlow<LockedModeUiState?> = combine(crickets.balance, crickets.modes) { balance, modes ->
        LockedModeUiState(balance = balance, price = Purchase.UNLOCK_SPEED.cost, owned = Mode.SPEED in modes)
    }.stateIn(viewModelScope, SharingStarted.Eagerly, null)

    private val _unlocked = Channel<Unit>(Channel.CONFLATED)

    /** One element per unlock: the sheet slides down and 05 shows the chip selected. */
    val unlocked: Flow<Unit> = _unlocked.receiveAsFlow()

    private var spending = false

    fun onUnlock() {
        if (spending) return
        spending = true
        viewModelScope.launch {
            try {
                if (crickets.spend(Purchase.UNLOCK_SPEED) is SpendDecision.Allowed) {
                    haptics.success()
                    _unlocked.trySend(Unit)
                }
            } finally {
                spending = false
            }
        }
    }

    /** P12 shows the rewarded ad here; until then the button is disabled. */
    fun onWatch() = Unit
}
