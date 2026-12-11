package com.simobr.spotthechameleon.core.domain.fieldguide

import com.simobr.spotthechameleon.core.domain.content.SpeciesArt
import com.simobr.spotthechameleon.core.domain.content.SpeciesContent
import com.simobr.spotthechameleon.core.domain.content.SpeciesEntry
import com.simobr.spotthechameleon.core.domain.content.art

/** What sheet 15 shows for one found species. [byHides] = a Today's Hide species (else Hunt level). */
data class NewSpecies(
    val id: String,
    val name: String,
    val latin: String,
    val art: SpeciesArt,
    val byHides: Boolean,
    val at: Int,
)

/** Sheet 15 for this entry; null for a slot with no art (TODO slots are never found). */
fun SpeciesEntry.newSpecies(): NewSpecies? = art()?.let { art ->
    NewSpecies(id, name.orEmpty(), latin.orEmpty(), art, unlock.by == SpeciesUnlocks.BY_HIDE, unlock.at)
}

fun SpeciesContent.newSpecies(id: String): NewSpecies? = species.firstOrNull { it.id == id }?.newSpecies()
