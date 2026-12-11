package com.simobr.spotthechameleon.core.designsystem.component

import androidx.annotation.DrawableRes
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.requiredSize
import androidx.compose.foundation.layout.size
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.layout.layout
import androidx.compose.ui.unit.Constraints
import kotlin.math.roundToInt
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.Dp
import com.simobr.spotthechameleon.core.designsystem.theme.ChameleonColors
import com.simobr.spotthechameleon.core.designsystem.theme.ChameleonTheme
import com.simobr.spotthechameleon.core.domain.hide.StreakDot

/**
 * 16 rule row: a 40 dp Leaf-tint circle holding [number] (700 15/20 Jungle) or a 22 dp Jungle
 * [icon], 14 dp, then [text] (400 15/21 Ink), centred on each other.
 */
@Composable
fun HideRule(text: String, modifier: Modifier = Modifier, number: String? = null, @DrawableRes icon: Int? = null) {
    val sizes = ChameleonTheme.sizes
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(sizes.hideRuleGap),
        modifier = modifier,
    ) {
        Box(
            contentAlignment = Alignment.Center,
            modifier = Modifier
                .size(sizes.hideRuleBadge)
                .background(ChameleonColors.LeafTint, ChameleonTheme.shapes.full),
        ) {
            if (number != null) Text(number, style = ChameleonTheme.type.ruleNumber, color = ChameleonColors.Jungle)
            if (icon != null) ChameleonIcon(icon, contentDescription = null, tint = ChameleonColors.Jungle, size = sizes.hideRuleIcon)
        }
        Text(text, style = ChameleonTheme.type.rule, color = ChameleonColors.Ink, modifier = Modifier.weight(1f))
    }
}

/** 16 streak row: the label, then 7 dots (14 dp, 4 dp apart): Jungle played, grey missed, Sun today. */
@Composable
fun StreakRow(label: String, dots: List<StreakDot>, description: String, modifier: Modifier = Modifier) {
    val sizes = ChameleonTheme.sizes
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(sizes.streakGap),
        modifier = modifier,
    ) {
        Text(label, style = ChameleonTheme.type.streak, color = ChameleonColors.Ink)
        Row(
            horizontalArrangement = Arrangement.spacedBy(sizes.streakDotGap),
            modifier = Modifier.clearAndSetSemantics { contentDescription = description },
        ) {
            dots.forEach { dot ->
                Box(
                    Modifier
                        .size(sizes.streakDot)
                        .background(
                            when (dot) {
                                StreakDot.PLAYED -> ChameleonColors.Jungle
                                StreakDot.MISSED -> ChameleonColors.StreakDotMissed
                                StreakDot.TODAY -> ChameleonColors.Sun
                            },
                            ChameleonTheme.shapes.full,
                        ),
                )
            }
        }
    }
}

/**
 * 18 / Hide share card: one square per board in [columns] columns, [gap] apart, radius [radius].
 * Found = [found], else [missed]. [fill] (ms since the screen entered, read in the draw phase)
 * fills the found squares left to right: square i starts at i × [staggerMs] and takes [fillMs].
 */
