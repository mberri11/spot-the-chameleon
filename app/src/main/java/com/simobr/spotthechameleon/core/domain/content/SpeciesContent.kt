package com.simobr.spotthechameleon.core.domain.content

import kotlinx.serialization.Serializable

/** content/species.json, field for field (strict decoding). */
@Serializable
data class SpeciesContent(
    val version: Int,
    val rule: String,
    val species: List<SpeciesEntry>,
)

/** One Field Guide slot: a drawn species (content version 3 fills all 24; every field required). */
@Serializable
data class SpeciesEntry(
    val id: String,
    val name: String,
    val latin: String,
    val range: String,
    val size: String,
    val unlock: SpeciesUnlock,
    val colors: SpeciesColors,
    val pattern: String,
    /** The art panel tint behind this species (15, 19, 20, Home), "#RRGGBB". */
    val tint: String,
    val factsChecked: Boolean,
)

/** by = "hunt" (level reached) or "hide" (Today's Hides finished). */
@Serializable
data class SpeciesUnlock(val by: String, val at: Int)

@Serializable
data class SpeciesColors(val body: String, val accent: String, val belly: String)

/** content/species.json "pattern". */
enum class SpeciesPattern(val key: String) {
    BANDS("bands"),
    SPOTS("spots"),
    SPECKLE("speckle"),
    NONE("none"),
    ;

    companion object {
        fun fromKey(key: String?): SpeciesPattern? = entries.firstOrNull { it.key == key }
    }
}
