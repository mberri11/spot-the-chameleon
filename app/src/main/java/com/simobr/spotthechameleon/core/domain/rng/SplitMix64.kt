package com.simobr.spotthechameleon.core.domain.rng

/**
 * The pinned RNG (tools/ref/rng.py, copied exactly). Everything that must be the same on every
 * device (Today's Hide, boards, replays) uses this, never a platform RNG: their algorithms are not
 * pinned across Android versions.
 */
class SplitMix64(seed: Long) {
    private var s: Long = seed

    fun next(): Long {
        s += -0x61c8864680b583ebL // 0x9E3779B97F4A7C15
        var z = s
        z = (z xor (z ushr 30)) * -0x40a7b892e31b1a47L // 0xBF58476D1CE4E5B9
        z = (z xor (z ushr 27)) * -0x6b2fb644ecceee15L // 0x94D049BB133111EB
        return z xor (z ushr 31)
    }

    fun nextInt(bound: Int): Int = ((next() ushr 1) % bound).toInt()

    fun nextDouble(): Double = (next() ushr 11).toDouble() * (1.0 / (1L shl 53))

    /** An independent copy at the same point of the sequence. */
    fun copy(): SplitMix64 = SplitMix64(0).also { it.s = s }

    /** Continues from where [other] is (same sequence position from here on). */
    fun resumeFrom(other: SplitMix64) {
        s = other.s
    }
}

/** FNV-1a 64-bit over the UTF-8 bytes of [s] (tools/ref/rng.py). */
fun fnv1a64(s: String): Long {
    var h = -0x340d631b7bdddcdbL // 0xcbf29ce484222325
    for (b in s.encodeToByteArray()) {
        h = h xor (b.toLong() and 0xff)
        h *= 0x100000001b3L
    }
    return h
}
