package com.simobr.spotthechameleon.feature.play.state

import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.simobr.spotthechameleon.core.audio.AudioController
import com.simobr.spotthechameleon.core.data.content.ContentRepository
import com.simobr.spotthechameleon.core.data.hide.HideBooks
import com.simobr.spotthechameleon.core.data.progress.ProgressRepository
import com.simobr.spotthechameleon.core.data.settings.SettingsRepository
import com.simobr.spotthechameleon.core.domain.content.artOf
import com.simobr.spotthechameleon.core.domain.crickets.Purchase
import com.simobr.spotthechameleon.core.domain.hide.HideReducer
import com.simobr.spotthechameleon.core.domain.hide.TodaysHide
import com.simobr.spotthechameleon.core.domain.level.LevelTable
import com.simobr.spotthechameleon.core.haptics.Haptics
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.receiveAsFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import javax.inject.Inject

/** Where 17 goes next. */
enum class HidePlayExit {
    /** The hide is over (20 boards or Leave), or was already started / played: 18. */
    RESULT,

    /** Squint with too few crickets: sheet 21 (the board is paused and covered). */
    CRICKETS,
}

/**
 * 17. Starting the screen starts today's hide: the start is saved first, and a hide already
 * started for today (also one killed mid-way, whose screen comes back after the process died)
 * is never dealt again: straight to 18. Every board is saved as it is judged.
 */
@OptIn(ExperimentalCoroutinesApi::class)
@HiltViewModel
class HidePlayViewModel @Inject constructor(
    savedState: SavedStateHandle,
    books: HideBooks,
    private val todaysHide: TodaysHide,
    private val levels: LevelTable,
    progress: ProgressRepository,
    content: ContentRepository,
    private val audio: AudioController,
    private val haptics: Haptics,
    private val settings: SettingsRepository,
) : ViewModel() {

    private val book = books.of(savedState)
    private val session = MutableStateFlow<HideSession?>(null)
    private val species = content.species

    private val _exits = Channel<HidePlayExit>(Channel.BUFFERED)
    val exits: Flow<HidePlayExit> = _exits.receiveAsFlow()

    /** Null until the hide has started (one DataStore write). */
    val uiState: StateFlow<PlayUiState?> = session.flatMapLatest { s ->
        if (s == null) {
            flowOf(null)
        } else {
            combine(s.state, book.crickets, progress.progress.map { it.equipped }.distinctUntilChanged()) { play, balance, equipped ->
                PlayUiState(play, balance, Purchase.SQUINT.cost, species.artOf(equipped))
            }
        }
    }.stateIn(viewModelScope, SharingStarted.Eagerly, null)

    val remainingMs: StateFlow<Long> = session
        .flatMapLatest { it?.remainingMs ?: flowOf(HideReducer.BOARD_MS) }
        .stateIn(viewModelScope, SharingStarted.Eagerly, HideReducer.BOARD_MS)

    init {
        viewModelScope.launch {
            val date = book.today()
            if (book.start(date) == null) {
                _exits.send(HidePlayExit.RESULT)
                return@launch
            }
            val s = HideSession(
                reducer = HideReducer(),
                date = date,
                boards = todaysHide.boards(date, settings.settings.first().cvdFriendly),
                habitatOf = { levels.spec(it).habitat.name },
                scope = viewModelScope,
                spendSquint = book::spendSquint,
                onBoard = { found -> book.recordBoard(date, found) },
                feedback = { PlayFeedbackPlayer.play(it, audio, haptics) },
            )
            session.value = s
            s.events.collect { event ->
                when (event) {
                    PlayEvent.RUN_OVER -> _exits.send(HidePlayExit.RESULT)
                    PlayEvent.OPEN_CRICKETS -> _exits.send(HidePlayExit.CRICKETS)
                }
            }
        }
    }

    fun onDealt() = session.value?.onDealt()

    fun onFrame(deltaNanos: Long) = session.value?.onFrame(deltaNanos)

    fun onTileDown(index: Int) = session.value?.onTileDown(index)

    fun onBack() = session.value?.onBack()

    fun onPause() = session.value?.onPause()

    fun onResume() = session.value?.onResume()

    fun onKeep() = session.value?.onKeep()

    fun onLeave() = session.value?.onLeave()

    fun onSquint() = session.value?.onSquint()
}
