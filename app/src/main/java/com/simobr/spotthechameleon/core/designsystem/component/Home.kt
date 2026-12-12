package com.simobr.spotthechameleon.core.designsystem.component

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.keyframes
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.union
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import com.simobr.spotthechameleon.R
import com.simobr.spotthechameleon.core.designsystem.theme.ChameleonColors
import com.simobr.spotthechameleon.core.designsystem.theme.ChameleonMotion
import com.simobr.spotthechameleon.core.designsystem.theme.ChameleonTheme
import com.simobr.spotthechameleon.core.domain.content.SpeciesArt
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.launch

/**
 * 05 header, content height on Jungle with a radius-28 bottom: the two source leaves behind, the
 * title row ([title], DynaPuff 20/26 white, wraps at 320 dp / 1.3×) with the crickets chip, the
 * equipped species on its branch (270 dp), the [best] line (600 14/20 Leaf tint) when there is one.
 */
@Composable
fun HomeHeader(
    title: String,
    crickets: Int,
    onCrickets: () -> Unit,
    equipped: SpeciesArt?,
    best: String?,
    modifier: Modifier = Modifier,
) {
    val sizes = ChameleonTheme.sizes
    val top = WindowInsets.safeDrawing.union(WindowInsets(top = ChameleonTheme.spacing.safeTop)).only(WindowInsetsSides.Top + WindowInsetsSides.Horizontal)
    Box(modifier.fillMaxWidth().clip(ChameleonTheme.shapes.homeHeader).background(ChameleonColors.Jungle)) {
        Image(
            painterResource(R.drawable.art_home_leaf_large),
            contentDescription = null,
            modifier = Modifier
                .align(Alignment.TopEnd)
                .offset(x = sizes.homeLeafLargeOverhang, y = sizes.homeLeafLargeTop)
                .size(sizes.homeLeafLarge),
        )
        Image(
            painterResource(R.drawable.art_home_leaf_small),
            contentDescription = null,
            modifier = Modifier
                .offset(x = -sizes.homeLeafSmallOverhang, y = sizes.homeLeafSmallTop)
                .size(sizes.homeLeafSmall),
        )
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            modifier = Modifier.fillMaxWidth().windowInsetsPadding(top).padding(bottom = sizes.homeHeaderBottom),
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = sizes.homeTitleRowHeight)
                    .padding(start = sizes.homeTitlePaddingStart, end = sizes.homeTitlePaddingEnd),
            ) {
                Text(
                    title,
                    style = ChameleonTheme.type.title,
                    color = ChameleonColors.Card,
                    modifier = Modifier.weight(1f).semantics { heading() },
                )
                PoppingCricketsChip(crickets, onCrickets)
            }
            if (equipped != null) {
                SpeciesOnBranch(equipped, Modifier.padding(top = sizes.homeHeroTop).width(sizes.homeHeroWidth))
            }
            if (best != null) {
                Text(
                    best,
                    style = ChameleonTheme.type.chip,
                    color = ChameleonColors.LeafTint,
                    textAlign = TextAlign.Center,
                    modifier = Modifier.padding(top = sizes.homeBestTop, start = ChameleonTheme.spacing.screenMarginCards, end = ChameleonTheme.spacing.screenMarginCards),
                )
            }
        }
    }
}

/**
 * 05 crickets chip (36 dp visual, 48 dp touch → 21). When the balance grows while it is on screen
 * ("Crickets +n"): the chip scales 1 → 1.15 → 1 in 300 ms (overshoot) and the number counts up in
 * 400 ms. Reduced motion: the new number at once.
 */
@Composable
fun PoppingCricketsChip(count: Int, onClick: () -> Unit, modifier: Modifier = Modifier) {
    val motion = ChameleonTheme.motion
    var shown by remember { mutableIntStateOf(count) }
    val scale = remember { Animatable(1f) }
    LaunchedEffect(count) {
        val from = shown
        if (count <= from || motion.reduced) {
            shown = count
            return@LaunchedEffect
        }
        val pop = motion.cricketsPop
        scale.snapTo(1f)
        coroutineScope {
            launch {
                scale.animateTo(1f, keyframes {
                    durationMillis = pop
                    ChameleonMotion.cricketsPopPeak at pop / 2 using ChameleonMotion.overshoot
                })
            }
            val counter = Animatable(from.toFloat())
            counter.animateTo(count.toFloat(), tween(motion.cricketsCount, easing = ChameleonMotion.standard)) { shown = value.toInt() }
            shown = count
        }
    }
    Box(
        contentAlignment = Alignment.Center,
        modifier = modifier
            .heightIn(min = ChameleonTheme.spacing.touchMin)
            .graphicsLayer {
                scaleX = scale.value
                scaleY = scale.value
            },
    ) {
        CricketsChip(count = shown, onClick = onClick)
    }
}

/**
 * 05 Today's Hide card: white, radius 20, padding 12 (16 at the start); the 44 dp Sun badge with the
 * calendar, [title] (600 16/22) over [subtitle] (400 13/18 Ink 2), and the Leaf "Play" pill when
 * [play] is set. The whole card is one button ([description]). At 320 dp / 1.3× the pill wraps
 * under the text (26).
 */
