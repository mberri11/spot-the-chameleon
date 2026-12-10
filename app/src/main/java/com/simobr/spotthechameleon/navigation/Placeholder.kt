package com.simobr.spotthechameleon.navigation

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.union
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextAlign
import com.simobr.spotthechameleon.R
import com.simobr.spotthechameleon.core.designsystem.component.ButtonStyle
import com.simobr.spotthechameleon.core.designsystem.component.ChameleonButton
import com.simobr.spotthechameleon.core.designsystem.component.ChameleonTextButton
import com.simobr.spotthechameleon.core.designsystem.theme.ChameleonColors
import com.simobr.spotthechameleon.core.designsystem.theme.ChameleonTheme

/** A button on a placeholder: where the design's control leads. */
data class Link(val label: String, val onClick: () -> Unit)

/**
 * Shell placeholder for a screen that is not built yet: the screen ID + name and one button per
 * route the design leads to. Edge-to-edge on the app background; content stays inside the
 * system bars and the design's safe zones (top 32 dp, bottom 24 dp).
 */
@Composable
fun PlaceholderScreen(
    title: String,
    links: List<Link>,
    modifier: Modifier = Modifier,
    bottomBar: @Composable () -> Unit = {},
) {
    val safeZones = WindowInsets(top = ChameleonTheme.spacing.safeTop, bottom = ChameleonTheme.spacing.safeBottom)
    Scaffold(
        modifier = modifier.fillMaxSize(),
        containerColor = ChameleonColors.Surface,
        contentWindowInsets = WindowInsets.safeDrawing.union(safeZones),
        bottomBar = bottomBar,
    ) { padding ->
        PlaceholderBody(title, links, Modifier.padding(padding))
    }
}

/** The same body inside a 15 / 21 / 22 / 25 sheet placeholder (a dialog destination). */
@Composable
fun PlaceholderSheet(title: String, links: List<Link>) {
    PlaceholderBody(
        title,
        links,
        Modifier
            .background(ChameleonColors.Card, ChameleonTheme.shapes.xl)
            .windowInsetsPadding(WindowInsets.safeDrawing.only(WindowInsetsSides.Bottom)),
    )
}

@Composable
private fun PlaceholderBody(title: String, links: List<Link>, modifier: Modifier) {
    Column(
        modifier = modifier
            .verticalScroll(rememberScrollState())
            .padding(horizontal = ChameleonTheme.spacing.screenMarginCards, vertical = ChameleonTheme.spacing.s24),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(ChameleonTheme.sizes.buttonGap),
    ) {
        Text(title, style = ChameleonTheme.type.title, color = ChameleonColors.Ink, textAlign = TextAlign.Center)
        links.forEach { link ->
            ChameleonButton(
                text = stringResource(R.string.shell_go, link.label),
                onClick = link.onClick,
                style = ButtonStyle.Outline,
                modifier = Modifier.fillMaxWidth(),
            )
        }
    }
}

/** 06 / 17 Back / ✕: the timer is paused while this shows (L8 Paused). */
@Composable
fun LeaveDialog(title: String, body: String, onKeep: () -> Unit, onLeave: () -> Unit) {
    AlertDialog(
        onDismissRequest = onKeep,
        containerColor = ChameleonColors.Card,
        title = { Text(title, style = ChameleonTheme.type.title, color = ChameleonColors.Ink) },
        text = { Text(body, style = ChameleonTheme.type.body, color = ChameleonColors.Ink2) },
        confirmButton = { ChameleonTextButton(stringResource(R.string.leave_keep), onKeep) },
        dismissButton = { ChameleonTextButton(stringResource(R.string.leave_leave), onLeave) },
    )
}
