package com.simobr.spotthechameleon.core.designsystem

import androidx.compose.ui.graphics.Color
import com.simobr.spotthechameleon.core.designsystem.theme.ChameleonColors
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.jsonArray
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive
import org.junit.Assert.assertEquals
import org.junit.Test
import java.io.File

/** Color.kt is generated from design/tokens.json; fail if they drift apart. */
class ColorTokensTest {

    private fun hexes(path: String): Map<String, String> =
        Json.parseToJsonElement(File(path).readText()).jsonObject.getValue("colors").jsonArray.associate { c ->
            val o = c.jsonObject
            o.getValue("name").jsonPrimitive.content to o.getValue("hex").jsonPrimitive.content
        }

    private fun color(hex: String) = Color(("FF" + hex.removePrefix("#")).toLong(HEX).toInt())

    @Test
    fun paletteMatchesTokensJson() {
        val tokens = hexes("../design/tokens.json")
        assertEquals(tokens.keys, ChameleonColors.palette.keys)
        tokens.forEach { (name, hex) -> assertEquals(name, color(hex), ChameleonColors.palette.getValue(name)) }
    }

    @Test
    fun componentColorsMatchTheirJson() {
        val extra = hexes("../tools/tokens/component_colors.json")
        val kotlin = mapOf(
            "disabled fill" to ChameleonColors.DisabledFill,
            "life empty" to ChameleonColors.LifeEmpty,
            "timer track" to ChameleonColors.TimerTrack,
            "error toast fill" to ChameleonColors.ErrorToastFill,
            "error toast text" to ChameleonColors.ErrorToastText,
            "squinted tile" to ChameleonColors.SquintedTile,
            "species tint unfound" to ChameleonColors.SpeciesTintUnfound,
            "streak dot missed" to ChameleonColors.StreakDotMissed,
            "result missed" to ChameleonColors.ResultMissed,
            "no video card" to ChameleonColors.NoVideoCard,
            "home leaf" to ChameleonColors.HomeLeaf,
            "page dot off" to ChameleonColors.PageDotOff,
            "swatch level 1 base" to ChameleonColors.SwatchLevel1Base,
            "swatch level 1 odd" to ChameleonColors.SwatchLevel1Odd,
            "swatch level 12 base" to ChameleonColors.SwatchLevel12Base,
            "swatch level 12 odd" to ChameleonColors.SwatchLevel12Odd,
            "swatch level 22 base" to ChameleonColors.SwatchLevel22Base,
            "swatch level 22 odd" to ChameleonColors.SwatchLevel22Odd,
        )
        assertEquals(extra.keys, kotlin.keys)
        extra.forEach { (name, hex) -> assertEquals(name, color(hex), kotlin.getValue(name)) }
    }

    private companion object {
        const val HEX = 16
    }
}
