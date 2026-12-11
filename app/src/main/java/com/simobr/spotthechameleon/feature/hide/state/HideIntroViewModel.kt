package com.simobr.spotthechameleon.feature.hide.state

import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.simobr.spotthechameleon.core.data.hide.HideBooks
import com.simobr.spotthechameleon.core.data.hide.HideSnapshot
import com.simobr.spotthechameleon.core.domain.crickets.Crickets
import com.simobr.spotthechameleon.core.domain.hide.HideGate
import com.simobr.spotthechameleon.core.domain.hide.HideRules
import com.simobr.spotthechameleon.core.domain.hide.StreakDot
import com.simobr.spotthechameleon.core.domain.hide.TodaysHide
import com.simobr.spotthechameleon.core.haptics.Haptics
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.receiveAsFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import java.time.LocalDate
import javax.inject.Inject

/** 16. [streak] and [dots] are the streak as it stands today (HideRules.streakOn / week). */
data class HideIntroUiState(
    val day: Int,
    val date: LocalDate,
    val boards: Int,
    val seconds: Int,
    val reward: Int,
    val streak: Int,
    val dots: List<StreakDot>,
)

/** Where 16 goes next. */
enum class HideIntroExit {
    /** START TODAY'S HIDE: 17. */
    PLAY,

    /** Played today, or a hide still open (killed mid-way): 18, this screen skipped. */
    RESULT,
}

/** 16 Today's Hide – intro. Opening it decides once: intro, or straight to 18 (caption 16). */
@HiltViewModel
class HideIntroViewModel @Inject constructor(
    savedState: SavedStateHandle,
    books: HideBooks,
    private val haptics: Haptics,
) : ViewModel() {

    private val book = books.of(savedState)
    private val open = MutableStateFlow(false)

    private val _exits = Channel<HideIntroExit>(Channel.BUFFERED)
    val exits: Flow<HideIntroExit> = _exits.receiveAsFlow()

    /** Null until the gate has decided this screen shows (else it is skipped for 18). */
    val uiState: StateFlow<HideIntroUiState?> = combine(open, book.snapshot) { shown, snap -> if (shown) introOf(snap) else null }
        .stateIn(viewModelScope, SharingStarted.Eagerly, null)

    init {
        viewModelScope.launch {
            val snap = book.snapshot.first()
            if (HideRules.gate(snap.record, snap.today) is HideGate.Result) {
                _exits.send(HideIntroExit.RESULT)
            } else {
                open.value = true
            }
        }
    }

    /** Caption 16: tick on Start, no sound. */
    fun onStart() {
        haptics.tick()
        _exits.trySend(HideIntroExit.PLAY)
    }

    companion object {
        fun introOf(snap: HideSnapshot): HideIntroUiState = HideIntroUiState(
            day = HideRules.dayNumber(snap.stats.firstDate, snap.today),
            date = snap.today,
            boards = TodaysHide.BOARDS,
            seconds = TodaysHide.SECONDS_PER_BOARD,
            reward = Crickets.HIDE_REWARD,
            streak = HideRules.streakOn(snap.stats, snap.today),
            dots = HideRules.week(snap.stats, snap.today),
        )
    }
}