@Composable
fun HideCard(title: String, subtitle: String, play: String?, description: String, onClick: () -> Unit, modifier: Modifier = Modifier) {
    val sizes = ChameleonTheme.sizes
    val type = ChameleonTheme.type
    FlowRow(
        horizontalArrangement = Arrangement.spacedBy(sizes.homeGap),
        verticalArrangement = Arrangement.spacedBy(sizes.homeGap, Alignment.CenterVertically),
        itemVerticalAlignment = Alignment.CenterVertically,
        modifier = modifier
            .fillMaxWidth()
            .clip(ChameleonTheme.shapes.lg)
            .background(ChameleonColors.Card)
            .clickable(onClick = onClick)
            .clearAndSetSemantics {
                contentDescription = description
                role = Role.Button
            }
            .padding(start = sizes.homeCardPaddingStart, top = sizes.homeCardPadding, end = sizes.homeCardPadding, bottom = sizes.homeCardPadding),
    ) {
        // 26: at 320 dp / 1.3× the text takes the whole line, so the Play pill wraps under it.
        val textWidth = if (isCompactEdge()) Modifier.fillMaxWidth() else Modifier.weight(1f)
        Row(horizontalArrangement = Arrangement.spacedBy(sizes.homeGap), verticalAlignment = Alignment.CenterVertically, modifier = textWidth) {
            Box(
                contentAlignment = Alignment.Center,
                modifier = Modifier.size(sizes.homeHideBadge).clip(ChameleonTheme.shapes.md).background(ChameleonColors.Sun),
            ) {
                ChameleonIcon(R.drawable.ic_calendar, contentDescription = null, tint = ChameleonColors.Ink)
            }
            Column(verticalArrangement = Arrangement.spacedBy(sizes.homeHideTextGap), modifier = Modifier.weight(1f)) {
                Text(title, style = type.label, color = ChameleonColors.Ink)
                Text(subtitle, style = type.note, color = ChameleonColors.Ink2)
            }
        }
        if (play != null) {
            Box(
                contentAlignment = Alignment.Center,
                modifier = Modifier
                    .heightIn(min = sizes.homePlayHeight)
                    .clip(ChameleonTheme.shapes.lg)
                    .background(ChameleonColors.Leaf)
                    .padding(horizontal = sizes.homePlayPaddingH),
            ) {
                Text(play, style = type.chip, color = ChameleonColors.Ink)
            }
        }
    }
}

/** One 05 Field Guide thumbnail: a found species' [art] on its [tint], or an empty slot (art null). */
data class GuideThumb(val art: SpeciesArt?, val tint: Color)

/**
 * 05 Field Guide card: white, radius 20; "Field Guide" (600 16/22) with [count] (600 14/20 Jungle)
 * and a chevron; the 6 dp progress bar ([fraction] in Jungle on the disabled-fill track); the four
 * [thumbs] (52 dp, radius 14, 8 dp apart, art 56 dp wide). One button ([description]) → 19.
 */
@Composable
fun GuideCard(title: String, count: String, fraction: Float, thumbs: List<GuideThumb>, description: String, onClick: () -> Unit, modifier: Modifier = Modifier) {
    val sizes = ChameleonTheme.sizes
    val type = ChameleonTheme.type
    Column(
        verticalArrangement = Arrangement.spacedBy(sizes.homeGuideGap),
        modifier = modifier
            .fillMaxWidth()
            .clip(ChameleonTheme.shapes.lg)
            .background(ChameleonColors.Card)
            .clickable(onClick = onClick)
            .clearAndSetSemantics {
                contentDescription = description
                role = Role.Button
            }
            .padding(start = sizes.homeCardPaddingStart, top = sizes.homeGuidePaddingV, end = sizes.homeCardPadding, bottom = sizes.homeGuidePaddingV),
    ) {
        Row(horizontalArrangement = Arrangement.spacedBy(sizes.homeGuideHeaderGap), verticalAlignment = Alignment.CenterVertically) {
            Text(title, style = type.label, color = ChameleonColors.Ink, modifier = Modifier.weight(1f))
            Text(count, style = type.progress, color = ChameleonColors.Jungle)
            ChameleonIcon(R.drawable.ic_chevron, contentDescription = null, tint = ChameleonColors.Ink2, size = sizes.homeGuideChevron)
        }
        Box(
            Modifier
                .fillMaxWidth()
                .height(sizes.homeGuideBar)
                .clip(ChameleonTheme.shapes.homeGuideBar)
                .background(ChameleonColors.DisabledFill),
        ) {
            Box(
                Modifier
                    .fillMaxHeight()
                    .fillMaxWidth(fraction.coerceIn(0f, 1f))
                    .clip(ChameleonTheme.shapes.homeGuideBar)
                    .background(ChameleonColors.Jungle),
            )
        }
        Row(horizontalArrangement = Arrangement.spacedBy(sizes.homeThumbGap)) {
            thumbs.forEach { thumb ->
                Box(
                    contentAlignment = Alignment.Center,
                    modifier = Modifier.weight(1f).height(sizes.homeThumbHeight).clip(ChameleonTheme.shapes.md).background(thumb.tint),
                ) {
                    if (thumb.art != null) {
                        ChameleonArt(
                            palette = thumb.art.palette(),
                            pattern = thumb.art.chameleonPattern(),
                            contentDescription = null,
                            modifier = Modifier.width(sizes.homeThumbArt),
                        )
                    }
                }
            }
        }
    }
}
