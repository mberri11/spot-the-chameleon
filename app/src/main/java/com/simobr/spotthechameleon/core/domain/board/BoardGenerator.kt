package com.simobr.spotthechameleon.core.domain.board

import com.simobr.spotthechameleon.core.domain.color.Lab
import com.simobr.spotthechameleon.core.domain.color.OkLab
import com.simobr.spotthechameleon.core.domain.level.Channel
import com.simobr.spotthechameleon.core.domain.level.LevelTable
import com.simobr.spotthechameleon.core.domain.rng.SplitMix64
import kotlin.math.abs
import kotlin.math.min

/**
 * makeBoard (LOGIC L2), a port of make_board in tools/ref/chameleon_ref.py. The order of RNG
 * draws is part of the contract: channel, sign, then per attempt L, C, hue, and finally the odd
 * tile index.
 */
class BoardGenerator(private val levels: LevelTable) {

    /**
     * [cvd] = Settings.cvdFriendly (P10 fixes, caption 23: "boards use lightness only; blend values
     * unchanged"): the shifted channel is always L, with the blend the drawn channel gives. The
     * channel and sign draws consume [rng] as without cvd. So that the chameleon's tile and every
     * later board never move, [rng] ends where the non-cvd board leaves it and oddIndex is the
     * non-cvd board's (made on a copy of [rng]); only the colours come from the L-only attempt loop.
     * A board whose drawn channel is already L is the same with cvd on or off.
     */
    fun makeBoard(rng: SplitMix64, level: Int, cvd: Boolean = false): Board {
        if (!cvd) return generate(rng, level, forceLightness = false)
        val twin = rng.copy()
        val reference = generate(twin, level, forceLightness = false)
        if (reference.channel == Channel.L) {
            rng.resumeFrom(twin)
            return reference
        }
        val board = generate(rng, level, forceLightness = true)
        rng.resumeFrom(twin)
        return board.copy(oddIndex = reference.oddIndex)
    }

    private fun generate(rng: SplitMix64, level: Int, forceLightness: Boolean): Board {
        val spec = levels.spec(level)
        val n = spec.grid
        val habitat = spec.habitat
        val drawn = spec.channels[rng.nextInt(spec.channels.size)]
        val sign = if (rng.nextInt(2) == 0) 1 else -1
        val blend = spec.blend * levels.channelScale(drawn)
        val channel = if (forceLightness) Channel.L else drawn
        val d = blend / 100

        repeat(MAX_ATTEMPTS) { attempt ->
            val l = uniform(rng, habitat.lightness)
            val c = uniform(rng, habitat.chroma)
            val h = pickHue(rng, habitat.hues)
            val base = OkLab.lchToLab(l, c, h)
            if (!OkLab.inGamut(OkLab.oklabToLinear(base))) return@repeat

            var odd: Lab? = null
            var direction = sign
            for (s in intArrayOf(sign, -sign)) {
                val candidate = when (channel) {
                    Channel.L -> OkLab.lchToLab(l + s * d, c, h)
                    Channel.C -> OkLab.lchToLab(l, c + s * d, h)
                    Channel.H -> OkLab.lchToLab(l, c, h + s * OkLab.degrees(2 * StrictMath.asin(min(1.0, d / (2 * c)))))
                }
                if (OkLab.inGamut(OkLab.oklabToLinear(candidate))) {
                    odd = candidate
                    direction = s
                    break
                }
            }
            if (odd == null) return@repeat

            val baseHex = OkLab.labToHex(base)
            val oddHex = OkLab.labToHex(odd)
            val deltaE = OkLab.deltaE100(baseHex, oddHex)
            if (abs(deltaE - blend) <= levels.verifyTolerance) {
                return Board(
                    level = level,
                    grid = n,
                    blend = blend,
                    channel = channel,
                    direction = direction,
                    base = baseHex,
                    odd = oddHex,
                    deltaE100 = deltaE,
                    oddIndex = rng.nextInt(n * n),
                    timeS = spec.timeS,
                    attempts = attempt + 1,
                )
            }
        }
        error("no board after $MAX_ATTEMPTS attempts (level $level)")
    }

    private fun uniform(rng: SplitMix64, range: ClosedFloatingPointRange<Double>): Double =
        range.start + (range.endInclusive - range.start) * rng.nextDouble()

    /** One draw spread over the total width of the hue ranges (Blossom wraps through 0°). */
    private fun pickHue(rng: SplitMix64, ranges: List<ClosedFloatingPointRange<Double>>): Double {
        val total = ranges.sumOf { it.endInclusive - it.start }
        var u = rng.nextDouble() * total
        for (r in ranges) {
            val width = r.endInclusive - r.start
            if (u < width) return (r.start + u) % FULL_TURN
            u -= width
        }
        return ranges.last().endInclusive % FULL_TURN
    }

    companion object {
        /** Re-roll limit of the reference generator. */
        const val MAX_ATTEMPTS = 64
        private const val FULL_TURN = 360.0
    }
}
