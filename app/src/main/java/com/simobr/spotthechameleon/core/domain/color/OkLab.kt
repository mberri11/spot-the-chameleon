package com.simobr.spotthechameleon.core.domain.color

import kotlin.math.abs

/** A colour in OKLab (Björn Ottosson). */
data class Lab(val l: Double, val a: Double, val b: Double)

/** Linear-light sRGB, components nominally in 0..1. */
data class LinearRgb(val r: Double, val g: Double, val b: Double)

/**
 * OKLab / OKLCh colour math, a line-by-line port of tools/ref/chameleon_ref.py.
 *
 * Every transcendental call goes through [StrictMath] (fdlibm): its results are fixed by spec, so
 * a board is the same colour on every device. Degrees and radians use one multiplication by a
 * constant, like Python's math.degrees / math.radians.
 */
object OkLab {
    private const val DEG_TO_RAD = Math.PI / 180.0
    private const val RAD_TO_DEG = 180.0 / Math.PI
    private const val CHANNEL_MAX = 255

    fun srgbToLinear(c: Double): Double =
        if (c <= 0.04045) c / 12.92 else StrictMath.pow((c + 0.055) / 1.055, 2.4)

    fun linearToSrgb(c: Double): Double =
        if (c <= 0.0031308) 12.92 * c else 1.055 * StrictMath.pow(c, 1 / 2.4) - 0.055

    fun linearToOklab(rgb: LinearRgb): Lab {
        val (r, g, b) = rgb
        val l = cbrt(0.4122214708 * r + 0.5363325363 * g + 0.0514459929 * b)
        val m = cbrt(0.2119034982 * r + 0.6806995451 * g + 0.1073969566 * b)
        val s = cbrt(0.0883024619 * r + 0.2817188376 * g + 0.6299787005 * b)
        return Lab(
            0.2104542553 * l + 0.7936177850 * m - 0.0040720468 * s,
            1.9779984951 * l - 2.4285922050 * m + 0.4505937099 * s,
            0.0259040371 * l + 0.7827717662 * m - 0.8086757660 * s,
        )
    }

    fun oklabToLinear(lab: Lab): LinearRgb {
        val (lL, a, b) = lab
        val l = StrictMath.pow(lL + 0.3963377774 * a + 0.2158037573 * b, 3.0)
        val m = StrictMath.pow(lL - 0.1055613458 * a - 0.0638541728 * b, 3.0)
        val s = StrictMath.pow(lL - 0.0894841775 * a - 1.2914855480 * b, 3.0)
        return LinearRgb(
            4.0767416621 * l - 3.3077115913 * m + 0.2309699292 * s,
            -1.2684380046 * l + 2.6097574011 * m - 0.3413193965 * s,
            -0.0041960863 * l - 0.7034186147 * m + 1.7076147010 * s,
        )
    }

    /** OKLCh → OKLab, hue in degrees. */
    fun lchToLab(l: Double, c: Double, hDeg: Double): Lab {
        val h = hDeg * DEG_TO_RAD
        return Lab(l, c * StrictMath.cos(h), c * StrictMath.sin(h))
    }

    fun degrees(rad: Double): Double = rad * RAD_TO_DEG

    fun inGamut(rgb: LinearRgb, eps: Double = GAMUT_EPS): Boolean =
        listOf(rgb.r, rgb.g, rgb.b).all { it >= -eps && it <= 1 + eps }

    /** OKLab → "#RRGGBB": clamp in sRGB, round half to even (Python round()) to 8 bits. */
    fun labToHex(lab: Lab): String {
        val rgb = oklabToLinear(lab)
        val bytes = listOf(rgb.r, rgb.g, rgb.b).map { c ->
            val v = linearToSrgb(c).coerceIn(0.0, 1.0)
            Math.rint(v * CHANNEL_MAX).toInt()
        }
        return bytes.joinToString(separator = "", prefix = "#") { it.toString(16).uppercase().padStart(2, '0') }
    }

    fun hexToLab(hex: String): Lab {
        require(HEX.matches(hex)) { "not a #RRGGBB colour: $hex" }
        val c = (0 until 3).map { i -> hex.substring(1 + 2 * i, 3 + 2 * i).toInt(16) / CHANNEL_MAX.toDouble() }
        return linearToOklab(LinearRgb(srgbToLinear(c[0]), srgbToLinear(c[1]), srgbToLinear(c[2])))
    }

    /**
     * Blend: ΔE in OKLab × 100 between two 8-bit hex colours (what the phone shows). The sum of
     * squares uses Neumaier summation, as Python 3.12+ sum() does in the reference.
     */
    fun deltaE100(hex1: String, hex2: String): Double {
        val p = hexToLab(hex1)
        val q = hexToLab(hex2)
        val sum = neumaierSum(sq(p.l - q.l), sq(p.a - q.a), sq(p.b - q.b))
        return 100 * StrictMath.sqrt(sum)
    }

    fun isHex(s: String): Boolean = HEX.matches(s)

    private val HEX = Regex("#[0-9A-Fa-f]{6}")

    /** Tolerance of the in-gamut test on linear RGB (reference: in_gamut eps). */
    const val GAMUT_EPS = 1e-6

    private fun sq(x: Double) = x * x

    private fun cbrt(v: Double): Double = Math.copySign(StrictMath.pow(abs(v), 1.0 / 3), v)

    private fun neumaierSum(vararg xs: Double): Double {
        var sum = 0.0
        var c = 0.0
        for (x in xs) {
            val t = sum + x
            c += if (abs(sum) >= abs(x)) (sum - t) + x else (x - t) + sum
            sum = t
        }
        return if (c != 0.0 && c.isFinite()) sum + c else sum
    }
}
