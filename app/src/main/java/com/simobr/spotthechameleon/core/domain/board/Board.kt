package com.simobr.spotthechameleon.core.domain.board

import com.simobr.spotthechameleon.core.domain.level.Channel

/**
 * One generated board (LOGIC L2). [base] fills every tile but the one at [oddIndex], which gets
 * [odd]. [deltaE100] is measured on the two 8-bit hex colours (unrounded here). [direction] is
 * +1 or −1: lighter / more chroma / hue + vs the opposite.
 */
data class Board(
    val level: Int,
    val grid: Int,
    val blend: Double,
    val channel: Channel,
    val direction: Int,
    val base: String,
    val odd: String,
    val deltaE100: Double,
    val oddIndex: Int,
    val timeS: Int,
    val attempts: Int,
)
