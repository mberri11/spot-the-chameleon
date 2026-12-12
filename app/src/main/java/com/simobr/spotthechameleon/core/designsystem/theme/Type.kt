package com.simobr.spotthechameleon.core.designsystem.theme

import androidx.compose.runtime.Immutable
import androidx.compose.ui.text.PlatformTextStyle
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.Hyphens
import androidx.compose.ui.text.style.LineHeightStyle
import androidx.compose.ui.unit.sp
import com.simobr.spotthechameleon.R

/** DynaPuff: display, headings, numbers. One static weight (600). */
val DynaPuff = FontFamily(Font(R.font.dynapuff_semibold, FontWeight.SemiBold))

/** Albert Sans: everything else. Static TTFs per weight; a missing weight would be synthesised silently. */
val AlbertSans = FontFamily(
    Font(R.font.albert_sans_regular, FontWeight.Normal),
    Font(R.font.albert_sans_medium, FontWeight.Medium),
    Font(R.font.albert_sans_semibold, FontWeight.SemiBold),
    Font(R.font.albert_sans_bold, FontWeight.Bold),
)

/**
 * A family plus its natural line height in em: (hhea ascender − descender) / unitsPerEm of the
 * TTF. FontResolutionTest checks these numbers against the TTFs.
 */
enum class TypeFace(val family: FontFamily, val naturalEm: Float) {
    /** DynaPuff SemiBold: hhea 965 / −235, unitsPerEm 1000 → 1.2 em. */
    DynaPuff(com.simobr.spotthechameleon.core.designsystem.theme.DynaPuff, naturalEm = 1.2f),

    /** Albert Sans (all four weights): hhea 950 / −250, unitsPerEm 1000 → 1.2 em. */
    AlbertSans(com.simobr.spotthechameleon.core.designsystem.theme.AlbertSans, naturalEm = 1.2f),
}

/*
 * Line heights, fixed once here (the studio's rule, measured in LineHeightTest):
 * - Compose never draws a line shorter than the font's natural height unless the style asks for
 *   Mode.Tight, so a token below the natural height gets Center + Trim.Both + Mode.Tight.
 * - The default style trims a single line back to the natural height even when the token is
 *   taller, so tokens at or above the natural height get Center + Trim.None: the CSS line box.
 */

/** Token line height below the font's natural height: Center, Trim.Both, Mode.Tight. */
val TightLineHeight = LineHeightStyle(
    alignment = LineHeightStyle.Alignment.Center,
    trim = LineHeightStyle.Trim.Both,
    mode = LineHeightStyle.Mode.Tight,
)

/** Token line height at or above the natural height: Center, no trim (CSS line box). */
val TokenLineHeight = LineHeightStyle(
    alignment = LineHeightStyle.Alignment.Center,
    trim = LineHeightStyle.Trim.None,
)

/** True when [lineSp] is shorter than the natural line of [face] at [sizeSp]. */
fun isBelowNatural(face: TypeFace, sizeSp: Float, lineSp: Float): Boolean = lineSp < sizeSp * face.naturalEm

/** The line-height style for a token: tight only below the natural height. */
fun lineHeightStyleFor(face: TypeFace, sizeSp: Float, lineSp: Float): LineHeightStyle =
    if (isBelowNatural(face, sizeSp, lineSp)) TightLineHeight else TokenLineHeight

/** TOKENS.md: "Numbers in timers and counters use tabular figures." */
const val TABULAR_FIGURES = "tnum"

fun chameleonTextStyle(
    face: TypeFace,
    sizeSp: Float,
    weight: FontWeight,
    lineSp: Float,
    trackingSp: Float = 0f,
    tabular: Boolean = false,
): TextStyle = TextStyle(
    fontFamily = face.family,
    fontWeight = weight,
    fontSize = sizeSp.sp,
    lineHeight = lineSp.sp,
    letterSpacing = trackingSp.sp,
    fontFeatureSettings = if (tabular) TABULAR_FIGURES else null,
    platformStyle = PlatformTextStyle(includeFontPadding = false),
    lineHeightStyle = lineHeightStyleFor(face, sizeSp, lineSp),
)

