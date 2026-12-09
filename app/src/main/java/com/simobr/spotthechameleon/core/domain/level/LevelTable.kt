package com.simobr.spotthechameleon.core.domain.level

import com.simobr.spotthechameleon.core.domain.content.HabitatContent
import com.simobr.spotthechameleon.core.domain.content.LevelsContent

/** The channel a board's chameleon differs in (LOGIC L2). */
enum class Channel { L, C, H }

/** OKLCh ranges for a habitat's base colour. Hue ranges are [start, end) in degrees. */
data class Habitat(
    val name: String,
    val lightness: ClosedFloatingPointRange<Double>,
    val chroma: ClosedFloatingPointRange<Double>,
    val hues: List<ClosedFloatingPointRange<Double>>,
)

/** One row of the Hunt difficulty curve (LOGIC L1), resolved against the habitats. */
data class LevelSpec(
    val level: Int,
    val grid: Int,
    val blend: Double,
    val timeS: Int,
    val channels: List<Channel>,
    val habitat: Habitat,
)

/**
 * The level table, built only from content/levels.json: the fixed rows, the beyondLast rule,
 * channelScale and the verify tolerance. No tuning number lives in Kotlin.
 */
class LevelTable(private val content: LevelsContent) {

    private val habitats: Map<String, Habitat> = content.habitats.mapValues { (name, h) -> h.toHabitat(name) }

    private val rows: List<LevelSpec> = content.levels.map { row ->
        LevelSpec(row.level, row.grid, row.blend, row.timeS, parseChannels(row.channels), habitat(row.habitat))
    }

    init {
        require(rows.isNotEmpty()) { "levels.json has no levels" }
        rows.forEachIndexed { i, row -> require(row.level == i + 1) { "levels must be 1, 2, 3 …; row $i is ${row.level}" } }
        Channel.entries.forEach { require(it.name in content.channelScale) { "channelScale has no ${it.name}" } }
    }

    /** The highest level that has its own row; later levels follow [LevelsContent.beyondLast]. */
    val lastTableLevel: Int get() = rows.size

    /** ΔE tolerance of the board verify step (LOGIC L2). */
    val verifyTolerance: Double get() = content.verifyTolerance

    fun spec(level: Int): LevelSpec {
        require(level >= 1) { "level starts at 1: $level" }
        if (level <= rows.size) return rows[level - 1]
        val b = content.beyondLast
        return LevelSpec(level, b.grid, b.blend, b.timeS, parseChannels(b.channels), habitat(b.habitat))
    }

    /** channelScale from levels.json: the per-channel multiplier on blend. */
    fun channelScale(channel: Channel): Double = content.channelScale.getValue(channel.name)

    private fun habitat(name: String): Habitat = requireNotNull(habitats[name]) { "unknown habitat $name" }

    companion object {
        private val SEPARATOR = Regex(""",\s*|\s+or\s+""")

        /** "L", "L or C", "L, C or H" → the channels in that order (the RNG picks by index). */
        fun parseChannels(text: String): List<Channel> =
            text.trim().split(SEPARATOR).map { token -> Channel.valueOf(token.trim()) }

        private fun HabitatContent.toHabitat(name: String): Habitat {
            require(lightness.size == 2 && chroma.size == 2 && hues.isNotEmpty() && hues.all { it.size == 2 }) {
                "habitat $name: L, C are [lo, hi]; h is a list of [lo, hi]"
            }
            return Habitat(name, lightness[0]..lightness[1], chroma[0]..chroma[1], hues.map { it[0]..it[1] })
        }
    }
}
