package com.simobr.spotthechameleon.core.domain.content

/**
 * How a species is painted: content/species.json colours, its drawing template and the tint of
 * the panel behind it (null = the unfound tint, for art not from content).
 */
data class SpeciesArt(
    val body: String,
    val accent: String,
    val belly: String,
    val pattern: SpeciesPattern,
    val tint: String? = null,
)

/** The art of this species. */
fun SpeciesEntry.art(): SpeciesArt =
    SpeciesArt(colors.body, colors.accent, colors.belly, SpeciesPattern.fromKey(pattern) ?: SpeciesPattern.NONE, tint)

/** The art of species [id], or of the first species when [id] is unknown. */
fun SpeciesContent.artOf(id: String): SpeciesArt = (species.firstOrNull { it.id == id } ?: species.first()).art()
