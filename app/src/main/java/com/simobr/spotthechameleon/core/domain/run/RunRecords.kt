package com.simobr.spotthechameleon.core.domain.run

/**
 * A finished Hunt run as 13/14 shows it: the L8 [over] state plus "your eye", the smallest blend
 * found this run (ΔE×100 of a board found, never a timed-out one); null when no board was found.
 */
data class RunResult(val over: RunState.Over, val eye100: Double?) {
    val levelReached: Int get() = over.level
    val levelsCleared: Int get() = over.levelsCleared

    /** The stored form of [eye100] (L10 bestEye: Float). */
    val eye: Float? get() = eye100?.toFloat()
}

/** L10 bestLevel (highest level reached, kit decision P07) and bestEye (smallest blend found). */
data class Bests(val level: Int, val eye: Float?)

/** Which stats beat the stored best: 14 rings only these. */
data class Improved(val level: Boolean, val eye: Boolean) {
    /** 14 instead of 13. */
    val any: Boolean get() = level || eye
}

/**
 * 14 trigger (caption 14 + kit decision P07): best level = the highest level reached; a run is a
 * new best level when it reached a higher level and cleared at least one, or a new best eye when
 * its eye is below the stored one (any eye beats none). Today's Hide never comes here (L7).
 */
object RunRecords {

    fun improved(result: RunResult, before: Bests): Improved {
        val eye = result.eye
        return Improved(
            level = result.levelsCleared >= MIN_CLEARED && result.levelReached > before.level,
            eye = eye != null && (before.eye == null || eye < before.eye),
        )
    }

    /** The bests to store after [result]. */
    fun merged(before: Bests, result: RunResult): Bests {
        val improved = improved(result, before)
        return Bests(
            level = if (improved.level) result.levelReached else before.level,
            eye = if (improved.eye) result.eye else before.eye,
        )
    }

    private const val MIN_CLEARED = 1
}
