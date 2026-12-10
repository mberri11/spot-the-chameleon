package com.simobr.spotthechameleon.feature.play.state

import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.simobr.spotthechameleon.core.audio.AudioController
import com.simobr.spotthechameleon.core.audio.Sfx
import com.simobr.spotthechameleon.core.data.content.ContentRepository
import com.simobr.spotthechameleon.core.data.crickets.CricketsRepository
import com.simobr.spotthechameleon.core.data.progress.ProgressRepository
import com.simobr.spotthechameleon.core.data.run.RunSeeds
import com.simobr.spotthechameleon.core.domain.board.BoardGenerator
import com.simobr.spotthechameleon.core.domain.content.SpeciesPattern
import com.simobr.spotthechameleon.core.domain.crickets.Purchase
import com.simobr.spotthechameleon.core.domain.level.LevelTable
import com.simobr.spotthechameleon.core.domain.run.RunReducer
import com.simobr.spotthechameleon.core.haptics.Haptics
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import javax.inject.Inject

/** The equipped chameleon (L10 "equipped", content/species.json colours and pattern). */
data class Equipped(val body: String, val accent: String, val belly: String, val pattern: SpeciesPattern)

data class PlayUiState(
    val play: PlayState,
    val crickets: Int,
    val squintCost: Int,
    val equipped: Equipped,
)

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
    )

    private val species = content.species.species.filter { it.colors != null }

    private val equipped: Flow<Equipped> = progress.progress
        .map { it.equipped }
        .distinctUntilChanged()
        .map { id ->
            val entry = species.firstOrNull { it.id == id } ?: species.first()
            val c = requireNotNull(entry.colors)
            Equipped(c.body, c.accent, c.belly, SpeciesPattern.fromKey(entry.pattern) ?: SpeciesPattern.NONE)
        }

    val uiState: StateFlow<PlayUiState> = combine(session.state, crickets.balance, equipped) { play, balance, art ->
        PlayUiState(play, balance, Purchase.SQUINT.cost, art)
    }.stateIn(viewModelScope, SharingStarted.Eagerly, initial())

    /** Time left in ms, every frame while playing: read it in the draw phase. */
    val remainingMs: StateFlow<Long> = session.remainingMs

    val events: Flow<PlayEvent> = session.events

    fun onDealt() = session.onDealt()

    fun onFrame(deltaNanos: Long) = session.onFrame(deltaNanos)

    fun onTileDown(index: Int) = session.onTileDown(index)

    fun onBack() = session.onBack()

    fun onPause() = session.onPause()

    fun onResume() = session.onResume()

    fun onKeep() = session.onKeep()

    fun onLeave() = session.onLeave()

    fun onSquint() = session.onSquint()

    private fun initial(): PlayUiState {
        val first = species.first()
        val c = requireNotNull(first.colors)
        return PlayUiState(
            session.state.value,
            crickets = 0,
            squintCost = Purchase.SQUINT.cost,
            equipped = Equipped(c.body, c.accent, c.belly, SpeciesPattern.fromKey(first.pattern) ?: SpeciesPattern.NONE),
        )
    }

    /** docs/SOUND.md + captions: the sound and the haptic of one event, from this one place. */
    private fun feedback(event: PlayFeedback) {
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

    companion object {
        const val ARG_LEVEL = "level"
        const val ARG_SEED = "seed"
    }
}
