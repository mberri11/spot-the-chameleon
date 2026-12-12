package com.simobr.spotthechameleon.core.domain.tutorial

import com.simobr.spotthechameleon.core.domain.board.Board
import com.simobr.spotthechameleon.core.domain.board.BoardGenerator
import com.simobr.spotthechameleon.core.domain.rng.SplitMix64
import com.simobr.spotthechameleon.core.domain.rng.fnv1a64

/**
 * The 01/02 tutorial board (P11, tutorial_board in tools/ref/chameleon_ref.py): one fixed board at
 * Hunt level [LEVEL] from the pinned SplitMix64 with seed fnv1a64("tutorial"), following
 * Settings.cvdFriendly. [layout] k > 0 is "same board, new layout" (02 Back → 01): the same
 * colours, the chameleon moved to another tile drawn from the same rng (never the tile it was on).
 */
class TutorialBoard(private val generator: BoardGenerator) {

    fun board(layout: Int = 0, cvd: Boolean = false): Board {
        require(layout >= 0) { "layout ≥ 0: $layout" }
        val rng = SplitMix64(SEED)
        val board = generator.makeBoard(rng, LEVEL, cvd)
        val tiles = board.grid * board.grid
        var index = board.oddIndex
        repeat(layout) {
            val k = rng.nextInt(tiles - 1)
            index = if (k >= index) k + 1 else k
        }
        return board.copy(oddIndex = index)
    }

    companion object {
        /** Caption 01: "level 3 difficulty (3×3, blend 17, lightness, Leaf)". */
        const val LEVEL = 3
        val SEED: Long = fnv1a64("tutorial")
    }
}
