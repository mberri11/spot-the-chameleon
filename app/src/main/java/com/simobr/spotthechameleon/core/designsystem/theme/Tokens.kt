package com.simobr.spotthechameleon.core.designsystem.theme

import androidx.compose.animation.core.CubicBezierEasing
import androidx.compose.animation.core.Easing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.runtime.Immutable
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp

/*
 * Tokens from design/TOKENS.md (Tokens board) plus the exact component numbers of the
 * Components board (design/source/chameleon_design.html, section "components"). UI code takes
 * every dp, radius, duration and alpha from here; nothing is typed inline in a composable.
 */

/** TOKENS.md: space 4 · 8 · 12 · 16 · 20 · 24, screen margins, safe zones, min touch. */
@Immutable
object ChameleonSpacing {
    val s4: Dp = 4.dp
    val s8: Dp = 8.dp
    val s12: Dp = 12.dp
    val s16: Dp = 16.dp
    val s20: Dp = 20.dp
    val s24: Dp = 24.dp

    /** screen margin 16 (cards) / 24 (text). */
    val screenMarginCards: Dp = 16.dp
    val screenMarginText: Dp = 24.dp

    /** safe top 32, safe bottom 24: nothing tappable there. */
    val safeTop: Dp = 32.dp
    val safeBottom: Dp = 24.dp

    /** min touch 48 × 48. */
    val touchMin: Dp = 48.dp
}

/** TOKENS.md radii. radius.full (buttons) is a pill: use CircleShape / [ChameleonShapes.full]. */
@Immutable
object ChameleonRadii {
    /** radius.sm 8 (chips). */
    val sm: Dp = 8.dp
    /** radius.md 14–16 (rows, icons): 14 is the toast on the Components board. */
    val md: Dp = 14.dp
    val mdLarge: Dp = 16.dp
    /** radius.lg 20 (cards). */
    val lg: Dp = 20.dp
    /** radius.xl 28 (sheets, header). */
    val xl: Dp = 28.dp

    // Components board
    /** Timer bar: 10 dp high, radius 5. */
    val timerBar: Dp = 5.dp
    /** Reveal shards: border-radius 3px. */
    val shard: Dp = 3.dp
}

/**
 * Elevation. TOKENS.md names one shadow: "Jungle dark · Pressed, button shadow". The only place
 * the kit draws it is the START HUNTING hero button (05, 26): `box-shadow: 0 2px 0 #155C39`, a
 * solid offset with no blur. No other surface in the kit has a shadow; nothing uses
 * Modifier.shadow (no blurred shadow anywhere in TOKENS.md).
 */
@Immutable
object ChameleonElevation {
    val flat: Dp = 0.dp
    /** Hero button: solid Jungle dark, y 2 dp, blur 0. */
    val buttonShadow: Dp = 2.dp
}

/** Border widths from the Components board. */
@Immutable
object ChameleonBorders {
    /** Outline button: 1.5px solid Jungle. */
    val outlineButton: Dp = 1.5.dp
    /** Locked / unselected chip: 1px solid Outline. */
    val chip: Dp = 1.dp
    /** "Focus: 3 dp #10261A ring offset 2 dp." */
    val focusRing: Dp = 3.dp
    val focusRingOffset: Dp = 2.dp
    /** Wrong-tap shake marks: 2.5 (non-scaling stroke). */
    val shakeMark: Dp = 2.5.dp
}

/** Alphas used by the design (rgba() values and opacity on the Components board). */
@Immutable
object ChameleonAlpha {
    /** Wrong tile: inset Tongue @ 30 % ("rgba(255,79,139,.30)"). */
    const val wrongTileOverlay = 0.30f
    /** Found: the chameleon's tile stays at opacity .35 under the chameleon. */
    const val revealedTile = 0.35f
    /** Wrong-tap shake marks: Ink, stroke-opacity .55. */
    const val shakeMark = 0.55f
    /**
     * Bark texture: black scale strokes. The source draws stroke-opacity .11; the board note
     * says "12% black". The drawn value (.11) is used.
     */
    const val barkStroke = 0.11f
    /** Blossom speckle: 30 % white / 9 % black. */
    const val speckleWhite = 0.30f
    const val speckleBlack = 0.09f
}

/** Motion tokens. "Remove animations" (system animator scale 0) makes every duration 0. */
@Immutable
data class ChameleonMotion(val reduced: Boolean = false) {
    /** "Press: scale .97, 100 ms, + darker fill." */
    val press: Int get() = d(100)
    /** short 200 · medium 300 · long 500. */
    val short: Int get() = d(200)
    val medium: Int get() = d(300)
    val long: Int get() = d(500)

    /**
     * Loading spinner: one full turn, linear (Simo's value from the studio's previous app). The Chameleon
     * Components board has no loading state yet, so nothing uses it.
     */
    val spinnerTurn: Int get() = d(900)

    /** 00 splash exit: icon scale 1 → 1.12 + fade, 250 ms, emphasized accelerate (the next screen fades in [medium]). */
    val splashIconExit: Int get() = d(250)

    private fun d(ms: Int) = if (reduced) 0 else ms

