package com.simobr.spotthechameleon.feature.home.state

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.simobr.spotthechameleon.core.data.content.ContentRepository
import com.simobr.spotthechameleon.core.data.crickets.CricketsRepository
import com.simobr.spotthechameleon.core.data.hide.HideSnapshot
import com.simobr.spotthechameleon.core.data.hide.StoredHideBook
import com.simobr.spotthechameleon.core.data.progress.Progress
import com.simobr.spotthechameleon.core.data.progress.ProgressRepository
import com.simobr.spotthechameleon.core.domain.content.SpeciesArt
import com.simobr.spotthechameleon.core.domain.content.SpeciesEntry
import com.simobr.spotthechameleon.core.domain.content.art
import com.simobr.spotthechameleon.core.domain.crickets.Mode
import com.simobr.spotthechameleon.core.domain.crickets.Purchase
import com.simobr.spotthechameleon.core.domain.fieldguide.FieldGuide
import com.simobr.spotthechameleon.core.domain.hide.HideRules
import com.simobr.spotthechameleon.core.domain.hide.TodaysHide
import com.simobr.spotthechameleon.core.haptics.Haptics
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.receiveAsFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import javax.inject.Inject

/** One 05 Field Guide thumbnail: a found species (newest first), or an empty slot when fewer are found. */
data class HomeThumb(val id: String?, val art: SpeciesArt?)

/**
 * 05 Home. [crickets] = the ledger SUM; [best] null before the first Hunt run; [equipped] the
 * species on the branch; [speedUnlocked] from the unlock_speed row; [hideDone] = a hide was
 * started today ([hideScore] its boards found so far).
 */
data class HomeUiState(
    val crickets: Int,
    val bestLevel: Int,
    val bestEye: Float?,
    val equipped: SpeciesArt?,
    val selected: Mode,
    val speedUnlocked: Boolean,
    val speedPrice: Int,
    val hideDay: Int,
    val hideBoards: Int,
    val hideDone: Boolean,
    val hideScore: Int,
    val guideFound: Int,
    val guideTotal: Int,
    val thumbs: List<HomeThumb>,
) {
    val hasBest: Boolean get() = bestLevel > 0
}

/** Where a 05 tap leads. */
sealed interface HomeEvent {
    data class Play(val mode: Mode) : HomeEvent
    data object Crickets : HomeEvent
    data class Locked(val mode: Mode) : HomeEvent
    data object Hide : HomeEvent
    data object Guide : HomeEvent
}

/**
 * 05 Home – the hub. Chips: Hunt and Speed only (locked → sheet 22; unlocked → selectable; see
 * LOGIC "Open"). A Speed unlock made while Home is alive (sheet 22 over it) selects Speed
 * (22 caption: "tap deducts and selects the chip on 05"). Caption 05: tick on every button press.
 */
@HiltViewModel
class HomeViewModel @Inject constructor(
    progress: ProgressRepository,
    crickets: CricketsRepository,
    hides: StoredHideBook,
    content: ContentRepository,
    private val haptics: Haptics,
) : ViewModel() {

    private val entries = content.species.species
    private val selected = MutableStateFlow(Mode.HUNT)
    private var knownModes: Set<Mode>? = null

    val uiState: StateFlow<HomeUiState?> = combine(progress.progress, crickets.balance, crickets.modes, hides.snapshot, selected) { p, balance, modes, hide, mode ->
        stateOf(p, balance, modes, hide, mode, entries)
    }.stateIn(viewModelScope, SharingStarted.Eagerly, null)

    private val _events = Channel<HomeEvent>(Channel.BUFFERED)
    val events: Flow<HomeEvent> = _events.receiveAsFlow()

    init {
        viewModelScope.launch {
            crickets.modes.collect { modes ->
                val before = knownModes
                if (before != null && Mode.SPEED !in before && Mode.SPEED in modes) selected.value = Mode.SPEED
                knownModes = modes
            }
        }
    }

    /** A chip: Hunt or an owned mode is selected; a locked one opens its sheet (22). */
    fun onChip(mode: Mode) {
        haptics.tick()
        val owned = mode == Mode.HUNT || uiState.value?.speedUnlocked == true
        if (owned) selected.value = mode else _events.trySend(HomeEvent.Locked(mode))
    }

    fun onStart() = send(HomeEvent.Play(selected.value))

    fun onCrickets() = send(HomeEvent.Crickets)

    fun onHide() = send(HomeEvent.Hide)

    fun onGuide() = send(HomeEvent.Guide)

    private fun send(event: HomeEvent) {
        haptics.tick()
        _events.trySend(event)
    }

    companion object {
        fun stateOf(p: Progress, balance: Int, modes: Set<Mode>, hide: HideSnapshot, selected: Mode, entries: List<SpeciesEntry>): HomeUiState {
            val speed = Mode.SPEED in modes
            val recent = FieldGuide.recent(entries, p.foundSpecies)
            val today = hide.record?.takeIf { HideRules.playedOn(it, hide.today) }
            return HomeUiState(
                crickets = balance,
                bestLevel = p.bestLevel,
                bestEye = p.bestEye,
                equipped = entries.firstOrNull { it.id == p.equipped }?.art() ?: entries.firstOrNull { it.id == Progress.DEFAULT_EQUIPPED }?.art(),
                selected = if (selected == Mode.SPEED && !speed) Mode.HUNT else selected,
                speedUnlocked = speed,
                speedPrice = Purchase.UNLOCK_SPEED.cost,
                hideDay = HideRules.dayNumber(hide.stats.firstDate, hide.today),
                hideBoards = TodaysHide.BOARDS,
                hideDone = today != null,
                hideScore = today?.found ?: 0,
                guideFound = FieldGuide.foundTotal(entries, p.foundSpecies),
                guideTotal = entries.size,
                thumbs = List(FieldGuide.HOME_THUMBS) { i -> recent.getOrNull(i)?.let { HomeThumb(it.id, it.art()) } ?: HomeThumb(null, null) },
            )
        }
    }
}
