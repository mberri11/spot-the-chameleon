package com.simobr.spotthechameleon.core.domain

import com.simobr.spotthechameleon.core.domain.board.Board
import com.simobr.spotthechameleon.core.domain.board.BoardGenerator
import com.simobr.spotthechameleon.core.domain.board.GridGeometry
import com.simobr.spotthechameleon.core.domain.color.OkLab
import com.simobr.spotthechameleon.core.domain.hide.TodaysHide
import com.simobr.spotthechameleon.core.domain.level.Channel
import com.simobr.spotthechameleon.core.domain.tutorial.TutorialBoard
import com.simobr.spotthechameleon.core.domain.rng.SplitMix64
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonElement
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.double
import kotlinx.serialization.json.int
import kotlinx.serialization.json.jsonArray
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import java.math.BigDecimal
import java.math.RoundingMode
import kotlin.math.abs

/**
 * tools/ref/chameleon_golden.json, read in place: every id, in the same order, same numbers.
 * Rounded values use Python round() semantics (exact binary value, half to even).
 */
class GoldenTest {

    private val golden: JsonObject = Json.parseToJsonElement(TestContent.text("chameleon_golden.json")).jsonObject
    private val generator = BoardGenerator(TestContent.levelTable)

    @Test
    fun goldenHasExactlyTheKnownSections() {
        assertEquals(
            setOf("tutorial", "tutorial_cvd", "huntSeed42_cvd", "todaysHide_cvd", "canvasFixtures", "tileDp360", "tileDp320", "todaysHide", "huntSeed42"),
            golden.keys,
        )
    }

    @Test
    fun canvasFixturesReproduceToOneHundredth() {
        val fixtures = golden.getValue("canvasFixtures").jsonArray
        assertEquals(10, fixtures.size)
        var maxError = 0.0
        fixtures.forEach { f ->
            val o = f.jsonObject
            val base = o.str("base")
            val odd = o.str("odd")
            val dE = OkLab.deltaE100(base, odd)
            assertEquals("ref $base/$odd", o.num("ref"), round(dE, 2), 0.0)
            val err = abs(dE - o.num("canvas"))
            maxError = maxOf(maxError, err)
            assertTrue("canvas $base/$odd off by $err", err <= FIXTURE_TOLERANCE)
        }
        println("GOLDEN canvasFixtures: ${fixtures.size} reproduced, max |ΔE − canvas| = $maxError")
    }

    @Test
    fun tileSizesAt360And320() {
        for ((key, width) in listOf("tileDp360" to 360.0, "tileDp320" to 320.0)) {
            val table = golden.getValue(key).jsonObject
            assertEquals(listOf("2", "3", "4", "5", "6", "7", "8"), table.keys.toList())
            table.forEach { (n, v) ->
                assertEquals("$key[$n]", v.jsonPrimitive.double, round(GridGeometry.tileDp(n.toInt(), width), 2), 0.0)
            }
            println("GOLDEN $key: ${table.size} reproduced")
        }
    }

    @Test
    fun todaysHideBoards() {
        val hide = TodaysHide(generator)
        val days = golden.getValue("todaysHide").jsonObject
        assertEquals(listOf("20261203", "20270101"), days.keys.toList())
        days.forEach { (yyyymmdd, expected) ->
            val boards = hide.boards(yyyymmdd.toInt())
            assertBoards("todaysHide[$yyyymmdd]", expected.jsonArray, boards)
            boards.forEachIndexed { i, b -> assertEquals(TodaysHide.levelFor(i + 1), b.level) }
            println("GOLDEN todaysHide[$yyyymmdd]: ${boards.size} boards reproduced")
        }
    }

    @Test
    fun huntSeed42() {
        val expected = golden.getValue("huntSeed42").jsonArray
        val rng = SplitMix64(HUNT_SEED)
        val boards = expected.map { generator.makeBoard(rng, it.jsonObject.getValue("level").jsonPrimitive.int) }
        assertBoards("huntSeed42", expected, boards)
        println("GOLDEN huntSeed42: ${boards.size} boards reproduced (levels ${boards.map { it.level }})")
    }

    @Test
    fun tutorialBoardAndItsLayouts() {
        val tutorial = TutorialBoard(generator)
        for ((key, cvd) in listOf("tutorial" to false, "tutorial_cvd" to true)) {
            val expected = golden.getValue(key).jsonArray
            val boards = expected.indices.map { tutorial.board(layout = it, cvd = cvd) }
            assertBoards(key, expected, boards)
            boards.zipWithNext().forEach { (a, b) -> assertTrue("$key: a new layout moves the chameleon", a.oddIndex != b.oddIndex) }
            println("GOLDEN $key: ${boards.size} layouts reproduced (oddIndex ${boards.map { it.oddIndex }})")
        }
    }

    @Test
    fun todaysHideBoardsCvd() {
        val hide = TodaysHide(generator)
        val days = golden.getValue("todaysHide_cvd").jsonObject
        assertEquals(listOf("20261203", "20270101"), days.keys.toList())
        days.forEach { (yyyymmdd, expected) ->
            val boards = hide.boards(yyyymmdd.toInt(), cvd = true)
            assertBoards("todaysHide_cvd[$yyyymmdd]", expected.jsonArray, boards)
            println("GOLDEN todaysHide_cvd[$yyyymmdd]: ${boards.size} boards reproduced")
        }
    }

