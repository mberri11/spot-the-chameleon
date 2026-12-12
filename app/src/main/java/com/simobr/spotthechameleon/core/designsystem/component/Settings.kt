package com.simobr.spotthechameleon.core.designsystem.component

import androidx.annotation.DrawableRes
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.selection.toggleable
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.semantics.Role
import com.simobr.spotthechameleon.core.designsystem.theme.ChameleonColors
import com.simobr.spotthechameleon.core.designsystem.theme.ChameleonTheme

/** 23 card: white, radius 20; its rows draw their own 1 dp dividers. */
@Composable
fun SettingsCard(modifier: Modifier = Modifier, content: @Composable ColumnScope.() -> Unit) {
    Column(modifier.fillMaxWidth().clip(ChameleonTheme.shapes.lg).background(ChameleonColors.Card), content = content)
}

/** 23 divider between rows: 1 dp, the disabled fill (#E3E7DA). */
@Composable
private fun RowDivider() {
    Box(Modifier.fillMaxWidth().height(ChameleonTheme.sizes.settingsDivider).background(ChameleonColors.DisabledFill))
}

/**
 * 23 toggle row (80 dp): a 22 dp Jungle icon, [label] (600 15/20 Ink) over [sub] (400 12/16 Ink 2),
 * the switch (52 × 32: on = Jungle track, white 24 dp thumb; off = disabled-fill track, 2 dp Outline
 * border, 16 dp Outline thumb). The whole row toggles (one touch target, read as a switch).
 */
@Composable
fun ToggleRow(
    @DrawableRes icon: Int,
    label: String,
    sub: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit,
    modifier: Modifier = Modifier,
    divider: Boolean = true,
) {
    val sizes = ChameleonTheme.sizes
    Column(modifier) {
        if (divider) RowDivider()
        Row(
            horizontalArrangement = Arrangement.spacedBy(sizes.settingsRowGap),
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier
                .fillMaxWidth()
                .toggleable(value = checked, role = Role.Switch, onValueChange = onCheckedChange)
                .heightIn(min = sizes.settingsToggleRowHeight)
                .padding(horizontal = sizes.settingsRowPaddingH, vertical = ChameleonTheme.spacing.s8),
        ) {
            ChameleonIcon(icon, contentDescription = null, tint = ChameleonColors.Jungle, size = sizes.settingsIcon)
            Column(Modifier.weight(1f)) {
                Text(label, style = ChameleonTheme.type.fact, color = ChameleonColors.Ink)
                Text(sub, style = ChameleonTheme.type.rowSub, color = ChameleonColors.Ink2)
            }
            ChameleonSwitch(checked)
        }
    }
}

/** The M3 switch in the 23 colours; drawn only (the row owns the toggle and its semantics). */
@Composable
fun ChameleonSwitch(checked: Boolean, modifier: Modifier = Modifier) {
    Switch(
        checked = checked,
        onCheckedChange = null,
        modifier = modifier,
        colors = SwitchDefaults.colors(
            checkedThumbColor = ChameleonColors.Card,
            checkedTrackColor = ChameleonColors.Jungle,
            checkedBorderColor = Color.Transparent,
            uncheckedThumbColor = ChameleonColors.Outline,
            uncheckedTrackColor = ChameleonColors.DisabledFill,
            uncheckedBorderColor = ChameleonColors.Outline,
        ),
    )
}

/**
 * 23 link row (56 dp): a 22 dp icon, [label] (600 15/20), an 18 dp Ink 2 [end] icon (chevron, or
 * external for a link that leaves the app). [danger]: icon and label in the error colour.
 */
@Composable
fun LinkRow(
    @DrawableRes icon: Int,
    label: String,
    @DrawableRes end: Int,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    danger: Boolean = false,
    divider: Boolean = true,
) {
    val sizes = ChameleonTheme.sizes
    Column(modifier) {
        if (divider) RowDivider()
        Row(
            horizontalArrangement = Arrangement.spacedBy(sizes.settingsRowGap),
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier
                .fillMaxWidth()
                .clickable(role = Role.Button, onClick = onClick)
                .heightIn(min = sizes.settingsLinkRowHeight)
                .padding(horizontal = sizes.settingsRowPaddingH),
        ) {
            val tint = if (danger) ChameleonColors.Error else ChameleonColors.Jungle
            ChameleonIcon(icon, contentDescription = null, tint = tint, size = sizes.settingsIcon)
            Text(
                label,
                style = ChameleonTheme.type.fact,
                color = if (danger) ChameleonColors.Error else ChameleonColors.Ink,
                modifier = Modifier.weight(1f),
            )
            ChameleonIcon(end, contentDescription = null, tint = ChameleonColors.Ink2, size = sizes.settingsEndIcon)
        }
    }
}
