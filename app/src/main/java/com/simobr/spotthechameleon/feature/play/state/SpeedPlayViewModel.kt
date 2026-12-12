package com.simobr.spotthechameleon.feature.play.state

import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.simobr.spotthechameleon.core.audio.AudioController
import com.simobr.spotthechameleon.core.data.content.ContentRepository
import com.simobr.spotthechameleon.core.data.crickets.CricketsRepository
import com.simobr.spotthechameleon.core.data.progress.Progress
import com.simobr.spotthechameleon.core.data.progress.ProgressRepository
import com.simobr.spotthechameleon.core.data.run.RunSeeds
import com.simobr.spotthechameleon.core.data.run.SpeedEnd
import com.simobr.spotthechameleon.core.data.settings.LoadedSettings
import com.simobr.spotthechameleon.core.domain.board.BoardGenerator
import com.simobr.spotthechameleon.core.domain.content.artOf
import com.simobr.spotthechameleon.core.domain.crickets.Purchase
import com.simobr.spotthechameleon.core.domain.level.LevelTable
import com.simobr.spotthechameleon.core.domain.speed.SpeedReducer
import com.simobr.spotthechameleon.core.haptics.Haptics
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.receiveAsFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import javax.inject.Inject

/**
 * Speed (L11) in the play screen. The run seed comes from here: [ARG_SEED] when set (tests, the
 * debug lab), else a fresh one. At the end the record (speedBest + "speed" crickets) is written
 * once by [SpeedEnd], then 13 / 14.
 */
@HiltViewModel
class SpeedPlayViewModel @Inject constructor(
    savedState: SavedStateHandle,
    generator: BoardGenerator,
    levels: LevelTable,
    seeds: RunSeeds,
    crickets: CricketsRepository,
    progress: ProgressRepository,
    content: ContentRepository,
    private val audio: AudioController,
    private val haptics: Haptics,
    private val speedEnd: SpeedEnd,
    settings: LoadedSettings,
) : ViewModel() {

    private val session = SpeedSession(
        reducer = SpeedReducer(),
        generator = generator,
        levels = levels,
        runSeed = savedState.get<Long>(ARG_SEED) ?: seeds.next(),
        scope = viewModelScope,
        cvdFriendly = settings::cvdFriendly,
        feedback = { PlayFeedbackPlayer.play(it, audio, haptics) },
    )

    private val species = content.species

    val uiState: StateFlow<PlayUiState> = combine(
        session.state,
        crickets.balance,
        progress.progress.map { it.equipped }.distinctUntilChanged(),
    ) { play, balance, equipped -> PlayUiState(play, balance, Purchase.SQUINT.cost, species.artOf(equipped)) }
        .stateIn(
            viewModelScope,
            SharingStarted.Eagerly,
            PlayUiState(session.state.value, 0, Purchase.SQUINT.cost, species.artOf(Progress.DEFAULT_EQUIPPED)),
        )

    /** The run clock in ms, every frame while playing: read it in the draw phase. */
    val remainingMs: StateFlow<Long> = session.remainingMs

    private val _exits = Channel<PlayExit>(Channel.BUFFERED)
    val exits: Flow<PlayExit> = _exits.receiveAsFlow()

    init {
        viewModelScope.launch {
            session.events.collect { event ->
                if (event == PlayEvent.RUN_OVER) _exits.send(PlayExit.RunOver(speedEnd.over(session.found).newBest))
            }
        }
    }

    fun onDealt() = session.onDealt()

    fun onFrame(deltaNanos: Long) = session.onFrame(deltaNanos)

    fun onTileDown(index: Int) = session.onTileDown(index)

    fun onBack() = session.onBack()

    fun onPause() = session.onPause()

    fun onResume() = session.onResume()

    fun onKeep() = session.onKeep()

    fun onLeave() = session.onLeave()

    companion object {
        const val ARG_SEED = "seed"
    }
}
