package com.simobr.spotthechameleon.feature.fieldguide.state

import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.simobr.spotthechameleon.core.data.content.ContentRepository
import com.simobr.spotthechameleon.core.data.progress.ProgressRepository
import com.simobr.spotthechameleon.core.domain.content.SpeciesArt
import com.simobr.spotthechameleon.core.domain.content.art
import com.simobr.spotthechameleon.core.domain.fieldguide.FieldGuide
import com.simobr.spotthechameleon.core.domain.fieldguide.SpeciesUnlocks
import com.simobr.spotthechameleon.core.haptics.Haptics
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import javax.inject.Inject

/** 20: the content text as is (name, latin, range, size) and how it was found. */
data class SpeciesDetailUiState(
    val id: String,
    val name: String,
    val latin: String,
    val range: String,
    val size: String,
    val art: SpeciesArt,
    val byHides: Boolean,
    val at: Int,
    val equipped: Boolean,
)

/**
 * 20 Species detail for the route's species. Only a found, drawn species has a page
 * ([FieldGuide.canOpen]); for any other id (a TODO slot, not found yet) [uiState] holds null and
 * the screen goes back. Equip sets the equipped species (tick).
 */
@HiltViewModel
class SpeciesDetailViewModel @Inject constructor(
    savedState: SavedStateHandle,
    content: ContentRepository,
    private val progress: ProgressRepository,
    private val haptics: Haptics,
) : ViewModel() {

    private val id: String = savedState.get<String>(ARG_SPECIES).orEmpty()
    private val entries = content.species.species

    /** Absent = still loading; Present(null) = no page for this id. */
    val uiState: StateFlow<Loaded?> = progress.progress.map { p ->
        val entry = entries.firstOrNull { it.id == id }
        val art = entry?.art()
        Loaded(
            if (entry == null || art == null || !FieldGuide.canOpen(entries, p.foundSpecies, id)) {
                null
            } else {
                SpeciesDetailUiState(
                    id = id,
                    name = entry.name.orEmpty(),
                    latin = entry.latin.orEmpty(),
                    range = entry.range.orEmpty(),
                    size = entry.size.orEmpty(),
                    art = art,
                    byHides = entry.unlock.by == SpeciesUnlocks.BY_HIDE,
                    at = entry.unlock.at,
                    equipped = p.equipped == id,
                )
            },
        )
    }.stateIn(viewModelScope, SharingStarted.Eagerly, null)

    /** Caption 20: tick on Equip. */
    fun onEquip() {
        val s = uiState.value?.species ?: return
        if (s.equipped) return
        haptics.tick()
        viewModelScope.launch { progress.update { it.copy(equipped = s.id) } }
    }

    data class Loaded(val species: SpeciesDetailUiState?)

    companion object {
        /** The field name of Route.SpeciesDetail.speciesId: its saved-state key. */
        const val ARG_SPECIES = "speciesId"
    }
}
