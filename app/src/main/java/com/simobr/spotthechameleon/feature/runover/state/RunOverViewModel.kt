package com.simobr.spotthechameleon.feature.runover.state

import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.simobr.spotthechameleon.core.ads.RewardedAds
import com.simobr.spotthechameleon.core.audio.AudioController
import com.simobr.spotthechameleon.core.audio.Sfx
import com.simobr.spotthechameleon.core.data.content.ContentRepository
import com.simobr.spotthechameleon.core.data.progress.ProgressRepository
import com.simobr.spotthechameleon.core.data.run.RunEnd
import com.simobr.spotthechameleon.core.data.run.RunOutcome
import com.simobr.spotthechameleon.core.data.run.SpeedEnd
import com.simobr.spotthechameleon.core.data.run.SpeedOutcome
import com.simobr.spotthechameleon.core.domain.speed.SpeedReducer
import com.simobr.spotthechameleon.core.domain.content.SpeciesArt
import com.simobr.spotthechameleon.core.domain.content.artOf
import com.simobr.spotthechameleon.core.domain.fieldguide.NewSpecies
import com.simobr.spotthechameleon.core.domain.fieldguide.newSpecies
import com.simobr.spotthechameleon.core.haptics.Haptics
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.receiveAsFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import javax.inject.Inject

/**
 * 13 / 14. [eye] and [bestEye] are ΔE×100 ("your eye"); [bestLevel] 0 = no best yet. The best line
 * shows the stored bests before this run: "Your best" on 13 (unchanged), "Previous best" on 14.
 */
data class RunOverUiState(
    val newBest: Boolean,
    val levelReached: Int,
    val levelsCleared: Int,
    val eye: Float?,
    val crickets: Int,
    val bestLevel: Int,
    val bestEye: Float?,
    val levelImproved: Boolean,
    val eyeImproved: Boolean,
    val secondChance: Boolean,
    val equipped: SpeciesArt,
    /** Sheet 15, once 13/14 has animated in; the next found species waits until this one closes. */
    val sheet: NewSpecies? = null,
    /** A Speed run (L11): Speed copy, its own best; no eye, no second chance, no species. */
    val speed: SpeedStats? = null,
)

/** 13 / 14 after Speed: "Found N in 60 s"; [best] = speedBest before this run (0 = none yet). */
data class SpeedStats(val found: Int, val seconds: Int, val best: Int)

/** A second chance paid out: back to the board. */
enum class RunOverExit { SECOND_CHANCE }

/**
 * 13 / 14 for the last [RunEnd.outcome]. Leaving the screen any way but Second chance declines it:
 * [RunEnd.decline] (in [onCleared]) writes the run's record if it is still pending.
 */
