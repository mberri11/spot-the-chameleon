package com.simobr.spotthechameleon.core.data.content

import com.simobr.spotthechameleon.core.domain.content.LevelsContent
import com.simobr.spotthechameleon.core.domain.content.SpeciesContent
import kotlinx.serialization.json.Json

/** Strict decoding of content/: an unknown key, a missing key or a wrong type is an error. */
object ContentJson {
    const val LEVELS_FILE = "levels.json"
    const val SPECIES_FILE = "species.json"

    val json: Json = Json {
        ignoreUnknownKeys = false
        isLenient = false
        coerceInputValues = false
        explicitNulls = true
    }

    fun levels(text: String): LevelsContent = json.decodeFromString(LevelsContent.serializer(), text)

    fun species(text: String): SpeciesContent = json.decodeFromString(SpeciesContent.serializer(), text)
}
