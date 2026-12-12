package com.simobr.spotthechameleon.core.designsystem.component

import androidx.annotation.DrawableRes
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.simobr.spotthechameleon.core.designsystem.modifier.focusRing
import com.simobr.spotthechameleon.core.designsystem.modifier.focusedState
import com.simobr.spotthechameleon.core.designsystem.modifier.pressScale
import com.simobr.spotthechameleon.core.designsystem.modifier.pressedState
import com.simobr.spotthechameleon.core.designsystem.modifier.solidFill
import com.simobr.spotthechameleon.core.designsystem.theme.ChameleonColors
import com.simobr.spotthechameleon.core.designsystem.theme.ChameleonTheme

/** Buttons on the Components board. Disabled is a state of any of them (`enabled = false`). */
enum class ButtonStyle {
    /** Jungle fill, white text ("Hunt again"). Pressed: Jungle dark. */
    Primary,

    /** Sun fill, ink text ("Watch a video · +10"). */
    Reward,

    /** 1.5 dp Jungle border, Jungle text ("Later"). */
    Outline,

    /** Leaf tint fill, ink text ("Equipped"). */
    Tonal,

    /** Card fill, 1 dp Outline border, ink text ("Squint · 3", specs 06–11). */
    Neutral,

    /** Leaf fill, ink text, no border ("Squint on · half hidden", spec 12). */
    Active,

    /** Ink fill, white text ("Watch · 3 of 5 left today", spec 21). */
    Dark,
}

/** Regular: 56 dp, label 600 16/20. Compact: 48 dp, 600 15/20 (the buttons inside cards, specs 21, 25). */
enum class ButtonSize { Regular, Compact }

private class ButtonColors(val fill: Color, val pressedFill: Color, val content: Color, val border: Color?, val thinBorder: Boolean = false)

private fun colorsFor(style: ButtonStyle, enabled: Boolean): ButtonColors = with(ChameleonColors) {
    when {
        // disabled: #E3E7DA fill, Ink 3 text, no border ("Unlock for 40").
        !enabled -> ButtonColors(DisabledFill, DisabledFill, Ink3, null)
        style == ButtonStyle.Primary -> ButtonColors(Jungle, JungleDark, Card, null)
        // The board shows "+ darker fill" on pressed only for primary; the others keep their fill and scale.
        style == ButtonStyle.Reward -> ButtonColors(Sun, Sun, Ink, null)
        style == ButtonStyle.Outline -> ButtonColors(Color.Transparent, Color.Transparent, Jungle, Jungle)
        style == ButtonStyle.Neutral -> ButtonColors(Card, Card, Ink, Outline, thinBorder = true)
        style == ButtonStyle.Active -> ButtonColors(Leaf, Leaf, Ink, null)
        style == ButtonStyle.Dark -> ButtonColors(Ink, Ink, Card, null)
        else -> ButtonColors(LeafTint, LeafTint, Ink, null)
    }
}

/**
 * Pill button: min height 56, radius full, label 600 16/20, optional 22 dp icon 10 dp before it.
 * States: default, pressed (scale .97 + darker fill), focused (3 dp ink ring, offset 2), disabled.
 * [forcePressed] / [forceFocused] draw a state for the components sheet.
 */
@Composable
fun ChameleonButton(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    style: ButtonStyle = ButtonStyle.Primary,
    @DrawableRes icon: Int? = null,
    enabled: Boolean = true,
    forcePressed: Boolean = false,
    forceFocused: Boolean = false,
    iconSize: Dp = ChameleonTheme.sizes.buttonIcon,
    size: ButtonSize = ButtonSize.Regular,
    inert: Boolean = false,
    paddingH: Dp = ChameleonTheme.sizes.buttonPaddingH,
) {
    // [inert]: drawn in its style but not clickable ("Equipped", spec 20: tonal, disabled).
    val colors = colorsFor(style, enabled || inert)
    val compact = size == ButtonSize.Compact
    PillButton(
        text = text,
        textStyle = if (compact) ChameleonTheme.type.textButton else ChameleonTheme.type.buttonLabel,
        onClick = onClick,
        modifier = modifier,
        colors = colors,
        minHeight = if (compact) ChameleonTheme.sizes.sheetCardButtonHeight else ChameleonTheme.sizes.buttonMinHeight,
        icon = icon,
        iconSize = iconSize,
        iconFilled = false,
        shadowY = ChameleonTheme.elevation.flat,
        paddingH = paddingH,
        enabled = enabled && !inert,
        forcePressed = forcePressed,
        forceFocused = forceFocused,
    )
}

/**
 * Hero button "START HUNTING" (05): min height 64, Jungle, DynaPuff button style, filled 24 dp play
 * icon, solid Jungle-dark shadow 2 dp down (no blur).
 */