@HiltViewModel
class RunOverViewModel @Inject constructor(
    savedState: SavedStateHandle,
    private val runEnd: RunEnd,
    speedEnd: SpeedEnd,
    private val progress: ProgressRepository,
    content: ContentRepository,
    private val ads: RewardedAds,
    private val audio: AudioController,
    private val haptics: Haptics,
) : ViewModel() {

    /** Route.RunOver.speed (a typed route stores its fields by name). */
    private val isSpeed: Boolean = savedState.get<Boolean>(ARG_SPEED) ?: false
    private val speedOutcome: SpeedOutcome? = if (isSpeed) speedEnd.outcome.value else null
    private val outcome: RunOutcome? = if (isSpeed) null else runEnd.outcome.value
    private val species = content.species
    private val queue = ArrayDeque(outcome?.newSpecies.orEmpty())
    private val sheet = MutableStateFlow<NewSpecies?>(null)
    private var entered = false
    private var introDone = false
    private var cricketsPlayed = false

    private val _exits = Channel<RunOverExit>(Channel.BUFFERED)
    val exits: Flow<RunOverExit> = _exits.receiveAsFlow()

    /** False when there is no run to show (e.g. the process was recreated on 13): go Home. */
    val hasRun: Boolean = outcome != null || speedOutcome != null

    /** Null until Progress (the equipped species) has loaded. */
    val uiState: StateFlow<RunOverUiState?> = combine(
        progress.progress.map { it.equipped }.distinctUntilChanged(),
        sheet,
    ) { equipped, open ->
        val art = species.artOf(equipped)
        outcome?.let { toUi(it, art, open) } ?: speedOutcome?.let { toUi(it, art) }
    }
        .stateIn(viewModelScope, SharingStarted.Eagerly, null)

    /** 13: long soft buzz + descending sting; 14: success pattern + rising fanfare. Once. */
    fun onEntered() {
        val newBest = outcome?.improved?.any ?: speedOutcome?.newBest ?: return
        if (entered) return
        entered = true
        RunOverFeedback.entered(newBest, audio, haptics)
    }

    /** 13/14 has animated in: sheet 15 may show (never mid-board, never before this). */
    fun onIntroDone() {
        introDone = true
        showNext()
    }

    /** The crickets stat finished counting: the crickets sound, once. */
    fun onCricketsCounted() {
        val crickets = outcome?.crickets ?: speedOutcome?.crickets ?: 0
        if (crickets <= 0 || cricketsPlayed) return
        cricketsPlayed = true
        RunOverFeedback.crickets(audio, haptics)
    }

    /** Later, back, scrim or drag down: the species stays found. */
    fun onSheetLater() = closeSheet()

    /** Equip: the equipped species, then dismiss. */
    fun onSheetEquip() {
        val id = sheet.value?.id ?: return
        viewModelScope.launch { progress.update { it.copy(equipped = id) } }
        closeSheet()
    }

    /** Second chance: the rewarded ad (P12), then the same level with 1 life. Hidden until loaded. */
    fun onSecondChance() {
        if (outcome?.secondChance != true) return
        viewModelScope.launch {
            if (ads.show()) {
                runEnd.takeSecondChance()
                _exits.send(RunOverExit.SECOND_CHANCE)
            }
        }
    }

    override fun onCleared() {
        if (outcome != null) runEnd.decline()
    }

    private fun closeSheet() {
        sheet.value = null
        showNext()
    }

    private fun showNext() {
        if (!introDone || sheet.value != null) return
        val id = queue.removeFirstOrNull() ?: return
        val next = species.newSpecies(id) ?: return showNext()
        sheet.update { next }
        RunOverFeedback.sheet(audio, haptics)
    }

    private fun toUi(o: RunOutcome, equipped: SpeciesArt, open: NewSpecies?) = RunOverUiState(
        newBest = o.improved.any,
        levelReached = o.result.levelReached,
        levelsCleared = o.result.levelsCleared,
        eye = o.result.eye,
        crickets = o.crickets,
        bestLevel = o.before.level,
        bestEye = o.before.eye,
        levelImproved = o.improved.level,
        eyeImproved = o.improved.eye,
        secondChance = o.secondChance,
        equipped = equipped,
        sheet = open,
    )

    private fun toUi(o: SpeedOutcome, equipped: SpeciesArt) = RunOverUiState(
        newBest = o.newBest,
        levelReached = o.found + 1,
        levelsCleared = o.found,
        eye = null,
        crickets = o.crickets,
        bestLevel = 0,
        bestEye = null,
        levelImproved = o.newBest,
        eyeImproved = false,
        secondChance = false,
        equipped = equipped,
        speed = SpeedStats(o.found, SpeedReducer.TOTAL_SECONDS, o.before),
    )

    companion object {
        /** The field name of Route.RunOver.speed: its saved-state key. */
        const val ARG_SPEED = "speed"
    }
}

/** docs/SOUND.md + captions 13 / 14 / 15: each sound and its haptic from one place. */
object RunOverFeedback {
    /** 13: long soft buzz + descending sting; 14: success pattern + rising fanfare. */
    fun entered(newBest: Boolean, audio: AudioController, haptics: Haptics) {
        if (newBest) {
            audio.play(Sfx.FANFARE)
            haptics.success()
        } else {
            audio.play(Sfx.STING_DOWN)
            haptics.longBuzz()
        }
    }

    /** 13/14 crickets stat counted up: sfx_cricket + double tick (docs/SOUND.md: crickets received). */
    fun crickets(audio: AudioController, haptics: Haptics) {
        audio.play(Sfx.CRICKET)
        haptics.doubleTick()
    }

    /** 15: bright chime + double tick. */
    fun sheet(audio: AudioController, haptics: Haptics) {
        audio.play(Sfx.CHIME)
        haptics.doubleTick()
    }
}
