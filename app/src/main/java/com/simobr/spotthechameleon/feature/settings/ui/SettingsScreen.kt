package com.simobr.spotthechameleon.feature.settings.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.union
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.layout.wrapContentHeight
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import com.simobr.spotthechameleon.R
import com.simobr.spotthechameleon.core.designsystem.component.DestructiveDialog
import com.simobr.spotthechameleon.core.designsystem.component.InfoDialog
import com.simobr.spotthechameleon.core.designsystem.component.LinkRow
import com.simobr.spotthechameleon.core.designsystem.component.SettingsCard
import com.simobr.spotthechameleon.core.designsystem.component.ToggleRow
import com.simobr.spotthechameleon.core.designsystem.theme.ChameleonColors
import com.simobr.spotthechameleon.core.designsystem.theme.ChameleonTheme
import com.simobr.spotthechameleon.feature.settings.state.SettingsDialog
import com.simobr.spotthechameleon.feature.settings.state.SettingsUiState

/** Every 23 action, so the screen stays stateless. */
class SettingsActions(
    val onSound: (Boolean) -> Unit = {},
    val onHaptics: (Boolean) -> Unit = {},
    val onCvdFriendly: (Boolean) -> Unit = {},
    val onBrightnessBoost: (Boolean) -> Unit = {},
    val onPrivacyConsent: () -> Unit = {},
    val onPrivacyPolicy: () -> Unit = {},
    val onAbout: () -> Unit = {},
    val onReset: () -> Unit = {},
    val onResetConfirmed: () -> Unit = {},
    val onFontLicences: () -> Unit = {},
    val onEmail: () -> Unit = {},
    val onDismissDialog: () -> Unit = {},
)

/**
 * 23 Settings, stateless: the title; the toggles card (Sound, Haptics, Colour-vision friendly,
 * Brightness boost); the links card (Privacy & consent only when UMP requires it, Privacy policy,
 * About, Reset progress); the version; [bottomBar]. Scrolls at 320 dp / 1.3×.
 */
@Composable
fun SettingsScreen(state: SettingsUiState, actions: SettingsActions, modifier: Modifier = Modifier, bottomBar: @Composable () -> Unit = {}) {
    val sizes = ChameleonTheme.sizes
    val spacing = ChameleonTheme.spacing
    val top = WindowInsets.safeDrawing.union(WindowInsets(top = spacing.safeTop)).only(WindowInsetsSides.Top + WindowInsetsSides.Horizontal)
    val s = state.settings
    Column(modifier.fillMaxSize().background(ChameleonColors.Surface)) {
        Column(
            modifier = Modifier
                .weight(1f)
                .windowInsetsPadding(top)
                .verticalScroll(rememberScrollState())
                .padding(horizontal = spacing.screenMarginCards)
                .padding(bottom = sizes.settingsGap),
        ) {
            // Title block: 20 dp in (as 19), at least 56 dp tall, 4 dp above the first card.
            Text(
                stringResource(R.string.settings_title),
                style = ChameleonTheme.type.screenTitle,
                color = ChameleonColors.Ink,
                modifier = Modifier
                    .padding(start = sizes.guideMarginH - spacing.screenMarginCards)
                    .heightIn(min = sizes.guideHeaderHeight)
                    .wrapContentHeight()
                    .semantics { heading() },
            )
            Column(verticalArrangement = Arrangement.spacedBy(sizes.settingsGap), modifier = Modifier.padding(top = sizes.settingsTitleBottom)) {
            SettingsCard {
                ToggleRow(R.drawable.ic_sound, stringResource(R.string.settings_sound), stringResource(R.string.settings_sound_sub), s.sound, actions.onSound, divider = false)
                ToggleRow(R.drawable.ic_haptics, stringResource(R.string.settings_haptics), stringResource(R.string.settings_haptics_sub), s.haptics, actions.onHaptics)
                ToggleRow(R.drawable.ic_contrast, stringResource(R.string.settings_cvd), stringResource(R.string.settings_cvd_sub), s.cvdFriendly, actions.onCvdFriendly)
                ToggleRow(
                    R.drawable.ic_brightness,
                    stringResource(R.string.settings_brightness),
                    stringResource(R.string.settings_brightness_sub),
                    s.brightnessBoost,
                    actions.onBrightnessBoost,
                )
            }
            SettingsCard {
                if (state.privacyOptions) {
                    LinkRow(R.drawable.ic_shield, stringResource(R.string.settings_privacy_consent), R.drawable.ic_chevron, actions.onPrivacyConsent, divider = false)
                }
                LinkRow(
                    R.drawable.ic_external,
                    stringResource(R.string.settings_privacy_policy),
                    R.drawable.ic_external,
                    actions.onPrivacyPolicy,
                    divider = state.privacyOptions,
                )
                LinkRow(R.drawable.ic_info, stringResource(R.string.settings_about), R.drawable.ic_chevron, actions.onAbout)
                LinkRow(R.drawable.ic_trash, stringResource(R.string.settings_reset), R.drawable.ic_chevron, actions.onReset, danger = true)
            }
            Text(
                stringResource(R.string.settings_version, state.version),
                style = ChameleonTheme.type.rowSub,
                color = ChameleonColors.Ink2,
                textAlign = TextAlign.Center,
                modifier = Modifier.fillMaxWidth(),
            )
            }
        }
        bottomBar()
    }
    SettingsDialogs(state, actions)
}

@Composable
private fun SettingsDialogs(state: SettingsUiState, actions: SettingsActions) {
    val body = ChameleonTheme.type.body
    when (val dialog = state.dialog) {
        null -> Unit
        SettingsDialog.Reset -> DestructiveDialog(
            title = stringResource(R.string.settings_reset_title),
            body = stringResource(R.string.settings_reset_body),
            cancel = stringResource(R.string.settings_reset_cancel),
            confirm = stringResource(R.string.settings_reset_confirm),
            onCancel = actions.onDismissDialog,
            onConfirm = actions.onResetConfirmed,
        )
        SettingsDialog.About -> InfoDialog(
            title = stringResource(R.string.about_title),
            lines = listOf(
                { Text(stringResource(R.string.app_name), style = ChameleonTheme.type.label, color = ChameleonColors.Ink) },
                { Text(stringResource(R.string.settings_version, state.version), style = body, color = ChameleonColors.Ink2) },
                { Text(stringResource(R.string.about_fonts), style = body, color = ChameleonColors.Ink2) },
                {
                    LinkRow(
                        R.drawable.ic_external,
                        stringResource(R.string.about_support, stringResource(R.string.support_email)),
                        R.drawable.ic_external,
                        actions.onEmail,
                        divider = false,
                    )
                },
            ),
            close = stringResource(R.string.about_close),
            onClose = actions.onDismissDialog,
            action = stringResource(R.string.about_licences) to actions.onFontLicences,
        )
        is SettingsDialog.FontLicences -> InfoDialog(
            title = stringResource(R.string.about_licences),
            lines = listOf({ Text(dialog.text, style = ChameleonTheme.type.rowSub, color = ChameleonColors.Ink2) }),
            close = stringResource(R.string.about_close),
            onClose = actions.onDismissDialog,
        )
    }
}
