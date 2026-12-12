package com.simobr.spotthechameleon.feature.play.state

import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.simobr.spotthechameleon.core.audio.AudioController
import com.simobr.spotthechameleon.core.audio.Sfx
import com.simobr.spotthechameleon.core.data.content.ContentRepository
import com.simobr.spotthechameleon.core.data.crickets.CricketsRepository
import com.simobr.spotthechameleon.core.data.progress.ProgressRepository
import com.simobr.spotthechameleon.core.data.progress.Progress
import com.simobr.spotthechameleon.core.data.run.RunEnd
import com.simobr.spotthechameleon.core.data.run.RunSeeds
import com.simobr.spotthechameleon.core.data.settings.LoadedSettings
import com.simobr.spotthechameleon.core.domain.board.BoardGenerator
import com.simobr.spotthechameleon.core.domain.content.SpeciesArt
import com.simobr.spotthechameleon.core.domain.content.artOf
import com.simobr.spotthechameleon.core.domain.crickets.Purchase
import com.simobr.spotthechameleon.core.domain.level.LevelTable
import com.simobr.spotthechameleon.core.domain.run.RunReducer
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

data class PlayUiState(
    val play: PlayState,
    val crickets: Int,
    val squintCost: Int,
    /** The equipped chameleon (L10 "equipped"). */
    val equipped: SpeciesArt,
)

/** Where the play screen goes next. */
sealed interface PlayExit {
    /** 13, or 14 when [newBest]; the run end is already in [RunEnd]. */
    data class RunOver(val newBest: Boolean) : PlayExit

    /** Squint with too few crickets: sheet 21 (the board is paused and covered). */
    data object Crickets : PlayExit
}

/**
 * 06–12. One Hunt run ([PlaySession]) wired to the crickets ledger, the equipped species, sound
 * and haptics. Start level and seed come from the saved-state keys [ARG_LEVEL] / [ARG_SEED]
 * (the debug play lab sets them; a normal run starts at level 1 with a fresh seed).
 */
@HiltViewModel
class PlayViewModel @Inject constructor(
    savedState: SavedStateHandle,
    reducer: RunReducer,
    generator: BoardGenerator,
    levels: LevelTable,
    seeds: RunSeeds,
    private val crickets: CricketsRepository,
    progress: ProgressRepository,
    content: ContentRepository,
    private val audio: AudioController,
    private val haptics: Haptics,
    private val runEnd: RunEnd,
    settings: LoadedSettings,
) : ViewModel() {

    private val session = PlaySession(
        reducer = reducer,
        generator = generator,
        levels = levels,
        runSeed = savedState.get<Long>(ARG_SEED) ?: seeds.next(),
        startLevel = savedState.get<Int>(ARG_LEVEL)?.coerceAtLeast(RunReducer.FIRST_LEVEL) ?: RunReducer.FIRST_LEVEL,
        scope = viewModelScope,
        spendSquint = { crickets.spend(Purchase.SQUINT) },
        feedback = ::feedback,
        cvdFriendly = settings::cvdFriendly,
    )

    private val species = content.species

    private val equipped: Flow<SpeciesArt> = progress.progress
        .map { it.equipped }
        .distinctUntilChanged()
        .map(species::artOf)

    val uiState: StateFlow<PlayUiState> = combine(session.state, crickets.balance, equipped) { play, balance, art ->
        PlayUiState(play, balance, Purchase.SQUINT.cost, art)
    }.stateIn(viewModelScope, SharingStarted.Eagerly, initial())

    /** Time left in ms, every frame while playing: read it in the draw phase. */
    val remainingMs: StateFlow<Long> = session.remainingMs

    /** False in the debug play lab: its runs (any level, fixed seed) never reach Progress or the ledger. */
    private val record = savedState.get<Boolean>(ARG_RECORD) ?: true

    private val _exits = Channel<PlayExit>(Channel.BUFFERED)
    val exits: Flow<PlayExit> = _exits.receiveAsFlow()

    init {
        viewModelScope.launch {
            session.events.collect { event ->
                when (event) {
                    // The run end (species, Second chance, the record) before 13/14 shows.
                    PlayEvent.RUN_OVER -> session.result()?.let { result ->
                        _exits.send(PlayExit.RunOver(record && runEnd.over(result).improved.any))
                    }
                    PlayEvent.OPEN_CRICKETS -> _exits.send(PlayExit.Crickets)
                }
            }
        }
        // Second chance paid out on 13/14 (this board is under it): same level, 1 life.
        viewModelScope.launch { runEnd.secondChance.collect { session.onSecondChance() } }
    }

    fun onDealt() = session.onDealt()

    fun onFrame(deltaNanos: Long) = session.onFrame(deltaNanos)

    fun onTileDown(index: Int) = session.onTileDown(index)

    fun onBack() = session.onBack()

    fun onPause() = session.onPause()

    fun onResume() = session.onResume()

    fun onKeep() = session.onKeep()

    fun onLeave() = session.onLeave()

    fun onSquint() = session.onSquint()

    private fun initial(): PlayUiState = PlayUiState(
        session.state.value,
        crickets = 0,
        squintCost = Purchase.SQUINT.cost,
        equipped = species.artOf(Progress.DEFAULT_EQUIPPED),
    )

    private fun feedback(event: PlayFeedback) = PlayFeedbackPlayer.play(event, audio, haptics)

    companion object {
        const val ARG_LEVEL = "level"
        const val ARG_SEED = "seed"
        const val ARG_RECORD = "record"
    }
}

/** docs/SOUND.md + captions 06–12 (and 17, "as 06–10"): the sound and the haptic of one event, from this one place. */
object PlayFeedbackPlayer {
    fun play(event: PlayFeedback, audio: AudioController, haptics: Haptics) {
        when (event) {
            PlayFeedback.DEAL -> audio.play(Sfx.WHOOSH)
            PlayFeedback.FOUND -> {
                audio.play(Sfx.POP_TONGUE)
                haptics.doubleTick()
            }
            PlayFeedback.WRONG -> {
                audio.play(Sfx.THUD_SOFT)
                haptics.heavy()
            }
            PlayFeedback.TICK -> {
                audio.play(Sfx.TICK)
                haptics.tick()
            }
            PlayFeedback.TICK_HIGH -> {
                audio.play(Sfx.TICK_HIGH)
                haptics.tick()
            }
            PlayFeedback.SQUINT -> {
                audio.play(Sfx.SQUINT)
                haptics.tick()
            }
        }
    }
}