    companion object {
        /** Bézier control points (x1, y1, x2, y2), shared by Compose easings and platform interpolators. */
        val emphasizedDecelerateCurve: FloatArray get() = floatArrayOf(0.05f, 0.7f, 0.1f, 1f)
        val emphasizedAccelerateCurve: FloatArray get() = floatArrayOf(0.3f, 0f, 0.8f, 0.15f)

        /** emphasized decel 0.05,0.7,0.1,1. */
        val emphasizedDecelerate: Easing = emphasizedDecelerateCurve.let { CubicBezierEasing(it[0], it[1], it[2], it[3]) }
        /** emphasized accel 0.3,0,0.8,0.15. */
        val emphasizedAccelerate: Easing = emphasizedAccelerateCurve.let { CubicBezierEasing(it[0], it[1], it[2], it[3]) }
        /** standard 0.2,0,0,1. */
        val standard: Easing = CubicBezierEasing(0.2f, 0f, 0f, 1f)
        /** overshoot 0.34,1.56,0.64,1. */
        val overshoot: Easing = CubicBezierEasing(0.34f, 1.56f, 0.64f, 1f)
        /** Timer bar drains linearly (06 caption). */
        val timer: Easing = LinearEasing
        val spinner: Easing = LinearEasing

        /** Pressed button scale. */
        const val pressedScale = 0.97f

        /** 00 splash exit: icon grows to 1.12 while it fades. */
        const val splashIconExitScale = 1.12f
    }
}

/** Component sizes and insets, exactly as on the Components board. */
@Immutable
object ChameleonSizes {
    // Icons (UI icon set: 24 dp, 2 dp stroke)
    val icon: Dp = 24.dp
    val buttonIcon: Dp = 22.dp
    val heroIcon: Dp = 24.dp
    val chipIcon: Dp = 18.dp
    val cricketIcon: Dp = 20.dp

    // Buttons
    val buttonMinHeight: Dp = 56.dp
    val heroMinHeight: Dp = 64.dp
    val textButtonMinHeight: Dp = 48.dp
    val buttonGap: Dp = 10.dp
    /** 26 (font 1.3×) gives the hero button "padding: 8px 16px"; used on every button so text never touches the pill. */
    val buttonPaddingH: Dp = 16.dp

    // Lives
    val lifeIcon: Dp = 24.dp
    val livesGap: Dp = 2.dp

    // Timer bar
    val timerBarHeight: Dp = 10.dp

    // Crickets chip: 36 dp visual, 48 dp touch (05 caption)
    val cricketsChipHeight: Dp = 36.dp
    val cricketsChipPaddingStart: Dp = 10.dp
    val cricketsChipPaddingEnd: Dp = 14.dp
    val cricketsChipGap: Dp = 6.dp

    // Toast
    val toastPaddingV: Dp = 8.dp
    val toastPaddingH: Dp = 14.dp

    // Mode chip
    val chipHeight: Dp = 32.dp
    val chipPaddingStart: Dp = 8.dp
    val chipPaddingEnd: Dp = 12.dp
    val chipGap: Dp = 6.dp

    // Navigation bar (05 spec): item icon 24, label 12/16; 26: "Field Guide" → "Guide" at font ≥ 1.3× and width < 360 dp.
    val navShortLabelBelowWidth: Dp = 360.dp
    const val NAV_SHORT_LABEL_FONT_SCALE = 1.3f

    // Board (LOGIC L3: 6 dp gap)
    val boardGap: Dp = 6.dp
    /** Wrong-tap shake marks overhang the tile by 12 dp on each side. */
    val shakeMarkOverhang: Dp = 12.dp
    /** Tile hit nudge: translateX(-5px) rotate(-5deg). */
    val wrongTileNudge: Dp = (-5).dp
    /** Reveal shard: max(6 dp, 20 % of the tile). */
    val shardMin: Dp = 6.dp
    /** Revealed chameleon width: 2.3 × tile, clamped to 110…200 dp. */
    val revealArtMin: Dp = 110.dp
    val revealArtMax: Dp = 200.dp
}

/**
 * Tile and board geometry from the Board template (design source) and TOKENS.md. Fractions are of
 * the tile size t = (board − gap · (n − 1)) / n.
 */
@Immutable
object ChameleonTileGeometry {
    /** TOKENS.md "tile = 22% of tile size" (Leaf). */
    const val radiusFraction = 0.22f
    /** Bark tiles: the Board template and spec 10 use 20 % (r = 12.2 at t = 60.8). */
    const val barkRadiusFraction = 0.20f
    /** Blossom: CSS border-radius "46% 54% 42% 58% / 52% 44% 56% 48%" (horizontal / vertical). */
    val blossomHorizontal = floatArrayOf(0.46f, 0.54f, 0.42f, 0.58f)
    val blossomVertical = floatArrayOf(0.52f, 0.44f, 0.56f, 0.48f)
    /** Bark: "3 × 5 repeats per tile". */
    const val barkRepeatsX = 3
    const val barkRepeatsY = 5
    /** Blossom speckle: 2 × 2 repeats per tile. */
    const val speckleRepeats = 2
    /** Wrong tap: rotate(-5deg). */
    const val wrongTileRotation = -5f
    /** Eye peek: 62 % of the tile, raised by 42 % of its own size. */
    const val peekFraction = 0.62f
    const val peekRaise = 0.42f
    /** Shards: 20 % of the tile; (dx, dy) in tiles and rotation in degrees, from the Board template. */
    const val shardFraction = 0.2f
    val shards: List<Triple<Float, Float, Float>> = listOf(
        Triple(-0.35f, -0.1f, 20f),
        Triple(1.05f, 0.05f, -25f),
        Triple(-0.2f, 0.95f, 35f),
        Triple(0.95f, 0.9f, -15f),
    )
    /** Revealed chameleon: width 2.3 t; left = centre − 0.42 w; top = 0.6 t − 0.92 h. */
    const val revealWidthFraction = 2.3f
    const val revealLeftFraction = 0.42f
    const val revealTopTileFraction = 0.6f
    const val revealTopArtFraction = 0.92f
}
