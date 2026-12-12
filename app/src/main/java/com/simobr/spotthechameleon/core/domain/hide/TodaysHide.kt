package com.simobr.spotthechameleon.core.domain.hide

import com.simobr.spotthechameleon.core.domain.board.Board
import com.simobr.spotthechameleon.core.domain.board.BoardGenerator
import com.simobr.spotthechameleon.core.domain.rng.SplitMix64
import com.simobr.spotthechameleon.core.domain.rng.fnv1a64
import java.time.LocalDate

/**
 * Today's Hide (LOGIC L7 + kit decision): the same 20 boards for everyone on a local date.
 * Seed = fnv1a64("hide-" + yyyymmdd) into the pinned SplitMix64 (the kit decision overrides L7's RNG line).
 * Board b (1…20) uses Hunt level b + 2. Every board gets [SECONDS_PER_BOARD]; there are no lives.
 */
class TodaysHide(private val generator: BoardGenerator) {

    /** [cvd] = Settings.cvdFriendly: L-only colours, the same tiles and blends (BoardGenerator.makeBoard). */
    fun boards(date: LocalDate, cvd: Boolean = false): List<Board> = boards(yyyymmdd(date), cvd)

    fun boards(yyyymmdd: Int, cvd: Boolean = false): List<Board> {
        val rng = SplitMix64(seed(yyyymmdd))
        return (1..BOARDS).map { b -> generator.makeBoard(rng, levelFor(b), cvd) }
    }

    companion object {
        const val BOARDS = 20
        const val LEVEL_OFFSET = 2
        const val SECONDS_PER_BOARD = 12

        /** Board b (1-based) uses Hunt level b + 2. */
        fun levelFor(board: Int): Int {
            require(board in 1..BOARDS) { "board is 1…$BOARDS: $board" }
            return board + LEVEL_OFFSET
        }

        fun yyyymmdd(date: LocalDate): Int = date.year * 10_000 + date.monthValue * 100 + date.dayOfMonth

        fun seed(yyyymmdd: Int): Long = fnv1a64("hide-$yyyymmdd")

        /**
         * Squint on board [board] of a hide: SplitMix64(seed + board), the same shape as a Hunt
         * board's rng (BoardSeeds). The 20 boards share one rng, so Squint cannot draw from it
         * without changing the boards after it.
         */
        fun squintRng(date: LocalDate, board: Int): SplitMix64 = SplitMix64(seed(yyyymmdd(date)) + board)
    }
}
