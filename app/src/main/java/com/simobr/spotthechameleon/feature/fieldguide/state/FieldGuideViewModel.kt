package com.simobr.spotthechameleon.feature.fieldguide.state

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.simobr.spotthechameleon.core.data.content.ContentRepository
import com.simobr.spotthechameleon.core.data.progress.ProgressRepository
import com.simobr.spotthechameleon.core.domain.fieldguide.FieldGuide
import com.simobr.spotthechameleon.core.domain.fieldguide.GuideCell
import com.simobr.spotthechameleon.core.domain.fieldguide.GuideCondition
import com.simobr.spotthechameleon.core.domain.fieldguide.GuideTab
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
import javax.inject.Inject

/** 19: [found] of [total] slots, per-tab counts, the cells of the selected [tab]. */
data class FieldGuideUiState(
    val found: Int,
    val total: Int,
    val tab: GuideTab,
    val huntFound: Int,
    val huntSlots: Int,
    val hideFound: Int,
    val hideSlots: Int,
    val huntCells: List<GuideCell>,
    val hideCells: List<GuideCell>,
) {
    fun cellsOf(tab: GuideTab): List<GuideCell> = if (tab == GuideTab.HUNT) huntCells else hideCells
}

/** What 19 does after a cell tap. */
sealed interface FieldGuideEvent {
    /** A found species: 20. */
    data class Open(val id: String) : FieldGuideEvent

    /** Not found yet (a TODO slot too): the snackbar with its condition, no detail page. */
    data class Locked(val condition: GuideCondition) : FieldGuideEvent
}

/** 19 Field Guide: the 24 slots, Hunt / Today's Hide filter chips, a tick on every cell tap. */
@HiltViewModel
class FieldGuideViewModel @Inject constructor(
    progress: ProgressRepository,
    content: ContentRepository,
    private val haptics: Haptics,
) : ViewModel() {

    private val entries = content.species.species
    private val tab = MutableStateFlow(GuideTab.HUNT)

    val uiState: StateFlow<FieldGuideUiState?> = combine(progress.progress, tab) { p, t ->
        FieldGuideUiState(
            found = FieldGuide.foundIn(entries, p.foundSpecies, GuideTab.HUNT) + FieldGuide.foundIn(entries, p.foundSpecies, GuideTab.HIDE),
            total = entries.size,
            tab = t,
            huntFound = FieldGuide.foundIn(entries, p.foundSpecies, GuideTab.HUNT),
            huntSlots = FieldGuide.slotsIn(entries, GuideTab.HUNT),
            hideFound = FieldGuide.foundIn(entries, p.foundSpecies, GuideTab.HIDE),
            hideSlots = FieldGuide.slotsIn(entries, GuideTab.HIDE),
            huntCells = FieldGuide.cells(entries, p.foundSpecies, p.equipped, p.dailyTotal, GuideTab.HUNT),
            hideCells = FieldGuide.cells(entries, p.foundSpecies, p.equipped, p.dailyTotal, GuideTab.HIDE),
        )
    }.stateIn(viewModelScope, SharingStarted.Eagerly, null)

    private val _events = Channel<FieldGuideEvent>(Channel.BUFFERED)
    val events: Flow<FieldGuideEvent> = _events.receiveAsFlow()

    fun onTab(next: GuideTab) {
        tab.value = next
    }

    /** Caption 19: tick on cell tap; a found cell opens 20, any other shows its condition. */
    fun onCell(cell: GuideCell) {
        haptics.tick()
        _events.trySend(if (cell.found) FieldGuideEvent.Open(cell.id) else FieldGuideEvent.Locked(cell.condition))
    }
}
