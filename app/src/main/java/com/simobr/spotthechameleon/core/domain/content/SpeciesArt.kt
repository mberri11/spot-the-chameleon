package com.simobr.spotthechameleon.core.domain.content

/** How a drawn species is painted: content/species.json colours and its drawing template. */
data class SpeciesArt(val body: String, val accent: String, val belly: String, val pattern: SpeciesPattern)

/** The art of a drawn species; a TODO_* slot (no colours) has none. */
fun SpeciesEntry.art(): SpeciesArt? = colors?.let { c ->
    SpeciesArt(c.body, c.accent, c.belly, SpeciesPattern.fromKey(pattern) ?: SpeciesPattern.NONE)
}

/** The art of species [id], or of the first drawn species when [id] is unknown or not drawn. */
fun SpeciesContent.artOf(id: String): SpeciesArt =
    species.firstOrNull { it.id == id }?.art() ?: requireNotNull(species.firstNotNullOfOrNull { it.art() })
