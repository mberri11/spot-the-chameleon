package com.simobr.spotthechameleon.core.domain.content

import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

/** content/levels.json, field for field (strict decoding: every key is modelled). */
@Serializable
data class LevelsContent(
    val version: Int,
    val beyondLast: BeyondLastContent,
    val channelScale: Map<String, Double>,
    val channelScaleNote: String,
    val habitats: Map<String, HabitatContent>,
    val verifyTolerance: Double,
    val levels: List<LevelRowContent>,
)

/** The rule for every level past the last row of the table (LOGIC L1 "Beyond 35"). */
@Serializable
data class BeyondLastContent(
    val grid: Int,
    val blend: Double,
    val timeS: Int,
    val channels: String,
    val habitat: String,
)

@Serializable
data class LevelRowContent(
    val level: Int,
    val grid: Int,
    val blend: Double,
    val timeS: Int,
    val channels: String,
    val habitat: String,
    val tileDp: Double,
)

/** OKLCh ranges of a habitat's base colour (LOGIC L2). Hue ranges in degrees. */
@Serializable
data class HabitatContent(
    @SerialName("L") val lightness: List<Double>,
    @SerialName("C") val chroma: List<Double>,
    @SerialName("h") val hues: List<List<Double>>,
)
