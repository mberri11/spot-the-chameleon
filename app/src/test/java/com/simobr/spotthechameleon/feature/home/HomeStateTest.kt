package com.simobr.spotthechameleon.feature.home

import com.simobr.spotthechameleon.core.domain.TestContent
import com.simobr.spotthechameleon.core.domain.crickets.Mode
import com.simobr.spotthechameleon.core.domain.hide.HideRecord
import com.simobr.spotthechameleon.feature.home.state.HomeViewModel
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

/** 05 from saved progress: the ledger balance, best line, Day N, done / not done, found / 24, thumbnails. */
class HomeStateTest {

    private val entries = TestContent.species.species

    @Test
    fun frame05State() {
        val s = HomeSamples.frame05
        assertEquals(14, s.crickets)
        assertEquals(19, s.bestLevel)
        assertEquals(2.8f, s.bestEye)
        assertEquals(41, s.hideDay)
        assertEquals(20, s.hideBoards)
        assertFalse(s.hideDone)
        assertEquals(7, s.guideFound)
        assertEquals(24, s.guideTotal)
        assertEquals(40, s.speedPrice)
        assertFalse(s.speedUnlocked)
        assertEquals(Mode.HUNT, s.selected)
        // Newest found first, as the design's sample (Parson's, Flap-necked, Brookesia micra, Carpet).
        assertEquals(listOf("parsons", "flap_necked", "brookesia_micra", "carpet"), s.thumbs.map { it.id })
        assertEquals(entries.first { it.id == "panther" }.colors?.body, s.equipped?.body)
    }

    @Test
    fun hideStartedTodayIsDoneWithItsScore() {
        val record = HideRecord(HomeSamples.today, List(20) { it % 4 != 0 }, startedAtMs = 1, finished = true)
        val s = HomeViewModel.stateOf(HomeSamples.progress, 14, setOf(Mode.HUNT), HomeSamples.hide.copy(record = record), Mode.HUNT, entries)
        assertTrue(s.hideDone)
        assertEquals(15, s.hideScore)
    }

    @Test
    fun anOlderOpenHideIsNotTodaysDone() {
        val record = HideRecord(HomeSamples.today.minusDays(1), listOf(true), startedAtMs = 1, finished = false)
        val s = HomeViewModel.stateOf(HomeSamples.progress, 14, setOf(Mode.HUNT), HomeSamples.hide.copy(record = record), Mode.HUNT, entries)
        assertFalse(s.hideDone)
    }

    @Test
    fun freshInstallShowsNoBestDayOneAndOneThumbnail() {
        val fresh = com.simobr.spotthechameleon.core.data.progress.Progress()
        val hide = HomeSamples.hide.copy(stats = com.simobr.spotthechameleon.core.domain.hide.DailyStats())
        val s = HomeViewModel.stateOf(fresh, 6, setOf(Mode.HUNT), hide, Mode.HUNT, entries)
        assertFalse(s.hasBest)
        assertEquals(1, s.hideDay)
        assertEquals(1, s.guideFound)
        assertEquals(listOf("veiled", null, null, null), s.thumbs.map { it.id })
        assertEquals(entries.first { it.id == "veiled" }.colors?.body, s.equipped?.body)
    }

    @Test
    fun speedSelectableOnlyWhenOwned() {
        val locked = HomeViewModel.stateOf(HomeSamples.progress, 14, setOf(Mode.HUNT), HomeSamples.hide, Mode.SPEED, entries)
        assertEquals(Mode.HUNT, locked.selected)
        val owned = HomeViewModel.stateOf(HomeSamples.progress, 14, setOf(Mode.HUNT, Mode.SPEED), HomeSamples.hide, Mode.SPEED, entries)
        assertTrue(owned.speedUnlocked)
        assertEquals(Mode.SPEED, owned.selected)
    }

    @Test
    fun noBestEyeYetShowsTheLevelOnly() {
        val s = HomeViewModel.stateOf(HomeSamples.progress.copy(bestLevel = 1, bestEye = null), 14, setOf(Mode.HUNT), HomeSamples.hide, Mode.HUNT, entries)
        assertTrue(s.hasBest)
        assertNull(s.bestEye)
    }
}