@Composable
fun HeroButton(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    @DrawableRes icon: Int? = null,
    enabled: Boolean = true,
    forcePressed: Boolean = false,
    forceFocused: Boolean = false,
) {
    PillButton(
        text = text,
        textStyle = ChameleonTheme.type.button,
        onClick = onClick,
        modifier = modifier,
        colors = colorsFor(ButtonStyle.Primary, enabled),
        minHeight = ChameleonTheme.sizes.heroMinHeight,
        icon = icon,
        iconSize = ChameleonTheme.sizes.heroIcon,
        iconFilled = true,
        shadowY = if (enabled) ChameleonTheme.elevation.buttonShadow else ChameleonTheme.elevation.flat,
        paddingH = ChameleonTheme.sizes.buttonPaddingH,
        enabled = enabled,
        forcePressed = forcePressed,
        forceFocused = forceFocused,
    )
}

@Composable
private fun PillButton(
    text: String,
    textStyle: TextStyle,
    onClick: () -> Unit,
    modifier: Modifier,
    colors: ButtonColors,
    minHeight: Dp,
    @DrawableRes icon: Int?,
    iconSize: Dp,
    iconFilled: Boolean,
    shadowY: Dp,
    paddingH: Dp,
    enabled: Boolean,
    forcePressed: Boolean,
    forceFocused: Boolean,
) {
    val shape = ChameleonTheme.shapes.full
    val interaction = remember { MutableInteractionSource() }
    val pressed = interaction.pressedState(forcePressed) && enabled
    val focused = interaction.focusedState(forceFocused)
    val border = colors.border
    Box(
        contentAlignment = Alignment.Center,
        modifier = modifier
            .pressScale(pressed)
            .focusRing(focused, shape)
            .solidFill(shape, if (pressed) colors.pressedFill else colors.fill, shadowY, ChameleonColors.JungleDark)
            .then(
                if (border != null) {
                    Modifier.border(if (colors.thinBorder) ChameleonTheme.borders.chip else ChameleonTheme.borders.outlineButton, border, shape)
                } else {
                    Modifier
                },
            )
            .clickable(
                interactionSource = interaction,
                indication = null,
                enabled = enabled,
                role = Role.Button,
                onClick = onClick,
            )
            .defaultMinSize(minHeight = minHeight)
            .padding(horizontal = paddingH),
    ) {
        Row(
            horizontalArrangement = Arrangement.spacedBy(ChameleonTheme.sizes.buttonGap),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            if (icon != null) {
                ChameleonIcon(icon, contentDescription = null, tint = colors.content, size = iconSize, filled = iconFilled)
            }
            Text(text = text, style = textStyle, color = colors.content, textAlign = TextAlign.Center)
        }
    }
}

/**
 * Text button "Home": 600 15/20 Jungle (or [color]: Error for "Reset", 23), min height 48. Press:
 * scale .97. 01 / 02 "Skip", "Show me": [style] 600 14/20, label padded [paddingH] 16 dp.
 */
@Composable
fun ChameleonTextButton(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    forcePressed: Boolean = false,
    forceFocused: Boolean = false,
    color: Color = ChameleonColors.Jungle,
    style: TextStyle = ChameleonTheme.type.textButton,
    paddingH: Dp = 0.dp,
) {
    val interaction = remember { MutableInteractionSource() }
    val pressed = interaction.pressedState(forcePressed)
    val focused = interaction.focusedState(forceFocused)
    Box(
        contentAlignment = Alignment.Center,
        modifier = modifier
            .pressScale(pressed)
            .focusRing(focused, ChameleonTheme.shapes.full)
            .clickable(interactionSource = interaction, indication = null, role = Role.Button, onClick = onClick)
            .defaultMinSize(minWidth = ChameleonTheme.spacing.touchMin, minHeight = ChameleonTheme.sizes.textButtonMinHeight)
            .padding(horizontal = paddingH),
    ) {
        Text(text, style = style, color = color)
    }
}

/** Icon-only button (✕ on 06–12): 24 dp icon in a 48 dp touch target. Press: scale only. */
@Composable
fun ChameleonIconButton(
    @DrawableRes icon: Int,
    contentDescription: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    tint: Color = ChameleonColors.Ink,
) {
    val interaction = remember { MutableInteractionSource() }
    val pressed = interaction.pressedState(false)
    val focused = interaction.focusedState(false)
    Box(
        contentAlignment = Alignment.Center,
        modifier = modifier
            .pressScale(pressed)
            .focusRing(focused, ChameleonTheme.shapes.full)
            .clickable(interactionSource = interaction, indication = null, role = Role.Button, onClick = onClick)
            .size(ChameleonTheme.spacing.touchMin)
            .semantics { this.contentDescription = contentDescription },
    ) {
        ChameleonIcon(icon, contentDescription = null, tint = tint)
    }
}
