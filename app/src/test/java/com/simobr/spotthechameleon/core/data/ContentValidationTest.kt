package com.simobr.spotthechameleon.core.data

import android.app.Application
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.res.vectorResource
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.simobr.spotthechameleon.core.data.content.ContentJson
import com.simobr.spotthechameleon.core.designsystem.component.ChameleonPattern
import com.simobr.spotthechameleon.core.designsystem.component.chameleonTemplateDrawable
import com.simobr.spotthechameleon.core.domain.TestContent
import com.simobr.spotthechameleon.core.domain.board.GridGeometry
import com.simobr.spotthechameleon.core.domain.color.OkLab
import com.simobr.spotthechameleon.core.domain.content.SpeciesPattern
import com.simobr.spotthechameleon.core.domain.level.Channel
import com.simobr.spotthechameleon.core.domain.level.LevelTable
import kotlinx.serialization.SerializationException
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.jsonArray
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.annotation.Config
import java.io.File
import kotlin.math.abs

/**
 * Every file in content/, strictly decoded (unknown keys fail), plus the semantic checks: ids
 * resolve, nothing orphaned, counts as the content says. TODO_* species slots are allowed until
 * P14 (see ReleaseContentTest).
 */
@RunWith(AndroidJUnit4::class)
@Config(sdk = [36], application = Application::class)
class ContentValidationTest {

    private val levels = TestContent.levels
    private val species = TestContent.species.species
    private val context = ApplicationProvider.getApplicationContext<Application>()

    @Test
    fun everyContentFileIsDecodedStrictly() {
        val files = File(CONTENT_DIR).listFiles().orEmpty().map { it.name }.sorted()
        assertEquals("content/ holds exactly the modelled files", listOf(ContentJson.LEVELS_FILE, ContentJson.SPECIES_FILE), files)
        ContentJson.levels(TestContent.text(ContentJson.LEVELS_FILE))
        ContentJson.species(TestContent.text(ContentJson.SPECIES_FILE))
    }

    @Test(expected = SerializationException::class)
    fun anUnknownKeyIsRejected() {
        ContentJson.species("""{"version":1,"rule":"r","species":[],"extra":true}""")
    }

    // ---- levels.json ----------------------------------------------------------------------

    @Test
    fun levelTableHas35ConsecutiveRows() {
        assertEquals(35, levels.levels.size)
        assertEquals((1..35).toList(), levels.levels.map { it.level })
        LevelTable(levels) // throws on any unresolved habitat / channel / numbering
    }

    @Test
    fun habitatsResolveAndNoneIsOrphaned() {
        val used = levels.levels.map { it.habitat }.toSet() + levels.beyondLast.habitat
        assertEquals(levels.habitats.keys, used)
        levels.habitats.forEach { (name, h) ->
            assertTrue("$name L", h.lightness.size == 2 && h.lightness[0] < h.lightness[1])
            assertTrue("$name C", h.chroma.size == 2 && h.chroma[0] < h.chroma[1])
            h.hues.forEach { r -> assertTrue("$name h $r", r.size == 2 && r[0] < r[1] && r[0] >= 0 && r[1] <= FULL_TURN) }
        }
    }

    @Test
    fun channelsAndChannelScale() {
        assertEquals(Channel.entries.map { it.name }.toSet(), levels.channelScale.keys)
        levels.channelScale.forEach { (k, v) -> assertTrue("channelScale $k = $v", v > 0) }
        (levels.levels.map { it.channels } + levels.beyondLast.channels).forEach { LevelTable.parseChannels(it) }
    }

    @Test
    fun curveGetsHarderAndNeverGrowsPastBeyondLast() {
        levels.levels.zipWithNext().forEach { (a, b) ->
            assertTrue("blend ${a.level}→${b.level}", b.blend <= a.blend)
            assertTrue("grid ${a.level}→${b.level}", b.grid >= a.grid)
        }
        assertTrue(levels.levels.all { it.grid <= levels.beyondLast.grid })
        assertTrue(levels.beyondLast.blend <= levels.levels.last().blend)
        assertTrue(levels.verifyTolerance > 0)
    }

