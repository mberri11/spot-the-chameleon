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
    /** 15: species art panel, border-radius 24px (source). */
    val sheetArt: Dp = 24.dp
    /** 15: sheet drag handle 32 × 4, radius 2. */
    val sheetHandle: Dp = 2.dp
    /** 14: confetti piece rx 2 (source svg). */
    val confetti: Dp = 2.dp
    /** 18: result squares, border-radius 6px. */
    val resultSquare: Dp = 6.dp
    /** Store 4 (Hide share card): panel radius 24, squares radius 5. */
    val hideCardPanel: Dp = 24.dp
    val hideCardSquare: Dp = 5.dp
    /** 21, 22: the 56 dp sheet badge (cricket / bolt), radius 18. */
    val sheetBadge: Dp = 18.dp
    /** 22: crickets progress bar 8 dp, radius 4. */
    val unlockBar: Dp = 4.dp
    /** 20: the art header's bottom corners, radius 28 (= xl). */
    val speciesHeader: Dp = 28.dp
    /** 05 Field Guide card progress bar: 6 dp tall, radius 3. */
    val guideBar: Dp = 3.dp
    /** 01 / 02 page dots: border-radius 4px. */
    val pageDot: Dp = 4.dp
    /** 02 swatches: border-radius 8px. */
    val swatch: Dp = 8.dp
    /** 02 Next: border-radius 24px on a 48 dp pill. */
    val onboardNext: Dp = 24.dp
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
    /** 15: sheet scrim rgba(16,38,26,.55) = Ink at 55 %. */
    const val scrim = 0.55f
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

    /** 02: heading + pairs fade in [medium], 150 ms after the reveal ends. */
    val tutorialCopyDelay: Int get() = d(150)

    // Play (captions 01, 06, 09–12)
    /** 01/06: tiles pop in row by row, scale 0.8 → 1, 250 ms each, 40 ms stagger, emphasized decelerate. */
    val tilePopIn: Int get() = d(250)
    val tilePopStagger: Int get() = d(40)
    /** 09: the 500 ms sequence: shards 0–200 ms, chameleon pop 250 ms from 100 ms, tongue 150 ms from 350 ms. */
    val revealShards: Int get() = d(200)
    val revealPopDelay: Int get() = d(100)
    val revealPop: Int get() = d(250)
    val revealTongueDelay: Int get() = d(350)
    val revealTongue: Int get() = d(150)
    /** 10: shake ±5 dp, 3 cycles, 300 ms; heart wobble 250 ms; eye peek 400 ms. */
    val wrongShake: Int get() = d(300)
    val lifeLost: Int get() = d(250)
    val eyePeek: Int get() = d(400)
    /** 12: chosen tiles fade to grey in random order over 300 ms. */
    val squintFade: Int get() = d(300)
    /** 11: bar pulses opacity 1 → .6, 500 ms, each second (reduced motion: colour change only). */
    val timerPulse: Int get() = d(500)

    // Run over (captions 13, 14, 15)
    /** 13: chameleon slides up 24 dp + fade, 300 ms. */
    val runOverEnter: Int get() = d(300)
    /** 13: stats count up 500 ms, 80 ms stagger. */
    val statCount: Int get() = d(500)
    val statStagger: Int get() = d(80)
    /** 14: badge scales 0 → 1.1 → 1, 350 ms. */
    val badgePop: Int get() = d(350)
    /** 14: confetti gravity fall 1600 ms (reduced motion: no confetti). */
    val confettiFall: Int get() = d(1600)
    /** 15: chameleon drops onto the branch, 250 ms overshoot. */
    val speciesDrop: Int get() = d(250)

    // Today's Hide (captions 16, 18)
    /** 16: "shared-axis Z from the Home card, 300 ms". */
    val sharedAxisZ: Int get() = d(300)
    /** 18: squares fill left to right, 30 ms stagger; each fill takes [short]. */
    val resultSquareStagger: Int get() = d(30)

    // Home (caption 05)
    /** 05: crickets +n: the chip scales 1 → 1.15 → 1 in 300 ms (overshoot); the number counts up 400 ms. */
    val cricketsPop: Int get() = d(300)
    val cricketsCount: Int get() = d(400)

    // Field Guide (captions 19, 20)
    /** 19: tab switch fade-through 200 ms. */
    val fadeThrough: Int get() = d(200)
    /** 20: container transform from the grid cell, 350 ms emphasized. */
    val containerTransform: Int get() = d(350)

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

        /**
         * Material shared axis Z (caption 16): forward, the new screen grows 0.8 → 1 while the old
         * one grows 1 → 1.1; back reverses it. The old screen fades out over the first 35 % of the
         * duration, the new one fades in over the rest.
         */
        const val sharedAxisSmall = 0.8f
        const val sharedAxisLarge = 1.1f
        const val sharedAxisFadeSplit = 0.35f

        /**
         * Material fade-through (caption 19): the old content fades out over the first 35 % of the
         * duration ([sharedAxisFadeSplit]); the new one fades in and grows 0.92 → 1 over the rest.
         */
        const val fadeThroughFrom = 0.92f

        /** 05: crickets chip peak scale. */
        const val cricketsPopPeak = 1.15f

        /** 01/06: tile pop-in starts at 0.8. */
        const val tilePopFrom = 0.8f
        /** 09: chameleon pops 0.4 → 1.08 → 1. */
        const val revealPopFrom = 0.4f
        const val revealPopPeak = 1.08f
        /** Choreography (not on the board): the pop reaches 1.08 60 % of the way through its 250 ms. */
        const val revealPopPeakAt = 0.6f
        /** 10: 3 shake cycles; heart wobble scale 1.2, −8°. */
        const val wrongShakeCycles = 3
        const val lifeLostScale = 1.2f
        const val lifeLostRotation = -8f
        /** 11: bar opacity dips to .6. */
        const val timerPulseAlpha = 0.6f
        /** 14: badge peak scale 1.1; choreography (not on the board): the peak at 60 % of the 350 ms. */
        const val badgePopPeak = 1.1f
        const val badgePopPeakAt = 0.6f
        /** 14: 40 confetti pieces. */
        const val confettiCount = 40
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

    // Navigation bar (specs 05 / 19 / 23): 88 dp as drawn, the system navigation inset added below it.
    // Each item: a 64 × 32 pill (radius 16) 12 dp from the top, 24 dp icon, 12/16 label 4 dp under the pill.
    // 26: "Field Guide" → "Guide" at font ≥ 1.3× and width < 360 dp.
    val navBarHeight: Dp = 88.dp
    val navItemTop: Dp = 12.dp
    val navPillWidth: Dp = 64.dp
    val navPillHeight: Dp = 32.dp
    val navLabelTop: Dp = 4.dp
    val navShortLabelBelowWidth: Dp = 360.dp
    const val NAV_SHORT_LABEL_FONT_SCALE = 1.3f

    // 05 Home (spec 05): header content-height on Jungle (radius 28 at the bottom), then a column of
    // cards 16 dp in, 12 dp apart.
    val homeTitlePaddingStart: Dp = 20.dp
    val homeTitlePaddingEnd: Dp = 16.dp
    val homeTitleRowHeight: Dp = 56.dp
    val homeHeroTop: Dp = 4.dp
    val homeHeroWidth: Dp = 270.dp
    val homeBestTop: Dp = 8.dp
    val homeHeaderBottom: Dp = 16.dp
    /** Header leaves: 120 dp at top 40, 20 dp past the right edge; 96 dp at top 96, 24 dp past the left. */
    val homeLeafLarge: Dp = 120.dp
    val homeLeafLargeTop: Dp = 40.dp
    val homeLeafLargeOverhang: Dp = 20.dp
    val homeLeafSmall: Dp = 96.dp
    val homeLeafSmallTop: Dp = 96.dp
    val homeLeafSmallOverhang: Dp = 24.dp
    val homeGap: Dp = 12.dp
    val homeChipGap: Dp = 8.dp
    /** Today's Hide card: padding 12 (16 at the start), 44 dp Sun badge, Play pill 40 dp tall, 18 dp in. */
    val homeCardPadding: Dp = 12.dp
    val homeCardPaddingStart: Dp = 16.dp
    val homeHideBadge: Dp = 44.dp
    val homeHideTextGap: Dp = 2.dp
    val homePlayHeight: Dp = 40.dp
    val homePlayPaddingH: Dp = 18.dp
    /** Field Guide card: padding 14 / 12 (16 at the start), 10 dp between rows, 6 dp bar, 52 dp thumbnails. */
    val homeGuidePaddingV: Dp = 14.dp
    val homeGuideGap: Dp = 10.dp
    val homeGuideHeaderGap: Dp = 8.dp
    val homeGuideChevron: Dp = 20.dp
    val homeGuideBar: Dp = 6.dp
    val homeThumbGap: Dp = 8.dp
    val homeThumbHeight: Dp = 52.dp
    val homeThumbArt: Dp = 56.dp

    // 23 Settings (spec 23): title block padding 32 / 20 / 4; cards 16 dp in, 16 dp apart.
    val settingsTitleBottom: Dp = 4.dp
    val settingsGap: Dp = 16.dp
    val settingsToggleRowHeight: Dp = 80.dp
    val settingsLinkRowHeight: Dp = 56.dp
    val settingsRowPaddingH: Dp = 16.dp
    val settingsRowGap: Dp = 14.dp
    val settingsIcon: Dp = 22.dp
    val settingsEndIcon: Dp = 18.dp
    val settingsDivider: Dp = 1.dp
    val dialogGap: Dp = 12.dp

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
    /** 09: shards fly out 12 dp. */
    val shardFlight: Dp = 12.dp

    // Play screens (specs 06–12, 360 × 800 dp frames)
    /** LOGIC L3: board = min(width, height available) − 32 dp: a 16 dp panel inset on each side. */
    val boardInset: Dp = 16.dp
    /** LOGIC L3: touch target = tile + 3 dp each side (half the gap). */
    val tileTouchOutset: Dp = 3.dp
    /** Top bar [0,32 360x56]: 8 dp side padding, ✕ 48 dp, title, lives box. */
    val playTopBarHeight: Dp = 56.dp
    val playTopBarStart: Dp = 8.dp
    /** Lives box [248,48 104x24]: hearts end 8 dp inside it, 16 dp from the screen edge. */
    val playLivesBox: Dp = 104.dp
    /** Timer row [0,88 360x44]: 20 dp icon at x 20, bar from x 52 to 280, number box 48 dp ending 20 dp from the edge. */
    val playTimerRowHeight: Dp = 44.dp
    val playTimerRowPadding: Dp = 20.dp
    val timerIcon: Dp = 20.dp
    val playTimerGap: Dp = 12.dp
    val playTimerLabelWidth: Dp = 48.dp
    /** Hint / toast row [0,492 360x64]: content 16 dp from its top. */
    val playHintHeight: Dp = 64.dp
    val playHintTop: Dp = 16.dp
    /** Bottom row [0,720 360x56]: Squint button, 12 dp, crickets chip 40 dp tall. */
    val playBottomRowHeight: Dp = 56.dp
    val playBottomGap: Dp = 12.dp
    val playCricketsChipHeight: Dp = 40.dp
    /** Play toast padding (specs 09, 10: 129 × 40 around 97 × 18 text with line 20): 16 / 10. */
    val playToastPaddingH: Dp = 16.dp
    val playToastPaddingV: Dp = 10.dp
    /** Pause cover icon: no frame draws the cover; 48 dp chosen in the P06 review (not from the design). */
    val pauseCoverIcon: Dp = 48.dp
    // Run over 13 / 14 (source CSS)
    /** 13: chameleon art width 200 (viewBox 226 × 90 with the tongue). */
    val runOverArt: Dp = 200.dp
    /** 13: 8 dp column gap + 8 dp h3 margin above the title. */
    val runOverTitleTop: Dp = 16.dp
    /** 13: stats grid gap 8, padding 24 above. */
    val statsGap: Dp = 8.dp
    val statsTop: Dp = 24.dp
    /** 13: stat card padding 14 × 8, value/label gap 2. */
    val statPaddingV: Dp = 14.dp
    val statPaddingH: Dp = 8.dp
    val statGap: Dp = 2.dp
    /** 14: gold ring inset 0 0 0 2px Sun. */
    val statRing: Dp = 2.dp
    /** 13: "Your best" line padding 12 above. */
    val bestLineTop: Dp = 12.dp
    /** 13: the share icon row padding 0 8. */
    val runOverTopBarEnd: Dp = 8.dp
    /** 14: badge height 32, padding 0 12, gap 6, star 18. */
    val badgePaddingH: Dp = 12.dp
    val badgeGap: Dp = 6.dp
    /** 13: the chameleon slides up 24 dp (also the 15 drop height; the 15 caption gives none). */
    val runOverSlide: Dp = 24.dp
    /** 14: confetti piece 10 × 6 (source svg). */
    val confettiWidth: Dp = 10.dp
    val confettiHeight: Dp = 6.dp

    // 15 sheet (source CSS)
    /** Drag handle 32 × 4, 12 dp from the top. */
    val sheetHandleWidth: Dp = 32.dp
    val sheetHandleHeight: Dp = 4.dp
    val sheetHandleTop: Dp = 12.dp
    /** Art panel: margin 20 above, padding 24 above and below; art 250 × 96. */
    val sheetArtTop: Dp = 20.dp
    val sheetArtPadding: Dp = 24.dp
    val sheetArtWidth: Dp = 250.dp
    /** Text block: padding 20 above, 6 dp gaps, body margin 6 more. */
    val sheetTextTop: Dp = 20.dp
    val sheetTextGap: Dp = 6.dp
    /** Buttons: padding 24 above and below (bottom = safe bottom), gap 10. */
    val sheetButtonsTop: Dp = 24.dp
    val sheetBottom: Dp = 24.dp

    // Share card (no design frame; built from the Store 1 screenshot layout, 1080 × 1920 shown 360 × 640)
    val shareCardWidth: Dp = 360.dp
    val shareCardHeight: Dp = 640.dp
    /** Store 1: padding 40 16 0, gap 28. */
    val shareCardTop: Dp = 40.dp
    val shareCardGap: Dp = 28.dp
    /** 05 Home draws the equipped chameleon on its branch at w 270. */
    val shareCardArt: Dp = 270.dp
    /** App icon on the card: the launcher layers (108) shown through their 72 dp safe zone. */
    val shareCardIcon: Dp = 48.dp

    /** Squint button icon (specs 06, 12: 24 dp). */
    val squintIcon: Dp = 24.dp

    // Today's Hide (specs 16, 17, 18)
    /** 17: "14 / 20" box [244,50 108×20] in place of the lives; the text ends 11 dp inside it. */
    val playProgressBox: Dp = 108.dp
    val playProgressEnd: Dp = 11.dp
    /** 16: rule rows: 40 dp Leaf-tint circle, 22 dp icon, 14 dp to the text. */
    val hideRuleBadge: Dp = 40.dp
    val hideRuleIcon: Dp = 22.dp
    val hideRuleGap: Dp = 14.dp
    /** 16: streak row: label, 10 dp, seven 14 dp dots 4 dp apart. */
    val streakGap: Dp = 10.dp
    val streakDot: Dp = 14.dp
    val streakDotGap: Dp = 4.dp
    /** 18: 20 result squares in 10 columns, 6 dp apart, 20 dp below "chameleons found". */
    val resultSquaresTop: Dp = 20.dp
    val resultSquareGap: Dp = 6.dp
    /** 18: "Missed boards …" 10 dp under the squares; "Next hide in …" 12 dp above the buttons. */
    val missedTop: Dp = 10.dp
    val nextHideBottom: Dp = 12.dp
    /** 18: score block 8 dp under the top bar, 4 dp between the score and its label. */
    val scoreTop: Dp = 8.dp
    /** 18 score line "17 / 20": the "/ 20" span stretches the 70 dp line to 83 dp (spec 18 [121,96 117x83]). */
    val scoreLine: Dp = 83.dp
    val scoreGap: Dp = 4.dp
    /** Store 4 (Hide share card): padding 40 24, gap 24; panel padding 24 × 20, gap 14; squares 5 dp apart. */
    val hideCardGap: Dp = 24.dp
    val hideCardPanelPaddingV: Dp = 24.dp
    val hideCardPanelPaddingH: Dp = 20.dp
    val hideCardPanelGap: Dp = 14.dp
    val hideCardSquareGap: Dp = 5.dp

    // 19 Field Guide (spec 19)
    /** Header [20,32 320x56] (title 24/30, counter on the right), the chips (48 dp touch row) under it, grid from y 136. */
    val guideMarginH: Dp = 20.dp
    val guideHeaderHeight: Dp = 56.dp
    val guideChipsGap: Dp = 8.dp
    /** Grid: 3 columns (4 at ≥ 600 dp), cells 104 × 116, 8 dp apart, 16 dp side margin, 8 dp top padding. */
    val guideCellHeight: Dp = 116.dp
    val guideCellGap: Dp = 8.dp
    val guideGridTop: Dp = 8.dp
    val guideWideBreakpoint: Dp = 600.dp
    /** Cell: art 84 × 44 box 10 dp in; name box 30 dp (two lines) 4 dp under it; the condition 4 dp under that. */
    val guideCellPadding: Dp = 10.dp
    val guideCellArtWidth: Dp = 84.dp
    val guideCellArtHeight: Dp = 44.dp
    val guideCellNameTop: Dp = 4.dp
    val guideCellNameHeight: Dp = 30.dp
    val guideCellNamePaddingH: Dp = 6.dp
    val guideCellCondTop: Dp = 4.dp
    /** Equipped cell: 2 dp Jungle ring inside the cell. */
    val guideEquippedRing: Dp = 2.dp

    // 20 Species detail (spec 20)
    /** Art header: 243 dp from the top (behind the status bar), back button row at 32, art 290 × 111 at y 104. */
    val speciesHeaderHeight: Dp = 243.dp
    val speciesArtTop: Dp = 16.dp
    val speciesArtWidth: Dp = 290.dp
    /** 28 dp under the art the header ends (243 = 32 + 56 + 16 + 111 + 28). */
    val speciesArtBottom: Dp = 28.dp
    /** Name 24 dp under the header, latin 6 dp under the name; fact rows 20 dp under the latin, 60 dp tall, 8 dp apart. */
    val speciesNameTop: Dp = 24.dp
    val speciesLatinTop: Dp = 6.dp
    val speciesFactsTop: Dp = 20.dp
    val speciesFactHeight: Dp = 60.dp
    val speciesFactGap: Dp = 8.dp
    val speciesFactPaddingH: Dp = 16.dp
    /** P11 fixes: the card grows with its text (font 1.3 × 320 dp), 12 dp above and below it. */
    val speciesFactPaddingV: Dp = 12.dp
    val speciesFactIcon: Dp = 22.dp
    val speciesFactTextStart: Dp = 14.dp

    // 21 / 22 / 25 sheets (specs 21, 22, 25)
    /** Badge 56 dp with a 30 dp icon, 21 dp under the handle; balance 14 dp right of it. */
    val sheetBadgeSize: Dp = 56.dp
    val sheetBadgeIcon: Dp = 30.dp
    val sheetBadgeTop: Dp = 21.dp
    val sheetBalanceGap: Dp = 14.dp
    /** 21: the line 12 dp under the header; the video card 20 dp under it; the card padding 16, its button 48 dp, 12 dp under the title row. */
    val sheetBodyTop: Dp = 12.dp
    val sheetCardTop: Dp = 20.dp
    val sheetCardPadding: Dp = 16.dp
    val sheetCardIconGap: Dp = 12.dp
    val sheetCardButtonTop: Dp = 12.dp
    val sheetCardButtonHeight: Dp = 48.dp
    /** 25: the no-video line 12 dp under its title row, the button 12 dp under the line. */
    val sheetCardLineTop: Dp = 12.dp
    /** 21: "ALSO EARN" 20 dp under the card; rows 20 dp tall, 12 dp apart, the first 12 dp under the overline. */
    val sheetEarnTop: Dp = 20.dp
    val sheetEarnGap: Dp = 12.dp
    /** 22: title 10 dp under the badge, body 10 dp under the title; progress 20 dp under the body (bar 8 dp, 8 dp under its row); buttons 24 dp under the bar, 10 dp apart. */
    val sheetTitleTop: Dp = 10.dp
    val sheetTextTopGap: Dp = 10.dp
    val unlockProgressTop: Dp = 20.dp
    val unlockBarHeight: Dp = 8.dp
    val unlockBarTop: Dp = 8.dp
    val unlockButtonsTop: Dp = 24.dp
    /** 22: lock icon 20 dp in the Unlock button. */
    val unlockIcon: Dp = 20.dp

    // Onboarding 01 / 02 (specs + source: padding 32 0 24, Skip row padding 0 8, text padding 8 24 20|16)
    /** The Skip row: 8 dp from the screen edges; Skip / Show me pad their 14/20 label 16 dp (48 dp tall). */
    val onboardTopRowPaddingH: Dp = 8.dp
    val onboardLinkPaddingH: Dp = 16.dp
    val onboardTextTop: Dp = 8.dp
    /** 01: heading → body 10 dp, 20 dp under the body; 02: 16 dp under the heading. */
    val onboardTextGap: Dp = 10.dp
    val onboardTextBottom: Dp = 20.dp
    val tutorialTitleBottom: Dp = 16.dp
    /** Bottom row: dots 24 dp from the left; Show me ends 16 dp from the right, Next 24 dp. */
    val onboardBottomStart: Dp = 24.dp
    val onboardBottomEndLink: Dp = 16.dp
    val onboardBottomEndButton: Dp = 24.dp
    /** Next: 48 dp pill, label padded 24 dp. */
    val onboardNextPaddingH: Dp = 24.dp
    /** Page dots: 8 dp, the current one 24 × 8, 8 dp apart. */
    val pageDot: Dp = 8.dp
    val pageDotCurrent: Dp = 24.dp
    val pageDotGap: Dp = 8.dp
    /** 02 "It gets harder every level": 20 dp under the board, 14 dp to the pairs. */
    val tutorialSectionTop: Dp = 20.dp
    val tutorialSectionGap: Dp = 14.dp
    /** 02 swatch pairs: 12 dp apart (wrap below 84 dp each), two 36 dp swatches 4 dp apart, label 6 dp under. */
    val swatchPairGap: Dp = 12.dp
    val swatchPairMinWidth: Dp = 84.dp
    val swatchGap: Dp = 4.dp
    val swatchHeight: Dp = 36.dp
    val swatchLabelGap: Dp = 6.dp
    /** 02: heading + pairs slide up 16 dp as they fade in. */
    val tutorialCopySlide: Dp = 16.dp
}

