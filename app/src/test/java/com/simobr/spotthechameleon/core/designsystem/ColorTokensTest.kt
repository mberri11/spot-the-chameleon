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
            "species tint veiled" to ChameleonColors.SpeciesTintVeiled,
            "species tint panther" to ChameleonColors.SpeciesTintPanther,
            "species tint jacksons" to ChameleonColors.SpeciesTintJacksons,
            "species tint carpet" to ChameleonColors.SpeciesTintCarpet,
            "species tint flap necked" to ChameleonColors.SpeciesTintFlapNecked,
            "species tint parsons" to ChameleonColors.SpeciesTintParsons,
            "species tint brookesia micra" to ChameleonColors.SpeciesTintBrookesiaMicra,
            "species tint unfound" to ChameleonColors.SpeciesTintUnfound,
            "streak dot missed" to ChameleonColors.StreakDotMissed,
            "result missed" to ChameleonColors.ResultMissed,
            "no video card" to ChameleonColors.NoVideoCard,
            "home leaf" to ChameleonColors.HomeLeaf,
        )
        assertEquals(extra.keys, kotlin.keys)
        extra.forEach { (name, hex) -> assertEquals(name, color(hex), kotlin.getValue(name)) }
    }

    private companion object {
        const val HEX = 16
    }
}