    @Test
    fun tileDpMatchesTheL3FormulaToOneDecimal() {
        levels.levels.forEach { row ->
            val exact = GridGeometry.tileDp(row.grid, WIDTH_DP)
            assertTrue("level ${row.level}: ${row.tileDp} vs $exact", abs(row.tileDp - exact) <= HALF_TENTH)
        }
    }

    // ---- species.json ---------------------------------------------------------------------

    @Test
    fun twentyFourSlotsTwelveHuntTwelveHideEveryThree() {
        assertEquals(24, species.size)
        assertEquals(species.size, species.map { it.id }.toSet().size)
        val everyThree = (3..36 step 3).toList()
        assertEquals(everyThree, species.filter { it.unlock.by == HUNT }.map { it.unlock.at }.sorted())
        assertEquals(everyThree, species.filter { it.unlock.by == HIDE }.map { it.unlock.at }.sorted())
        assertTrue(species.all { it.unlock.by == HUNT || it.unlock.by == HIDE })
    }

    @Test
    fun todoSlotsAreAllowedForNowAndEmpty() {
        val todo = species.filter { it.isTodo }
        println("CONTENT species.json TODO slots: ${todo.size} (${todo.joinToString { it.id }})")
        assertEquals(17, todo.size)
        todo.forEach { s ->
            assertNull(s.id, s.name)
            assertNull(s.id, s.latin)
            assertNull(s.id, s.range)
            assertNull(s.id, s.size)
            assertNull(s.id, s.colors)
            assertNull(s.id, s.pattern)
        }
    }

    @Test
    fun everyDrawnSpeciesIsComplete() {
        species.filterNot { it.isTodo }.forEach { s ->
            listOf(s.name, s.latin, s.range, s.size).forEach { assertFalse("${s.id} text", it.isNullOrBlank()) }
            val c = assertNotNullOf(s.id, s.colors)
            listOf(c.body, c.accent, c.belly).forEach { assertTrue("${s.id} colour $it", OkLab.isHex(it)) }
            assertNotNull("${s.id} pattern ${s.pattern}", SpeciesPattern.fromKey(s.pattern))
        }
    }

    @Test
    fun everyDrawnSpeciesHasATemplateDrawable() {
        species.filterNot { it.isTodo }.forEach { s ->
            val pattern = SpeciesPattern.fromKey(s.pattern)!!
            val template = ChameleonPattern.entries.single { it.name.equals(pattern.key, ignoreCase = true) }
            val id = chameleonTemplateDrawable(template)
            val name = context.resources.getResourceEntryName(id)
            assertTrue("${s.id}: $name.xml", File("src/main/res/drawable/$name.xml").isFile)
            assertNotNull("${s.id}: $name loads", ImageVector.vectorResource(context.theme, context.resources, id))
        }
    }

    @Test
    fun referencedSpeciesIdsResolve() {
        val ids = species.map { it.id }.toSet()
        assertTrue("L10 default equipped", DEFAULT_EQUIPPED in ids)
        val templates = Json.parseToJsonElement(File(TEMPLATES_FILE).readText()).jsonObject.getValue("templates").jsonArray
        templates.forEach { t ->
            val id = t.jsonObject.getValue("species").jsonPrimitive.content
            assertTrue("$TEMPLATES_FILE species $id", id in ids)
        }
    }

    private fun <T : Any> assertNotNullOf(message: String, value: T?): T {
        assertNotNull(message, value)
        return value!!
    }

    private companion object {
        const val CONTENT_DIR = "../content"
        const val TEMPLATES_FILE = "../tools/tokens/chameleon_templates.json"
        const val HUNT = "hunt"
        const val HIDE = "hide"
        const val DEFAULT_EQUIPPED = "veiled"
        const val WIDTH_DP = 360.0
        const val HALF_TENTH = 0.05 + 1e-9
        const val FULL_TURN = 360.0
    }
}
