package com.simobr.spotthechameleon.core.domain

import com.simobr.spotthechameleon.core.domain.run.Bests
import com.simobr.spotthechameleon.core.domain.run.Improved
import com.simobr.spotthechameleon.core.domain.run.OverCause
import com.simobr.spotthechameleon.core.domain.run.RunRecords
import com.simobr.spotthechameleon.core.domain.run.RunResult
import com.simobr.spotthechameleon.core.domain.run.RunState
import org.junit.Assert.assertEquals
import org.junit.Test

/** 14 trigger + the stored bests (caption 14, kit decision P07: best level = highest level reached). */
class RunRecordsTest {

    private fun run(level: Int, eye: Double?) = RunResult(RunState.Over(level, 0, false, OverCause.NO_LIVES), eye)

    @Test
    fun frame14ReachedLevel21Eye26OverBest19And28ImprovesBoth() {
        val r = run(21, 2.6)
        assertEquals(20, r.levelsCleared)
        assertEquals(Improved(level = true, eye = true), RunRecords.improved(r, Bests(19, 2.8f)))
        assertEquals(Bests(21, 2.6f), RunRecords.merged(Bests(19, 2.8f), r))
    }

    @Test
    fun frame13GotAwayOnLevel17Eye37UnderBest19And28IsNotABest() {
        val r = run(17, 3.7)
        assertEquals(Improved(level = false, eye = false), RunRecords.improved(r, Bests(19, 2.8f)))
        assertEquals(Bests(19, 2.8f), RunRecords.merged(Bests(19, 2.8f), r))
    }

    @Test
    fun reachingOneLevelPastTheBestIsANewBest() {
        // Read literally, "levels cleared (19) > stored best (19)" would miss this run.
        assertEquals(true, RunRecords.improved(run(20, 9.0), Bests(19, 2.8f)).level)
        assertEquals(false, RunRecords.improved(run(19, 9.0), Bests(19, 2.8f)).level)
    }

    @Test
    fun onlyTheEyeOrOnlyTheLevelRingsOnlyThatStat() {
        assertEquals(Improved(level = false, eye = true), RunRecords.improved(run(5, 2.0), Bests(19, 2.8f)))
        assertEquals(Improved(level = true, eye = false), RunRecords.improved(run(25, 3.0), Bests(19, 2.8f)))
        assertEquals(Bests(19, 2.0f), RunRecords.merged(Bests(19, 2.8f), run(5, 2.0)))
    }

    @Test
    fun aFirstRunThatClearsNothingIsNotABestAndStoresNothing() {
        val r = run(1, null)
        assertEquals(Improved(level = false, eye = false), RunRecords.improved(r, Bests(0, null)))
        assertEquals(Bests(0, null), RunRecords.merged(Bests(0, null), r))
    }

    @Test
    fun aFirstRunThatClearsOneLevelIsABestOnBoth() {
        assertEquals(Improved(level = true, eye = true), RunRecords.improved(run(2, 15.13), Bests(0, null)))
        assertEquals(Bests(2, 15.13f), RunRecords.merged(Bests(0, null), run(2, 15.13)))
    }

    @Test
    fun anEqualEyeIsNotABetterEye() {
        assertEquals(false, RunRecords.improved(run(3, 2.8), Bests(19, 2.8f)).eye)
    }
}
