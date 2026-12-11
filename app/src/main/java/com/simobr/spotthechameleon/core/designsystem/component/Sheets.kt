package com.simobr.spotthechameleon.core.designsystem.component

import androidx.annotation.DrawableRes
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.semantics.semantics
import com.simobr.spotthechameleon.R
import com.simobr.spotthechameleon.core.designsystem.theme.ChameleonColors
import com.simobr.spotthechameleon.core.designsystem.theme.ChameleonTheme

/** 21 / 22 · the 56 dp sheet badge (radius 18) with a 30 dp icon. */
@Composable
fun SheetBadge(@DrawableRes icon: Int, fill: Color, tint: Color, modifier: Modifier = Modifier) {
    val sizes = ChameleonTheme.sizes
    Box(
        contentAlignment = Alignment.Center,
        modifier = modifier.size(sizes.sheetBadgeSize).clip(ChameleonTheme.shapes.sheetBadge).background(fill),
    ) {
        ChameleonIcon(icon, contentDescription = null, tint = tint, size = sizes.sheetBadgeIcon)
    }
}

/** 21 / 25 · the balance header: Sun cricket badge, the count (DynaPuff 32/38) over "crickets". */
@Composable
fun BalanceHeader(count: String, label: String, modifier: Modifier = Modifier) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(ChameleonTheme.sizes.sheetBalanceGap),
        modifier = modifier.semantics(mergeDescendants = true) {},
    ) {
        SheetBadge(R.drawable.ic_cricket, ChameleonColors.Sun, ChameleonColors.Ink)
        Column {
            Text(count, style = ChameleonTheme.type.display, color = ChameleonColors.Ink)
            Text(label, style = ChameleonTheme.type.balanceLabel, color = ChameleonColors.Ink2)
        }
    }
}

/**
 * 21 · video card: Sun soft, radius 20, padding 16; video icon, "Watch a video", "+10"; the dark
 * compact button under it. 25 · the same card when no video can be shown: [line] under the title,
 * the no-video icon, grey card, Ink 2 title and a disabled button.
 */
@Composable
fun VideoCard(
    title: String,
    value: String?,
    button: String,
    available: Boolean,
    onWatch: () -> Unit,
    modifier: Modifier = Modifier,
    line: String? = null,
) {
    val sizes = ChameleonTheme.sizes
    Column(
        modifier
            .fillMaxWidth()
            .clip(ChameleonTheme.shapes.lg)
            .background(if (available) ChameleonColors.SunSoft else ChameleonColors.NoVideoCard)
            .padding(sizes.sheetCardPadding),
    ) {
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(sizes.sheetCardIconGap)) {
            ChameleonIcon(
                if (available) R.drawable.ic_video else R.drawable.ic_no_video,
                contentDescription = null,
                tint = if (available) ChameleonColors.Ink else ChameleonColors.Ink2,
            )
            Text(title, style = ChameleonTheme.type.label, color = if (available) ChameleonColors.Ink else ChameleonColors.Ink2, modifier = Modifier.weight(1f))
            if (value != null) Text(value, style = ChameleonTheme.type.labelValue, color = ChameleonColors.Ink)
        }
        if (line != null) {
            Text(line, style = ChameleonTheme.type.small, color = ChameleonColors.Ink2, modifier = Modifier.padding(top = sizes.sheetCardLineTop))
        }
        ChameleonButton(
            text = button,
            onClick = onWatch,
            style = ButtonStyle.Dark,
            enabled = available,
            size = ButtonSize.Compact,
            modifier = Modifier.fillMaxWidth().padding(top = sizes.sheetCardButtonTop),
        )
    }
}

/** 21 · "Every 2 levels cleared in a run … +1": 500 15/20, the value 700 at the end. */
@Composable
fun EarnRow(text: String, value: String, modifier: Modifier = Modifier) {
    Row(verticalAlignment = Alignment.CenterVertically, modifier = modifier.fillMaxWidth().semantics(mergeDescendants = true) {}) {
        Text(text, style = ChameleonTheme.type.earn, color = ChameleonColors.Ink, modifier = Modifier.weight(1f))
        Text(value, style = ChameleonTheme.type.earnValue, color = ChameleonColors.Ink)
    }
}

/** 22 · "14 of 40 crickets · 26 to go" and the 8 dp Sun bar on the disabled-fill track. */
@Composable
fun UnlockProgress(have: String, toGo: String, fraction: Float, modifier: Modifier = Modifier) {
    val sizes = ChameleonTheme.sizes
    Column(modifier.fillMaxWidth().semantics(mergeDescendants = true) {}) {
        Row(Modifier.fillMaxWidth()) {
            Text(have, style = ChameleonTheme.type.progress, color = ChameleonColors.Ink, modifier = Modifier.weight(1f))
            Text(toGo, style = ChameleonTheme.type.progress, color = ChameleonColors.Ink2)
        }
        Box(
            Modifier
                .padding(top = sizes.unlockBarTop)
                .fillMaxWidth()
                .height(sizes.unlockBarHeight)
                .clip(ChameleonTheme.shapes.unlockBar)
                .background(ChameleonColors.DisabledFill),
        ) {
            Box(
                Modifier
                    .fillMaxHeight()
                    .fillMaxWidth(fraction.coerceIn(0f, 1f))
                    .clip(ChameleonTheme.shapes.unlockBar)
                    .background(ChameleonColors.Sun),
            )
        }
    }
}
