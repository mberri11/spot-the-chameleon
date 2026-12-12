package com.simobr.spotthechameleon.feature.settings.ui

import android.app.Activity
import android.content.ActivityNotFoundException
import android.content.Context
import android.content.ContextWrapper
import android.content.Intent
import androidx.browser.customtabs.CustomTabsIntent
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.core.net.toUri
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.simobr.spotthechameleon.R
import com.simobr.spotthechameleon.core.designsystem.theme.ChameleonColors
import com.simobr.spotthechameleon.feature.settings.state.SettingsEvent
import com.simobr.spotthechameleon.feature.settings.state.SettingsViewModel

/** 23 wired to [SettingsViewModel]. Back is the NavHost's (→ 05). */
@Composable
fun SettingsRoute(bottomBar: @Composable () -> Unit, modifier: Modifier = Modifier, viewModel: SettingsViewModel = hiltViewModel()) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val context = LocalContext.current
    LaunchedEffect(viewModel) {
        viewModel.events.collect { event ->
            when (event) {
                SettingsEvent.PrivacyForm -> context.findActivity()?.let(viewModel::showPrivacyForm)
                SettingsEvent.PrivacyPolicy -> openPolicy(context)
                SettingsEvent.Email -> sendEmail(context)
            }
        }
    }
    val actions = remember(viewModel) {
        SettingsActions(
            onSound = viewModel::onSound,
            onHaptics = viewModel::onHaptics,
            onCvdFriendly = viewModel::onCvdFriendly,
            onBrightnessBoost = viewModel::onBrightnessBoost,
            onPrivacyConsent = viewModel::onPrivacyConsent,
            onPrivacyPolicy = viewModel::onPrivacyPolicy,
            onAbout = viewModel::onAbout,
            onReset = viewModel::onReset,
            onResetConfirmed = viewModel::onResetConfirmed,
            onFontLicences = viewModel::onFontLicences,
            onEmail = viewModel::onEmail,
            onDismissDialog = viewModel::onDismissDialog,
        )
    }
    val ui = state
    if (ui == null) {
        Box(modifier.fillMaxSize().background(ChameleonColors.Surface))
        return
    }
    SettingsScreen(ui, actions, modifier, bottomBar)
}

/** Caption 23: the privacy policy opens in a Custom Tab (the browser loads it, not the app). */
private fun openPolicy(context: Context) {
    val url = context.getString(R.string.privacy_policy_url).toUri()
    try {
        CustomTabsIntent.Builder().setShowTitle(true).build().launchUrl(context, url)
    } catch (_: ActivityNotFoundException) {
        // No browser on the phone: nothing to open.
    }
}

private fun sendEmail(context: Context) {
    val intent = Intent(Intent.ACTION_SENDTO, "mailto:${context.getString(R.string.support_email)}".toUri())
    try {
        context.startActivity(intent)
    } catch (_: ActivityNotFoundException) {
        // No mail app: nothing to open.
    }
}

private tailrec fun Context.findActivity(): Activity? = when (this) {
    is Activity -> this
    is ContextWrapper -> baseContext.findActivity()
    else -> null
}
