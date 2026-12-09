package com.simobr.spotthechameleon.core.designsystem

import android.app.Application
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontListFontFamily
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.font.ResourceFont
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.simobr.spotthechameleon.R
import com.simobr.spotthechameleon.core.designsystem.theme.AlbertSans
import com.simobr.spotthechameleon.core.designsystem.theme.ChameleonTypography
import com.simobr.spotthechameleon.core.designsystem.theme.DynaPuff
import com.simobr.spotthechameleon.core.designsystem.theme.TypeFace
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.annotation.Config
import java.nio.ByteBuffer

/**
 * Font weight regressions are silent (a missing weight is synthesised), so pin them:
 * each weight resolves to the right TTF, each TTF really is that weight, and every text style
 * asks for a weight its family ships.
 */
@RunWith(AndroidJUnit4::class)
@Config(sdk = [36], application = Application::class)
class FontResolutionTest {

    private val context = ApplicationProvider.getApplicationContext<Application>()

    private val expectedAlbert = mapOf(
        FontWeight.Normal to R.font.albert_sans_regular,
        FontWeight.Medium to R.font.albert_sans_medium,
        FontWeight.SemiBold to R.font.albert_sans_semibold,
        FontWeight.Bold to R.font.albert_sans_bold,
    )

    @Test
    fun weightsResolveToTheirFiles() {
        expectedAlbert.forEach { (weight, res) ->
            assertEquals("Albert Sans $weight", res, resolve(AlbertSans, weight))
        }
        assertEquals("DynaPuff 600", R.font.dynapuff_semibold, resolve(DynaPuff, FontWeight.SemiBold))
    }

    @Test
    fun eachTtfDeclaresTheWeightItIsUsedFor() {
        val files = expectedAlbert.map { (w, res) -> res to w.weight } + (R.font.dynapuff_semibold to FontWeight.SemiBold.weight)
        files.forEach { (res, weight) ->
            assertEquals(context.resources.getResourceEntryName(res), weight, Ttf(bytes(res)).usWeightClass)
        }
    }

    @Test
    fun everyStyleUsesAShippedWeight() {
        ChameleonTypography().all().forEach { (name, style) ->
            val family: FontFamily = style.fontFamily!!
            assertNotNull("$name: ${style.fontWeight} has no TTF", resolve(family, style.fontWeight!!))
        }
    }

    @Test
    fun naturalLineHeightsMatchTheTtfs() {
        assertEquals(TypeFace.DynaPuff.naturalEm, Ttf(bytes(R.font.dynapuff_semibold)).naturalEm, EPS)
        expectedAlbert.values.forEach { res ->
            assertEquals(TypeFace.AlbertSans.naturalEm, Ttf(bytes(res)).naturalEm, EPS)
        }
    }

    private fun resolve(family: FontFamily, weight: FontWeight): Int? =
        (family as FontListFontFamily).fonts
            .filterIsInstance<ResourceFont>()
            .firstOrNull { it.weight == weight && it.style == FontStyle.Normal }
            ?.resId

    private fun bytes(res: Int): ByteArray = context.resources.openRawResource(res).use { it.readBytes() }

    /** Just enough of the sfnt format: head.unitsPerEm, hhea ascender/descender, OS/2 weight. */
    private class Ttf(data: ByteArray) {
        private val buf = ByteBuffer.wrap(data)
        private val tables: Map<String, Int> = buildMap {
            val count = buf.getShort(NUM_TABLES_AT).toInt()
            repeat(count) { i ->
                val rec = TABLE_DIR_AT + i * TABLE_RECORD
                val tag = String(data, rec, TAG_LEN, Charsets.US_ASCII)
                put(tag, buf.getInt(rec + TABLE_OFFSET_AT))
            }
        }
        val usWeightClass: Int = buf.getShort(tables.getValue("OS/2") + OS2_WEIGHT_AT).toInt()
        private val unitsPerEm = buf.getShort(tables.getValue("head") + HEAD_UPM_AT).toInt()
        private val ascender = buf.getShort(tables.getValue("hhea") + HHEA_ASC_AT).toInt()
        private val descender = buf.getShort(tables.getValue("hhea") + HHEA_DESC_AT).toInt()
        val naturalEm: Float = (ascender - descender).toFloat() / unitsPerEm
    }

    private companion object {
        const val EPS = 0.005f
        const val NUM_TABLES_AT = 4
        const val TABLE_DIR_AT = 12
        const val TABLE_RECORD = 16
        const val TAG_LEN = 4
        const val TABLE_OFFSET_AT = 8
        const val OS2_WEIGHT_AT = 4
        const val HEAD_UPM_AT = 18
        const val HHEA_ASC_AT = 4
        const val HHEA_DESC_AT = 6
    }
}
