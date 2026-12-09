package com.simobr.spotthechameleon.core.domain

import com.simobr.spotthechameleon.core.domain.board.BoardGenerator
import com.simobr.spotthechameleon.core.domain.level.Channel
import com.simobr.spotthechameleon.core.domain.level.LevelTable
import com.simobr.spotthechameleon.core.domain.rng.SplitMix64
import org.junit.Assert.assertEquals
import org.junit.Test

/** The table, beyondLast and channelScale all come from content: change the content, the game follows. */
class LevelTableTest {

    private val content = TestContent.levels
    private val table = TestContent.levelTable

    @Test
    fun tableRowsComeFromContent() {
        assertEquals(content.levels.size, table.lastTableLevel)
        content.levels.forEach { row ->
            val spec = table.spec(row.level)
            assertEquals(row.grid, spec.grid)
            assertEquals(row.blend, spec.blend, 0.0)
            assertEquals(row.timeS, spec.timeS)
            assertEquals(row.habitat, spec.habitat.name)
        }
    }

    @Test
    fun channelsParseInOrder() {
        assertEquals(listOf(Channel.L), LevelTable.parseChannels("L"))
        assertEquals(listOf(Channel.L, Channel.C), LevelTable.parseChannels("L or C"))
        assertEquals(listOf(Channel.L, Channel.C, Channel.H), LevelTable.parseChannels("L, C or H"))
    }

    @Test
    fun beyondTheTableFollowsBeyondLastFromContent() {
        val beyond = content.beyondLast
        val spec = table.spec(table.lastTableLevel + 1)
        assertEquals(beyond.grid, spec.grid)
        assertEquals(beyond.blend, spec.blend, 0.0)
        assertEquals(beyond.timeS, spec.timeS)
        assertEquals(beyond.habitat, spec.habitat.name)
        assertEquals(LevelTable.parseChannels(beyond.channels), spec.channels)

        val tuned = LevelTable(content.copy(beyondLast = beyond.copy(blend = TUNED_BLEND)))
        assertEquals(TUNED_BLEND, tuned.spec(tuned.lastTableLevel + 5).blend, 0.0)
    }

    @Test
    fun channelScaleFromContentScalesTheBoardBlend() {
        val tuned = LevelTable(content.copy(channelScale = mapOf("L" to TUNED_SCALE, "C" to 1.0, "H" to 1.0)))
        val board = BoardGenerator(tuned).makeBoard(SplitMix64(SEED), 1) // level 1: channel L only
        assertEquals(Channel.L, board.channel)
        assertEquals(content.levels[0].blend * TUNED_SCALE, board.blend, 0.0)
    }

    @Test
    fun verifyToleranceFromContent() {
        assertEquals(content.verifyTolerance, table.verifyTolerance, 0.0)
    }

    private companion object {
        const val TUNED_BLEND = 0.7
        const val TUNED_SCALE = 0.8
        const val SEED = 42L
    }
}