@Composable
fun ResultSquares(
    results: List<Boolean>,
    total: Int,
    description: String,
    modifier: Modifier = Modifier,
    columns: Int = RESULT_COLUMNS,
    gap: Dp = ChameleonTheme.sizes.resultSquareGap,
    radius: Dp = ChameleonTheme.radii.resultSquare,
    found: Color = ChameleonColors.Jungle,
    missed: Color = ChameleonColors.ResultMissed,
    fill: () -> Float = { Float.MAX_VALUE },
    staggerMs: Int = 0,
    fillMs: Int = 0,
) {
    val rows = (total + columns - 1) / columns
    Canvas(
        modifier
            .fillMaxWidth()
            .layout { measurable, constraints ->
                // Square cells: side = (W − gap·(c−1)) / c; height = rows · side + gap · (rows − 1).
                val w = constraints.maxWidth
                val g = gap.roundToPx()
                val side = (w - g * (columns - 1)).toFloat() / columns
                val h = (side * rows + g * (rows - 1)).roundToInt()
                val placeable = measurable.measure(Constraints.fixed(w, h))
                layout(w, h) { placeable.place(0, 0) }
            }
            .clearAndSetSemantics { contentDescription = description },
    ) {
        val g = gap.toPx()
        val side = (size.width - g * (columns - 1)) / columns
        val r = CornerRadius(radius.toPx())
        val elapsed = fill()
        for (i in 0 until total) {
            val start = (i * staggerMs).toFloat()
            val t = if (fillMs <= 0) (if (elapsed >= start) 1f else 0f) else ((elapsed - start) / fillMs).coerceIn(0f, 1f)
            val color = if (results.getOrNull(i) == true) lerp(missed, found, t) else missed
            drawRoundRect(
                color,
                topLeft = Offset((side + g) * (i % columns), (side + g) * (i / columns)),
                size = Size(side, side),
                cornerRadius = r,
            )
        }
    }
}

/** "17 / 20": the score in [style], " / 20" at [ofSize] in Ink 2 (18: 64 / 28; Store 4: 56 / 24). */
@Composable
fun ScoreText(score: String, of: String, style: TextStyle, ofStyle: TextStyle, modifier: Modifier = Modifier) {
    val text: AnnotatedString = buildAnnotatedString {
        append(score)
        withStyle(SpanStyle(fontSize = ofStyle.fontSize, color = ChameleonColors.Ink2)) { append(of) }
    }
    Text(text, style = style, color = ChameleonColors.Ink, textAlign = TextAlign.Center, maxLines = 1, modifier = modifier)
}

/**
 * Today's Hide share card, 360 × 640 dp (1080 × 1920 px at 3×). No design frame: the Store 4
 * screenshot layout (Ink background, the white DynaPuff headline, a Surface panel with "TODAY'S
 * HIDE · DAY 41", the score, the 20 squares and the streak) with the app footer of the "my eye"
 * card (icon + name + "on Google Play") in place of Store 4's caption.
 */
@Composable
fun HideShareCard(
    title: String,
    overline: String,
    score: String,
    of: String,
    results: List<Boolean>,
    total: Int,
    squaresDescription: String,
    streak: String,
    appName: String,
    store: String,
    modifier: Modifier = Modifier,
) {
    val sizes = ChameleonTheme.sizes
    val spacing = ChameleonTheme.spacing
    val type = ChameleonTheme.type
    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(sizes.hideCardGap),
        // The fixed size comes first, so a caller's draw modifier (the offscreen record) sees 360 × 640.
        modifier = Modifier
            .requiredSize(sizes.shareCardWidth, sizes.shareCardHeight)
            .then(modifier)
            .background(ChameleonColors.Ink)
            .padding(top = sizes.shareCardTop, bottom = sizes.shareCardTop, start = spacing.screenMarginText, end = spacing.screenMarginText),
    ) {
        Text(title, style = type.poster, color = ChameleonColors.Card, textAlign = TextAlign.Center)
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(sizes.hideCardPanelGap),
            modifier = Modifier
                .fillMaxWidth()
                .background(ChameleonColors.Surface, ChameleonTheme.shapes.hideCardPanel)
                .padding(horizontal = sizes.hideCardPanelPaddingH, vertical = sizes.hideCardPanelPaddingV),
        ) {
            Text(overline, style = type.overline, color = ChameleonColors.Jungle, textAlign = TextAlign.Center)
            ScoreText(score, of, type.posterScore, type.posterScoreOf)
            ResultSquares(
                results = results,
                total = total,
                description = squaresDescription,
                gap = sizes.hideCardSquareGap,
                radius = ChameleonTheme.radii.hideCardSquare,
            )
            Text(streak, style = type.streak, color = ChameleonColors.Ink)
        }
        Spacer(Modifier.weight(1f))
        ShareCardFooter(appName, store)
    }
}

/** Squares per row on 18 and the Hide share card (source: grid-template-columns: repeat(10, …)). */
const val RESULT_COLUMNS = 10
