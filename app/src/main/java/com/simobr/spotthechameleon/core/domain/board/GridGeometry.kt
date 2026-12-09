package com.simobr.spotthechameleon.core.domain.board

/**
 * LOGIC L3 grid geometry in dp: board = width − 32 dp, 6 dp gaps, n tiles per side. The UI lays
 * the board out from ChameleonTheme tokens; this is the reference number the golden checks.
 */
object GridGeometry {
    const val GAP_DP = 6.0
    const val BOARD_INSET_DP = 32.0

    fun tileDp(n: Int, widthDp: Double): Double = (widthDp - BOARD_INSET_DP - GAP_DP * (n - 1)) / n
}
