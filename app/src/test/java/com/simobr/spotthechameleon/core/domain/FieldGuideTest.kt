package com.simobr.spotthechameleon.core.domain

import com.simobr.spotthechameleon.core.domain.fieldguide.FieldGuide
import com.simobr.spotthechameleon.core.domain.fieldguide.GuideCondition
import com.simobr.spotthechameleon.core.domain.fieldguide.GuideTab
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

/** 19 from the live content/species.json: 24 species, 12 per tab. */
class FieldGuideTest {

    private val entries = TestContent.species.species
    private val frame19Found = setOf("veiled", "panther", "jacksons", "carpet", "flap_necked", "parsons", "brookesia_micra")

    @Test
    fun twentyFourSlotsTwelvePerTab() {
        assertEquals(24, entries.size)
        assertEquals(12, FieldGuide.slotsIn(entries, GuideTab.HUNT))
        assertEquals(12, FieldGuide.slotsIn(entries, GuideTab.HIDE))
    }

    @Test
    fun frame19HuntTab() {
        val cells = FieldGuide.cells(entries, frame19Found, "panther", hides = 3, GuideTab.HUNT)
        assertEquals(listOf(3, 6, 9, 12, 15, 18, 21, 24, 27, 30, 33, 36), cells.map { it.at })
        assertEquals(listOf(true, true, true, true, true, true, false, false, false, false, false, false), cells.map { it.found })
        assertEquals("Panther chameleon", cells[1].name)
        assertEquals(GuideCondition.Level(6), cells[1].condition)
        assertEquals(GuideCondition.ReachLevel(21), cells[6].condition)
        assertEquals(listOf("panther"), cells.filter { it.equipped }.map { it.id })
        assertEquals(6, FieldGuide.foundIn(entries, frame19Found, GuideTab.HUNT))
        assertEquals(1, FieldGuide.foundIn(entries, frame19Found, GuideTab.HIDE))
    }

    @Test
    fun aLockedCellHasNoNameNoArtAndIsNeverEquippedOrCounted() {
        val withUnknown = frame19Found + "no_such_id"
        val hunt = FieldGuide.cells(entries, withUnknown, "mellers", hides = 40, GuideTab.HUNT)
        val locked = hunt.first { it.at == 21 }
        assertFalse(locked.found)
        assertFalse(locked.equipped)
        assertNull(locked.art)
        assertNull(locked.name)
        assertEquals(GuideCondition.ReachLevel(21), locked.condition)
        assertFalse(FieldGuide.canOpen(entries, withUnknown, locked.id))
        assertFalse(FieldGuide.canOpen(entries, withUnknown, "no_such_id"))
        assertEquals(6, FieldGuide.foundIn(entries, withUnknown, GuideTab.HUNT))
        assertEquals(1, FieldGuide.foundIn(entries, withUnknown, GuideTab.HIDE))
    }

    @Test
    fun onlyAFoundDrawnSpeciesOpens() {
        assertTrue(FieldGuide.canOpen(entries, frame19Found, "panther"))
        assertFalse(FieldGuide.canOpen(entries, setOf("veiled"), "panther"))
        assertFalse(FieldGuide.canOpen(entries, frame19Found, "no_such_id"))
    }

    @Test
    fun hideTabTheNextLockedSlotCountsDownTheOthersShowTheirHides() {
        val cells = FieldGuide.cells(entries, setOf("veiled", "brookesia_micra"), "veiled", hides = 5, GuideTab.HIDE)
        assertEquals(GuideCondition.Hides(3), cells[0].condition) // found
        assertEquals(GuideCondition.MoreHides(1), cells[1].condition) // 6 − 5
        assertEquals(GuideCondition.Hides(9), cells[2].condition)
        // Before the first hide species: it is the next one.
        val none = FieldGuide.cells(entries, setOf("veiled"), "veiled", hides = 0, GuideTab.HIDE)
        assertEquals(GuideCondition.MoreHides(3), none[0].condition)
    }

    @Test
    fun homeCounterAndRecentNewestFirst() {
        val order = linkedSetOf("veiled", "panther", "jacksons", "carpet", "brookesia_micra", "flap_necked", "parsons")
        assertEquals(7, FieldGuide.foundTotal(entries, order))
        assertEquals(listOf("parsons", "flap_necked", "brookesia_micra", "carpet"), FieldGuide.recent(entries, order).map { it.id })
        // Unknown ids never show; fewer than four found gives fewer.
        assertEquals(listOf("veiled"), FieldGuide.recent(entries, linkedSetOf("veiled", "nope")).map { it.id })
        assertEquals(1, FieldGuide.foundTotal(entries, linkedSetOf("veiled", "nope")))
    }
}
