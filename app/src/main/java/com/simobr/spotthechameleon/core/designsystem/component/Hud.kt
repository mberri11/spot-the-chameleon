package com.simobr.spotthechameleon.core.designsystem.component

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.ProgressBarRangeInfo
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.progressBarRangeInfo
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import com.simobr.spotthechameleon.R
import com.simobr.spotthechameleon.core.designsystem.theme.ChameleonColors
import com.simobr.spotthechameleon.core.designsystem.theme.ChameleonTheme

/** HUD · lives: [max] hearts, 24 dp, 2 dp apart. Full = Tongue fill; lost = #9AA79D outline. */
@Composable
fun LivesRow(lives: Int, max: Int, modifier: Modifier = Modifier) {
    val description = pluralStringResource(R.plurals.ds_lives_left, lives, lives, max)
    Row(
        horizontalArrangement = Arrangement.spacedBy(ChameleonTheme.sizes.livesGap),
        modifier = modifier.clearAndSetSemantics { contentDescription = description },
    ) {
        repeat(max) { i ->
            val full = i < lives
            ChameleonIcon(
                R.drawable.ic_heart,
                contentDescription = null,
                tint = if (full) ChameleonColors.Tongue else ChameleonColors.LifeEmpty,
                size = ChameleonTheme.sizes.lifeIcon,
                filled = full,
            )
        }
    }
}

/**
 * HUD · timer bar: 10 dp, radius 5, track #DCE3D2. Fill Jungle; Tongue when [low] (≤ 3 s, LOGIC).
 * [fraction] is time left / board time.
 */
@Composable
fun TimerBar(fraction: Float, low: Boolean, modifier: Modifier = Modifier) {
    val shape = RoundedCornerShape(ChameleonTheme.radii.timerBar)
    val value = fraction.coerceIn(0f, 1f)
    Box(
        modifier = modifier
            .height(ChameleonTheme.sizes.timerBarHeight)
            .clip(shape)
            .background(ChameleonColors.TimerTrack)
            .semantics { progressBarRangeInfo = ProgressBarRangeInfo(value, 0f..1f) },
    ) {
        Box(
            Modifier
                .fillMaxWidth(value)
                .fillMaxHeight()
                .clip(shape)
                .background(if (low) ChameleonColors.Tongue else ChameleonColors.Jungle),
        )
    }
}

/**
 * HUD · crickets chip: 36 dp visual (48 dp touch), radius full, Sun, 20 dp cricket icon, count
 * 700 15/20 with tabular figures. Tap opens the crickets sheet (21).
 */
@Composable
fun CricketsChip(count: Int, onClick: (() -> Unit)?, modifier: Modifier = Modifier) {
    val sizes = ChameleonTheme.sizes
    val description = pluralStringResource(R.plurals.ds_crickets, count, count)
    Row(
        horizontalArrangement = Arrangement.spacedBy(sizes.cricketsChipGap),
        verticalAlignment = Alignment.CenterVertically,
        modifier = modifier
            .clip(ChameleonTheme.shapes.full)
            .background(ChameleonColors.Sun)
            .then(if (onClick != null) Modifier.clickable(role = Role.Button, onClick = onClick) else Modifier)
            .clearAndSetSemantics { contentDescription = description }
            .height(sizes.cricketsChipHeight)
            .padding(start = sizes.cricketsChipPaddingStart, end = sizes.cricketsChipPaddingEnd),
    ) {
        ChameleonIcon(R.drawable.ic_cricket, contentDescription = null, tint = ChameleonColors.Ink, size = sizes.cricketIcon)
        Text(count.toString(), style = ChameleonTheme.type.cricketsCount, color = ChameleonColors.Ink)
    }
}

/** HUD · toast tones. */
enum class ToastTone {
    /** "Found in 4.2 s": Leaf tint, ink. */
    Success,

    /** "Not that one. 2 lives left.": #FFE0EB, #8A1240. */
    Error,
}

/** HUD · toast: padding 8/14, radius 14, 600 14/20. Announced politely. */
@Composable
fun ChameleonToast(text: String, tone: ToastTone, modifier: Modifier = Modifier) {
    val success = tone == ToastTone.Success
    Box(
        modifier = modifier
            .clip(ChameleonTheme.shapes.md)
            .background(if (success) ChameleonColors.LeafTint else ChameleonColors.ErrorToastFill)
            .semantics { liveRegion = LiveRegionMode.Polite }
            .padding(horizontal = ChameleonTheme.sizes.toastPaddingH, vertical = ChameleonTheme.sizes.toastPaddingV),
    ) {
        Text(
            text,
            style = ChameleonTheme.type.toast,
            color = if (success) ChameleonColors.Ink else ChameleonColors.ErrorToastText,
        )
    }
}

/** HUD · mode chips. */
enum class ModeChipState {
    /** "Hunt": Leaf fill, ink, check icon. */
    Selected,

    /** "Speed · 40": 1 dp Outline border, Ink 2, lock icon. Tap opens the locked-mode sheet (22). */
    Locked,
}

/** HUD · mode chip: 32 dp (48 dp touch), radius sm 8, padding 8/12, 18 dp icon 6 dp before 600 14/20. */
@Composable
fun ModeChip(text: String, state: ModeChipState, onClick: () -> Unit, modifier: Modifier = Modifier) {
    val sizes = ChameleonTheme.sizes
    val shape = ChameleonTheme.shapes.sm
    val selected = state == ModeChipState.Selected
    val content = if (selected) ChameleonColors.Ink else ChameleonColors.Ink2
    Row(
        horizontalArrangement = Arrangement.spacedBy(sizes.chipGap),
        verticalAlignment = Alignment.CenterVertically,
        modifier = modifier
            .clip(shape)
            .then(
                if (selected) {
                    Modifier.background(ChameleonColors.Leaf)
                } else {
                    Modifier.border(ChameleonTheme.borders.chip, ChameleonColors.Outline, shape)
                },
            )
            .clickable(role = Role.Tab, onClick = onClick)
            .semantics { this.selected = selected }
            .height(sizes.chipHeight)
            .padding(start = sizes.chipPaddingStart, end = sizes.chipPaddingEnd),
    ) {
        ChameleonIcon(
            if (selected) R.drawable.ic_check else R.drawable.ic_lock,
            contentDescription = null,
            tint = content,
            size = sizes.chipIcon,
        )
        Text(text, style = ChameleonTheme.type.chip, color = content)
    }
}
