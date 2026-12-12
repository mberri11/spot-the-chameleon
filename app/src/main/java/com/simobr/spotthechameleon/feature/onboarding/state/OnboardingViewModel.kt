package com.simobr.spotthechameleon.feature.onboarding.state

import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.simobr.spotthechameleon.core.audio.AudioController
import com.simobr.spotthechameleon.core.audio.Sfx
import com.simobr.spotthechameleon.core.data.content.ContentRepository
import com.simobr.spotthechameleon.core.data.progress.Progress
import com.simobr.spotthechameleon.core.data.progress.ProgressRepository
import com.simobr.spotthechameleon.core.data.settings.LoadedSettings
import com.simobr.spotthechameleon.core.domain.board.Board
import com.simobr.spotthechameleon.core.domain.content.SpeciesArt
import com.simobr.spotthechameleon.core.domain.content.artOf
import com.simobr.spotthechameleon.core.domain.level.LevelTable
import com.simobr.spotthechameleon.core.domain.time.Clock
import com.simobr.spotthechameleon.core.domain.tutorial.TutorialBoard
import com.simobr.spotthechameleon.core.haptics.Haptics
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.receiveAsFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import javax.inject.Inject

/**
 * 01. [board] is the tutorial board for [layout]; [boardKey] changes with every deal (pop-in).
 * [wrongIndex] / [wrongSerial]: the last wrong tap (shake). [playing]: tiles are in, taps count.
 */
data class OnboardingUiState(
    val layout: Int,
    val board: Board,
    val habitat: String,
    val boardKey: Int,
    val dealing: Boolean,
    val playing: Boolean,
    val wrongIndex: Int?,
    val wrongSerial: Int,
    val equipped: SpeciesArt,
)

/** Where 01 leads: 02 with this layout and the time the chameleon hid, or done (Skip). */
sealed interface OnboardingExit {
    data class Tutorial(val layout: Int, val hidMs: Long) : OnboardingExit

    data object Done : OnboardingExit
}

/**
 * 01 Onboarding – find it. No timer, no lives (caption). The hid time runs from the moment the
 * tiles are in to the tap (or "Show me"). The board never touches Room: no run, no crickets, no
 * species, no Today's Hide; no ads. After 02 is shown, 01 deals the same board with a new layout,
 * so 02's Back finds it there ("same board, new layout").
 */
@HiltViewModel
class OnboardingViewModel @Inject constructor(
    private val savedState: SavedStateHandle,
    private val tutorial: TutorialBoard,
    levels: LevelTable,
    private val settings: LoadedSettings,
    private val clock: Clock,
    progress: ProgressRepository,
    content: ContentRepository,
    private val audio: AudioController,
    private val haptics: Haptics,
) : ViewModel() {

    private val habitat = levels.spec(TutorialBoard.LEVEL).habitat.name
    private val species = content.species

    private val board = MutableStateFlow(deal(savedState.get<Int>(KEY_LAYOUT) ?: 0, key = 0))

    val uiState: StateFlow<OnboardingUiState> = combine(board, progress.progress.map { species.artOf(it.equipped) }) { b, art ->
        b.copy(equipped = art)
    }.stateIn(viewModelScope, SharingStarted.Eagerly, board.value)

    private val _exits = Channel<OnboardingExit>(Channel.BUFFERED)
    val exits: Flow<OnboardingExit> = _exits.receiveAsFlow()

    private var shownAtMs: Long? = null
    private var leftFor02 = false

    /** The pop-in finished: the board is in play and the hid time starts. */
    fun onDealt() {
        if (board.value.playing || leftFor02) return
        shownAtMs = clock.nowMs()
        board.update { it.copy(dealing = false, playing = true) }
    }

    fun onTileDown(index: Int) {
        val s = board.value
        if (!s.playing) return
        if (index == s.board.oddIndex) {
            goTo02()
        } else {
            board.update { it.copy(wrongIndex = index, wrongSerial = it.wrongSerial + 1) }
            audio.play(Sfx.THUD_SOFT)
            haptics.heavy()
        }
    }

    /** "Show me": the reveal plays on 02, with the time so far. */
    fun onShowMe() {
        if (leftFor02) return
        goTo02()
    }

    fun onSkip() {
        viewModelScope.launch { _exits.send(OnboardingExit.Done) }
    }

    /**
     * 01 left the screen. After going to 02 the next layout is dealt now, while 01 is not shown,
     * so Back (and its predictive preview) finds the new layout.
     */
    fun onHidden() {
        if (!leftFor02) return
        leftFor02 = false
        val next = board.value.layout + 1
        savedState[KEY_LAYOUT] = next
        board.value = deal(next, key = board.value.boardKey + 1)
    }

    private fun goTo02() {
        val s = board.value
        val hid = shownAtMs?.let { (clock.nowMs() - it).coerceAtLeast(0) } ?: 0L
        leftFor02 = true
        shownAtMs = null
        board.update { it.copy(playing = false) }
        viewModelScope.launch { _exits.send(OnboardingExit.Tutorial(s.layout, hid)) }
    }

    private fun deal(layout: Int, key: Int) = OnboardingUiState(
        layout = layout,
        board = tutorial.board(layout, settings.cvdFriendly()),
        habitat = habitat,
        boardKey = key,
        dealing = true,
        playing = false,
        wrongIndex = null,
        wrongSerial = 0,
        equipped = species.artOf(Progress.DEFAULT_EQUIPPED),
    )

    companion object {
        const val KEY_LAYOUT = "onboardingLayout"
    }
}