/**
 * Type scale, exactly from TOKENS.md (sp, weight, line, tracking), then the component text
 * styles of the Components board (CSS font shorthand, e.g. "600 16px/20px" → 16 sp, line 20 sp).
 */
@Immutable
data class ChameleonTypography(
    // ---- Type scale (Tokens board) ----
    /** display · DynaPuff 600 · 32/38 ("Run over"). */
    val display: TextStyle = chameleonTextStyle(TypeFace.DynaPuff, 32f, FontWeight.SemiBold, 38f),
    /** headline · DynaPuff 600 · 28/34 ("Parson's chameleon"). */
    val headline: TextStyle = chameleonTextStyle(TypeFace.DynaPuff, 28f, FontWeight.SemiBold, 34f),
    /** title · DynaPuff 600 · 20/26 ("Level 12"). */
    val title: TextStyle = chameleonTextStyle(TypeFace.DynaPuff, 20f, FontWeight.SemiBold, 26f),
    /** button · DynaPuff 600 · 20/24 +0.5 ("START HUNTING"). */
    val button: TextStyle = chameleonTextStyle(TypeFace.DynaPuff, 20f, FontWeight.SemiBold, 24f, 0.5f),
    /** label · Albert Sans 600 · 16/22 ("Today's Hide · Day 41"). */
    val label: TextStyle = chameleonTextStyle(TypeFace.AlbertSans, 16f, FontWeight.SemiBold, 22f),
    /** body · Albert Sans 400 · 15/22 ("Find it before time runs out."). */
    val body: TextStyle = chameleonTextStyle(TypeFace.AlbertSans, 15f, FontWeight.Normal, 22f),
    /** caption · Albert Sans 500 · 12/16 ("levels cleared"). */
    val caption: TextStyle = chameleonTextStyle(TypeFace.AlbertSans, 12f, FontWeight.Medium, 16f),

    // ---- Component text (Components board CSS) ----
    /** Buttons (primary, reward, outline, tonal, disabled): 600 16px/20px. */
    val buttonLabel: TextStyle = chameleonTextStyle(TypeFace.AlbertSans, 16f, FontWeight.SemiBold, 20f),
    /** Text button "Home": 600 15px/20px. */
    val textButton: TextStyle = chameleonTextStyle(TypeFace.AlbertSans, 15f, FontWeight.SemiBold, 20f),
    /** Mode chips "Hunt" / "Speed · 40": 600 14px/20px. */
    val chip: TextStyle = chameleonTextStyle(TypeFace.AlbertSans, 14f, FontWeight.SemiBold, 20f),
    /** Toasts "Found in 4.2 s": 600 14px/20px. */
    val toast: TextStyle = chameleonTextStyle(TypeFace.AlbertSans, 14f, FontWeight.SemiBold, 20f),
    /** Crickets chip count: 700 15px/20px, tabular figures (a counter). */
    val cricketsCount: TextStyle = chameleonTextStyle(TypeFace.AlbertSans, 15f, FontWeight.Bold, 20f, tabular = true),

    // ---- Play screens (specs 06–12) ----
    /** Timer number "7.8 s": 700 16px/20px, tabular figures. */
    val timer: TextStyle = chameleonTextStyle(TypeFace.AlbertSans, 16f, FontWeight.Bold, 20f, tabular = true),
    /** "Tap the chameleon": 500 15px/20px, Ink 2. */
    val hint: TextStyle = chameleonTextStyle(TypeFace.AlbertSans, 15f, FontWeight.Medium, 20f),
    /** Play toasts "Found in 4.2 s" / "Not that one. 2 lives left.": 600 15px/20px (specs 09, 10). */
    val playToast: TextStyle = chameleonTextStyle(TypeFace.AlbertSans, 15f, FontWeight.SemiBold, 20f),

    // ---- Run over and the species sheet (specs 13, 14, 15) ----
    /** "It got away on level 17.": 500 16px/22px, Ink 2. */
    val lead: TextStyle = chameleonTextStyle(TypeFace.AlbertSans, 16f, FontWeight.Medium, 22f),
    /** "Your best: level 19 · eye 2.8": 400 13px/18px, Ink 2. */
    val note: TextStyle = chameleonTextStyle(TypeFace.AlbertSans, 13f, FontWeight.Normal, 18f),
    /** "NEW BEST" badge: 700 13px/16px. */
    val badge: TextStyle = chameleonTextStyle(TypeFace.AlbertSans, 13f, FontWeight.Bold, 16f),
    /** "NEW IN YOUR FIELD GUIDE": 700 12px/16px, letter-spacing .6px. */
    val overline: TextStyle = chameleonTextStyle(TypeFace.AlbertSans, 12f, FontWeight.Bold, 16f, 0.6f),
    /** Sheet title "Parson's chameleon": DynaPuff 600 26px/32px. */
    val sheetTitle: TextStyle = chameleonTextStyle(TypeFace.DynaPuff, 26f, FontWeight.SemiBold, 32f),
    /** Latin name: italic 400 15px/20px, Ink 2. */
    val latin: TextStyle = chameleonTextStyle(TypeFace.AlbertSans, 15f, FontWeight.Normal, 20f).copy(fontStyle = FontStyle.Italic),

    // ---- Share card (Store screenshots / 19 counter) ----
    /** Store screenshot headline: DynaPuff 600 30px/36px. */
    val poster: TextStyle = chameleonTextStyle(TypeFace.DynaPuff, 30f, FontWeight.SemiBold, 36f),
    /** Big counter (19 "17 / 20"): DynaPuff 600 64px/70px. */
    val posterNumber: TextStyle = chameleonTextStyle(TypeFace.DynaPuff, 64f, FontWeight.SemiBold, 70f),

    // ---- Today's Hide (specs 16, 17, 18; Store 4) ----
    /** 16 rule text "12 seconds each, one tap per board": 400 15px/21px. */
    val rule: TextStyle = chameleonTextStyle(TypeFace.AlbertSans, 15f, FontWeight.Normal, 21f),
    /** 16 rule badge "20": 700 15px/20px. */
    val ruleNumber: TextStyle = chameleonTextStyle(TypeFace.AlbertSans, 15f, FontWeight.Bold, 20f, tabular = true),
    /** 16 "Streak: 5 days" / Store 4 "Streak 6 days": 600 15px/20px. */
    val streak: TextStyle = chameleonTextStyle(TypeFace.AlbertSans, 15f, FontWeight.SemiBold, 20f),
    /** 17 "14 / 20": 700 16px/20px, tabular figures (a counter). */
    val boardCount: TextStyle = chameleonTextStyle(TypeFace.AlbertSans, 16f, FontWeight.Bold, 20f, tabular = true),
    /** 18 "Next hide in 6 h 12 min": 500 14px/20px, Ink 2. */
    val nextHide: TextStyle = chameleonTextStyle(TypeFace.AlbertSans, 14f, FontWeight.Medium, 20f),
    /** Store 4 score "17": DynaPuff 600 56px/60px (" / 20" at 24px). */
    val posterScore: TextStyle = chameleonTextStyle(TypeFace.DynaPuff, 56f, FontWeight.SemiBold, 60f),
    /** Store 4 " / 20" inside [posterScore]: 24px (only its size is used, as a span). */
    val posterScoreOf: TextStyle = chameleonTextStyle(TypeFace.DynaPuff, 24f, FontWeight.SemiBold, 60f),

    // ---- Field Guide, species detail, sheets (specs 19–22, 25) ----
    /** 19 "Field Guide": DynaPuff 600 24px/30px. */
    val screenTitle: TextStyle = chameleonTextStyle(TypeFace.DynaPuff, 24f, FontWeight.SemiBold, 30f),
    /** 19 "7 / 24 found": 600 15/20, tabular figures. */
    val counter: TextStyle = chameleonTextStyle(TypeFace.AlbertSans, 15f, FontWeight.SemiBold, 20f, tabular = true),
    /** 19 cell name "Veiled chameleon": 600 12px/15px. */
    val cellName: TextStyle = chameleonTextStyle(TypeFace.AlbertSans, 12f, FontWeight.SemiBold, 15f),
    /** 19 cell condition "Level 3": 500 11px/14px. */
    val cellCond: TextStyle = chameleonTextStyle(TypeFace.AlbertSans, 11f, FontWeight.Medium, 14f),
    /** 20 fact value "Up to 50 cm"; 21 earn rows: 600 15/20 (earn rows 500, values 700). */
    val fact: TextStyle = chameleonTextStyle(TypeFace.AlbertSans, 15f, FontWeight.SemiBold, 20f),
    val earn: TextStyle = chameleonTextStyle(TypeFace.AlbertSans, 15f, FontWeight.Medium, 20f),
    val earnValue: TextStyle = chameleonTextStyle(TypeFace.AlbertSans, 15f, FontWeight.Bold, 20f, tabular = true),
    /** 21 "crickets" under the balance: 500 14/20. */
    val balanceLabel: TextStyle = chameleonTextStyle(TypeFace.AlbertSans, 14f, FontWeight.Medium, 20f),
    /** 21 video card "+10": 700 16/22. */
    val labelValue: TextStyle = chameleonTextStyle(TypeFace.AlbertSans, 16f, FontWeight.Bold, 22f, tabular = true),
    /** 25 "Check your connection and try again in a bit.": 400 14/20. */
    val small: TextStyle = chameleonTextStyle(TypeFace.AlbertSans, 14f, FontWeight.Normal, 20f),
    /** 22 "14 of 40 crickets" / "26 to go": 600 14/20, tabular figures. */
    val progress: TextStyle = chameleonTextStyle(TypeFace.AlbertSans, 14f, FontWeight.SemiBold, 20f, tabular = true),

    // ---- Onboarding (specs 01, 02) ----
    /** 01 / 02 heading: DynaPuff 600 30/36. */
    val onboardTitle: TextStyle = chameleonTextStyle(TypeFace.DynaPuff, 30f, FontWeight.SemiBold, 36f),
    /** 01 body: Albert Sans 400 16/24. */
    val onboardBody: TextStyle = chameleonTextStyle(TypeFace.AlbertSans, 16f, FontWeight.Normal, 24f),
    /** 01 / 02 Skip, Show me: Albert Sans 600 14/20. */
    val onboardLink: TextStyle = chameleonTextStyle(TypeFace.AlbertSans, 14f, FontWeight.SemiBold, 20f),
    /** 02 swatch labels "Level 1 · 24": Albert Sans 600 12/16. */
    val swatchLabel: TextStyle = chameleonTextStyle(TypeFace.AlbertSans, 12f, FontWeight.SemiBold, 16f),

    // ---- Settings (spec 23) ----
    /** 23 row subtitle "Pops, chirps and jungle ambience" and "Version 1.0.0": 400 12/16. */
    val rowSub: TextStyle = chameleonTextStyle(TypeFace.AlbertSans, 12f, FontWeight.Normal, 16f),
) {
    /** Every style by name, for the line-height and font-resolution tests. */
    fun all(): Map<String, TextStyle> = linkedMapOf(
        "display" to display, "headline" to headline, "title" to title, "button" to button,
        "label" to label, "body" to body, "caption" to caption,
        "buttonLabel" to buttonLabel, "textButton" to textButton, "chip" to chip, "toast" to toast,
        "cricketsCount" to cricketsCount,
        "timer" to timer, "hint" to hint, "playToast" to playToast,
        "lead" to lead, "note" to note, "badge" to badge, "overline" to overline, "sheetTitle" to sheetTitle, "latin" to latin,
        "poster" to poster, "posterNumber" to posterNumber,
        "rule" to rule, "ruleNumber" to ruleNumber, "streak" to streak, "boardCount" to boardCount,
        "nextHide" to nextHide, "posterScore" to posterScore, "posterScoreOf" to posterScoreOf,
        "screenTitle" to screenTitle, "counter" to counter, "cellName" to cellName, "cellCond" to cellCond, "fact" to fact,
        "earn" to earn, "earnValue" to earnValue, "balanceLabel" to balanceLabel, "labelValue" to labelValue, "small" to small,
        "progress" to progress, "rowSub" to rowSub,
    )
}

/**
 * A species name (15, 19, 20; P10 fixes): automatic hyphenation, so a long name such as
 * "Flap-necked chameleon" breaks at its hyphen instead of mid-word when the line is short
 * (320 dp, font scale 1.3).
 */
fun TextStyle.speciesName(): TextStyle = copy(hyphens = Hyphens.Auto)