/**
 * Tile and board geometry from the Board template (design source) and TOKENS.md. Fractions are of
 * the tile size t = (board − gap · (n − 1)) / n.
 */
@Immutable
/**
 * 14 confetti flight. The caption gives the count (40), the fall (1600 ms, gravity) and the origin
 * (the chameleon); the source svg gives size 10 × 6, rx 2, scale .9–1.6 and the four colours. The
 * spread, lift and gravity below are not in the design (chosen so the pieces cover the screen as in
 * the 14 frame and leave it by the end of the fall). Fractions of the screen; time 0..1.
 */
object ChameleonConfetti {
    const val spreadX = 0.6f
    const val liftMin = 0.3f
    const val liftMax = 0.9f
    const val gravity = 3.6f
    const val scaleMin = 0.9f
    const val scaleMax = 1.6f
    /** Turns of spin over the fall. */
    const val spinTurns = 2f
    /** Fixed seed: the burst looks the same every time (SplitMix64, core/domain). */
    const val SEED = 14L
}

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
    /** art_tongue: the tongue starts at x 170 of 226 (path "M184 73", group translateX −14); it flicks from there. */
    const val tongueRootFraction = 170f / 226f
    /** Kit decision: the species drawable takes 182 / 226 of the tongue art's width, left-aligned. */
    const val tongueSpeciesWidthFraction = 182f / 226f

    /**
     * Branch (kit decision, P07 review): art_branch (264 × 92 u) behind the species, left = species
     * left − 26 u, top = species top, where u = species width / 182.
     */
    const val branchSpeciesUnits = 182f
    const val branchLeft = 26f
    const val branchWidth = 264f
    const val branchHeight = 92f

    /** 15: the art box is the viewBox −4 26 250 96 (branch art, not in the kit); the species (182 × 90) sits at x 14. */
    const val sheetArtAspect = 250f / 96f
    const val sheetSpeciesX = 18f / 250f
    const val sheetSpeciesWidth = 182f / 250f
}
