package com.simobr.spotthechameleon.core.designsystem.component

import androidx.annotation.DrawableRes
import androidx.compose.material3.Icon
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalWindowInfo
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import com.simobr.spotthechameleon.core.designsystem.theme.ChameleonColors
import com.simobr.spotthechameleon.core.designsystem.theme.ChameleonSizes
import com.simobr.spotthechameleon.core.designsystem.theme.ChameleonTheme

/** One top-level tab. [shortLabel] replaces [label] at font ≥ 1.3× on phones under 360 dp (26). */
data class NavItem(@param:DrawableRes val icon: Int, val label: String, val shortLabel: String = label)

/**
 * 05 / 19 / 23 navigation bar: M3 NavigationBar on the Nav colour, Leaf pill on the selected item,
 * Ink icon + 700 label when selected, Ink 2 + 500 otherwise. The container draws behind the system
 * navigation bar (3-button or gesture) and pads its items above it.
 */
@Composable
fun ChameleonNavigationBar(
    items: List<NavItem>,
    selectedIndex: Int,
    onSelect: (Int) -> Unit,
    modifier: Modifier = Modifier,
) {
    val density = LocalDensity.current
    val widthDp = with(density) { LocalWindowInfo.current.containerSize.width.toDp() }
    val short = density.fontScale >= ChameleonSizes.NAV_SHORT_LABEL_FONT_SCALE && widthDp < ChameleonSizes.navShortLabelBelowWidth
    val caption = ChameleonTheme.type.caption
    NavigationBar(modifier = modifier, containerColor = ChameleonColors.Nav, tonalElevation = ChameleonTheme.elevation.flat) {
        items.forEachIndexed { index, item ->
            val selected = index == selectedIndex
            val label = if (short) item.shortLabel else item.label
            NavigationBarItem(
                selected = selected,
                onClick = { onSelect(index) },
                icon = { Icon(painterResource(item.icon), contentDescription = null, modifier = Modifier) },
                label = {
                    Text(label, style = if (selected) caption.copy(fontWeight = FontWeight.Bold) else caption, maxLines = 1)
                },
                colors = NavigationBarItemDefaults.colors(
                    selectedIconColor = ChameleonColors.Ink,
                    selectedTextColor = ChameleonColors.Ink,
                    indicatorColor = ChameleonColors.Leaf,
                    unselectedIconColor = ChameleonColors.Ink2,
                    unselectedTextColor = ChameleonColors.Ink2,
                ),
            )
        }
    }
}
