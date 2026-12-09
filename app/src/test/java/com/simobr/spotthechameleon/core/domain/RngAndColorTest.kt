package com.simobr.spotthechameleon.core.domain

import com.simobr.spotthechameleon.core.domain.color.OkLab
import com.simobr.spotthechameleon.core.domain.rng.SplitMix64
import com.simobr.spotthechameleon.core.domain.rng.fnv1a64
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

/** Vectors printed by tools/ref (rng.py, chameleon_ref.py). */
class RngAndColorTest {

    @Test
    fun fnv1a64MatchesReference() {
        assertEquals(-8013536183063908592L, fnv1a64("hide-20261203"))
    }

    @Test
    fun splitMix64MatchesReference() {
        val r = SplitMix64(42)
        assertEquals(listOf(-4767286540954276203L, 2949826092126892291L, 5139283748462763858L), List(3) { r.next() })
        val s = SplitMix64(7)
        assertEquals(listOf(3, 2, 3, 1, 7), List(5) { s.nextInt(10) })
        assertEquals(0.24943152228274335, s.nextDouble(), 0.0)
    }

    @Test
    fun lchToHexMatchesReference() {
        assertEquals("#D58679", OkLab.labToHex(OkLab.lchToLab(0.7, 0.1, 30.0)))
    }

    @Test
    fun whiteAndBlackInOkLab() {
        val white = OkLab.hexToLab("#FFFFFF")
        assertEquals(1.0, white.l, 1e-7)
        assertEquals(0.0, white.a, 1e-7)
        assertEquals(0.0, white.b, 1e-7)
        assertEquals(0.0, OkLab.hexToLab("#000000").l, 0.0)
    }

    @Test
    fun deltaEIsSymmetricAndZeroOnSameColour() {
        assertEquals(0.0, OkLab.deltaE100("#4D8C3E", "#4D8C3E"), 0.0)
        assertEquals(OkLab.deltaE100("#4D8C3E", "#96D987"), OkLab.deltaE100("#96D987", "#4D8C3E"), 0.0)
    }

    @Test
    fun hexRoundTripsThroughOkLab() {
        for (hex in listOf("#4D8C3E", "#AF784E", "#B593DC", "#010203", "#FEFDFC")) {
            assertEquals(hex, OkLab.labToHex(OkLab.hexToLab(hex)))
        }
    }

    @Test
    fun gamutEdges() {
        val inside = OkLab.oklabToLinear(OkLab.hexToLab("#FFFFFF"))
        assertTrue(OkLab.inGamut(inside))
        assertFalse(OkLab.inGamut(OkLab.oklabToLinear(OkLab.lchToLab(0.9, 0.4, 140.0))))
    }

    @Test
    fun hexValidation() {
        assertTrue(OkLab.isHex("#A1b2C3"))
        assertFalse(OkLab.isHex("A1B2C3"))
        assertFalse(OkLab.isHex("#A1B2C"))
        assertFalse(OkLab.isHex("#GGGGGG"))
    }
}
