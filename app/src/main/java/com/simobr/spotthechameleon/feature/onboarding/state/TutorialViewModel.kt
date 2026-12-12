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
import com.simobr.spotthechameleon.core.domain.tutorial.TutorialBoard
import com.simobr.spotthechameleon.core.haptics.Haptics
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.receiveAsFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import java.math.BigDecimal
import javax.inject.Inject

/** One 02 swatch pair: Hunt [level] and its blend as content/levels.json gives it ("5.5"). */
data class TutorialPair(val level: Int, val blend: String)

/** 02: the 01 board revealed, the hid time in seconds, the three pairs. */
data class TutorialUiState(
    val board: Board,
    val habitat: String,
    val hidSeconds: Double,
    val pairs: List<TutorialPair>,
    val equipped: SpeciesArt,
)

/**
 * 02 Tutorial – reveal, it gets harder. Shows the board 01 had ([ARG_LAYOUT]) revealed, and the
 * time it hid ([ARG_HID_MS]). Pop + tongue flick and a double tick as the reveal starts (once,
 * not again after a configuration change). Writes nothing; Next / Skip finish onboarding (host).
 */
@HiltViewModel
class TutorialViewModel @Inject constructor(
    savedState: SavedStateHandle,
    tutorial: TutorialBoard,
    levels: LevelTable,
    settings: LoadedSettings,
    progress: ProgressRepository,
    content: ContentRepository,
    audio: AudioController,
    haptics: Haptics,
) : ViewModel() {

    private val species = content.species

    private val initial = TutorialUiState(
        board = tutorial.board(savedState.get<Int>(ARG_LAYOUT) ?: 0, settings.cvdFriendly()),
        habitat = levels.spec(TutorialBoard.LEVEL).habitat.name,
        hidSeconds = (savedState.get<Long>(ARG_HID_MS) ?: 0L) / MS_PER_SECOND,
        pairs = PAIR_LEVELS.map { TutorialPair(it, blendText(levels.spec(it).blend)) },
        equipped = species.artOf(Progress.DEFAULT_EQUIPPED),
    )

    val uiState: StateFlow<TutorialUiState> = progress.progress
        .map { initial.copy(equipped = species.artOf(it.equipped)) }
        .stateIn(viewModelScope, SharingStarted.Eagerly, initial)

    private val _done = Channel<Unit>(Channel.BUFFERED)
    val done: Flow<Unit> = _done.receiveAsFlow()

    init {
        audio.play(Sfx.POP_TONGUE)
        haptics.doubleTick()
    }

    /** Next or Skip. */
    fun onDone() {
        viewModelScope.launch { _done.send(Unit) }
    }

    companion object {
        /** Route.Tutorial argument names. */
        const val ARG_LAYOUT = "layout"
        const val ARG_HID_MS = "hidMs"

        /** Caption 02: "real base/chameleon pairs for levels 1, 12 and 22" (LOGIC L4). */
        val PAIR_LEVELS = listOf(1, 12, 22)

        private const val MS_PER_SECOND = 1000.0

        /** 24.0 → "24", 5.5 → "5.5": the blend as written in the level table. */
        fun blendText(blend: Double): String = BigDecimal(blend.toString()).stripTrailingZeros().toPlainString()
    }
}
