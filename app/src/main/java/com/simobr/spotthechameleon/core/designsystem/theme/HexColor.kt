package com.simobr.spotthechameleon.core.designsystem.theme

import androidx.compose.ui.graphics.Color

/**
 * "#RRGGBB" (makeBoard, species.json) as an opaque sRGB colour, bit for bit: the 8-bit channels
 * are kept as they are (no float maths, no colour-space conversion).
 */
fun hexColor(hex: String): Color {
    require(hex.length == HEX_LENGTH && hex[0] == '#') { "not #RRGGBB: $hex" }
    val rgb = hex.substring(1).toLong(RADIX)
    return Color(OPAQUE or rgb)
}

private const val HEX_LENGTH = 7
private const val RADIX = 16
private const val OPAQUE = 0xFF000000L