    @Test
    fun huntSeed42Cvd() {
        val expected = golden.getValue("huntSeed42_cvd").jsonArray
        val rng = SplitMix64(HUNT_SEED)
        val boards = expected.map { generator.makeBoard(rng, it.jsonObject.getValue("level").jsonPrimitive.int, cvd = true) }
        assertBoards("huntSeed42_cvd", expected, boards)
        println("GOLDEN huntSeed42_cvd: ${boards.size} boards reproduced")
    }

    /** cvd: ΔC = ΔH = 0 (lightness only), the same blend and the same chameleon tile as without cvd. */
    @Test
    fun cvdBoardsAreLightnessOnlySameBlendSamePosition() {
        val hide = TodaysHide(generator)
        val pairs = mutableListOf<Pair<Board, Board>>()
        for (day in listOf(20261203, 20270101, 20261211, 20270615)) pairs += hide.boards(day).zip(hide.boards(day, cvd = true))
        for (seed in 1L..40L) {
            val plain = SplitMix64(seed)
            val cvd = SplitMix64(seed)
            for (level in 1..45) pairs += generator.makeBoard(plain, level) to generator.makeBoard(cvd, level, cvd = true)
            assertEquals("seed $seed: rng ends at the same point", plain.next(), cvd.next())
        }
        var maxDc = 0.0
        var maxDh = 0.0
        var nonL = 0
        pairs.forEach { (plain, cvd) ->
            val where = "level ${plain.level} ${plain.base}/${plain.odd}"
            assertEquals(where, Channel.L, cvd.channel)
            assertEquals(where, plain.oddIndex, cvd.oddIndex)
            assertEquals(where, plain.blend, cvd.blend, 0.0)
            assertTrue(where, abs(cvd.deltaE100 - cvd.blend) <= TestContent.levels.verifyTolerance)
            if (plain.channel != Channel.L) nonL++ else assertEquals(where, plain, cvd)
            // ΔC and ΔH of the unrounded LCh shift are 0 by construction; on the 8-bit colours they
            // are rounding only: measure them.
            val (_, cb, hb) = lch(cvd.base)
            val (_, co, ho) = lch(cvd.odd)
            maxDc = maxOf(maxDc, abs(cb - co) * 100)
            maxDh = maxOf(maxDh, abs(2 * StrictMath.sqrt(cb * co) * StrictMath.sin(StrictMath.toRadians(hueDiff(hb, ho)) / 2)) * 100)
        }
        println("CVD: ${pairs.size} board pairs, $nonL with a C or H channel turned to L; max 8-bit ΔC×100 = $maxDc, ΔH×100 = $maxDh")
        assertTrue("non-L boards were tested", nonL > 50)
        assertTrue("ΔC after 8-bit rounding $maxDc", maxDc <= ROUNDING_DC_DH)
        assertTrue("ΔH after 8-bit rounding $maxDh", maxDh <= ROUNDING_DC_DH)
    }

    private fun lch(hex: String): Triple<Double, Double, Double> {
        val lab = OkLab.hexToLab(hex)
        return Triple(lab.l, StrictMath.hypot(lab.a, lab.b), StrictMath.toDegrees(StrictMath.atan2(lab.b, lab.a)))
    }

    private fun hueDiff(a: Double, b: Double): Double = ((a - b + 540.0) % 360.0) - 180.0

    private fun assertBoards(where: String, expected: List<JsonElement>, actual: List<Board>) {
        assertEquals("$where count", expected.size, actual.size)
        expected.zip(actual).forEachIndexed { i, (e, b) ->
            val o = e.jsonObject
            assertEquals("$where[$i] keys", BOARD_KEYS, o.keys)
            assertEquals("$where[$i].level", o.int("level"), b.level)
            assertEquals("$where[$i].grid", o.int("grid"), b.grid)
            assertEquals("$where[$i].blend", o.num("blend"), b.blend, 0.0)
            assertEquals("$where[$i].channel", o.str("channel"), b.channel.name)
            assertEquals("$where[$i].direction", o.int("direction"), b.direction)
            assertEquals("$where[$i].base", o.str("base"), b.base)
            assertEquals("$where[$i].odd", o.str("odd"), b.odd)
            assertEquals("$where[$i].deltaE", o.num("deltaE"), round(b.deltaE100, 3), 0.0)
            assertEquals("$where[$i].oddIndex", o.int("oddIndex"), b.oddIndex)
            assertEquals("$where[$i].timeS", o.int("timeS"), b.timeS)
            assertEquals("$where[$i].attempts", o.int("attempts"), b.attempts)
        }
    }

    private fun JsonObject.str(k: String) = getValue(k).jsonPrimitive.content
    private fun JsonObject.num(k: String) = (getValue(k) as JsonPrimitive).double
    private fun JsonObject.int(k: String) = getValue(k).jsonPrimitive.int

    private fun round(x: Double, digits: Int): Double = BigDecimal(x).setScale(digits, RoundingMode.HALF_EVEN).toDouble()

    private companion object {
        const val FIXTURE_TOLERANCE = 0.01

        /** ΔC×100 / ΔH×100 left by 8-bit rounding alone on an L-only board (one 8-bit step ≈ 0.4). */
        const val ROUNDING_DC_DH = 0.5
        const val HUNT_SEED = 42L
        val BOARD_KEYS = setOf(
            "level", "grid", "blend", "channel", "direction", "base", "odd", "deltaE", "oddIndex", "timeS", "attempts",
        )
    }
}
