package com.simobr.spotthechameleon.core.designsystem.component

import androidx.annotation.DrawableRes
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalWindowInfo
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import com.simobr.spotthechameleon.core.designsystem.theme.ChameleonColors
import com.simobr.spotthechameleon.core.designsystem.theme.ChameleonMotion
import com.simobr.spotthechameleon.core.designsystem.theme.ChameleonSizes
import com.simobr.spotthechameleon.core.designsystem.theme.ChameleonTheme

/** One top-level tab. [shortLabel] replaces [label] at font ≥ 1.3× on phones under 360 dp (26). */
data class NavItem(@param:DrawableRes val icon: Int, val label: String, val shortLabel: String = label)

/**
 * 05 / 19 / 23 navigation bar, 88 dp as drawn (specs: [0,712 360×88]) on the Nav colour; the
 * system navigation inset (3-button or gesture) is added below it, on the same colour. Each item
 * is a third of the width and the full 88 dp tall (one touch target): a 64 × 32 pill 12 dp from
 * the top (Leaf when selected), the 24 dp icon in it, the 12/16 label 4 dp under it (Ink + 700
 * when selected, Ink 2 + 500 otherwise). Shared by every tab screen.
 */
@Composable
fun ChameleonNavigationBar(
    items: List<NavItem>,
    selectedIndex: Int,
    onSelect: (Int) -> Unit,
    modifier: Modifier = Modifier,
) {
    val short = isCompactEdge()
    Row(
        modifier = modifier
            .fillMaxWidth()
            .background(ChameleonColors.Nav)
            .windowInsetsPadding(WindowInsets.navigationBars)
            .height(ChameleonTheme.sizes.navBarHeight)
            .selectableGroup(),
    ) {
        items.forEachIndexed { index, item ->
            NavBarItem(
                item = item,
                label = if (short) item.shortLabel else item.label,
                selected = index == selectedIndex,
                onClick = { onSelect(index) },
                modifier = Modifier.weight(1f),
            )
        }
    }
}

@Composable
private fun NavBarItem(item: NavItem, label: String, selected: Boolean, onClick: () -> Unit, modifier: Modifier) {
    val sizes = ChameleonTheme.sizes
    val pill by animateColorAsState(
        if (selected) ChameleonColors.Leaf else Color.Transparent,
        tween(ChameleonTheme.motion.short, easing = ChameleonMotion.standard),
        label = "nav pill",
    )
    val content = if (selected) ChameleonColors.Ink else ChameleonColors.Ink2
    val caption = ChameleonTheme.type.caption
    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        modifier = modifier
            .fillMaxHeight()
            .selectable(selected = selected, role = Role.Tab, onClick = onClick)
            .padding(top = sizes.navItemTop),
    ) {
        Box(
            contentAlignment = Alignment.Center,
            modifier = Modifier.size(sizes.navPillWidth, sizes.navPillHeight).clip(ChameleonTheme.shapes.mdLarge).background(pill),
        ) {
            ChameleonIcon(item.icon, contentDescription = null, tint = content)
        }
        Text(
            label,
            style = if (selected) caption.copy(fontWeight = FontWeight.Bold) else caption,
            color = content,
            maxLines = 1,
            textAlign = TextAlign.Center,
            modifier = Modifier.padding(top = sizes.navLabelTop),
        )
    }
}

/**
 * The 26 edge rule: font scale ≥ 1.3 on a window narrower than 360 dp. The nav label shortens to
 * "Guide" and the 05 Today's Hide card wraps its Play button under the text.
 */
@Composable
fun isCompactEdge(): Boolean {
    val density = LocalDensity.current
    val widthDp = with(density) { LocalWindowInfo.current.containerSize.width.toDp() }
    return density.fontScale >= ChameleonSizes.NAV_SHORT_LABEL_FONT_SCALE && widthDp < ChameleonSizes.navShortLabelBelowWidth
}
