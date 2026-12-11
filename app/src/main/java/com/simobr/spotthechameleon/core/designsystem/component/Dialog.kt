package com.simobr.spotthechameleon.core.designsystem.component

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import com.simobr.spotthechameleon.core.designsystem.theme.ChameleonColors
import com.simobr.spotthechameleon.core.designsystem.theme.ChameleonTheme

/**
 * The confirm dialog of 06 / 17 ("Leave this run?" Keep hunting / Leave). No frame draws it; it is
 * the M3 dialog in the app's colours and type. Back or a tap outside = [onKeep].
 */
@Composable
fun LeaveDialog(title: String, body: String, keep: String, leave: String, onKeep: () -> Unit, onLeave: () -> Unit) {
    AlertDialog(
        onDismissRequest = onKeep,
        containerColor = ChameleonColors.Card,
        title = { Text(title, style = ChameleonTheme.type.title, color = ChameleonColors.Ink) },
        text = { Text(body, style = ChameleonTheme.type.body, color = ChameleonColors.Ink2) },
        confirmButton = { ChameleonTextButton(keep, onKeep) },
        dismissButton = { ChameleonTextButton(leave, onLeave) },
    )
}

/**
 * 23 caption: "Reset all progress? …" Cancel / Reset (error colour). The M3 dialog in the app's
 * colours; Back or a tap outside = [onCancel].
 */
@Composable
fun DestructiveDialog(title: String, body: String, cancel: String, confirm: String, onCancel: () -> Unit, onConfirm: () -> Unit) {
    AlertDialog(
        onDismissRequest = onCancel,
        containerColor = ChameleonColors.Card,
        title = { Text(title, style = ChameleonTheme.type.title, color = ChameleonColors.Ink) },
        text = { Text(body, style = ChameleonTheme.type.body, color = ChameleonColors.Ink2) },
        confirmButton = { ChameleonTextButton(confirm, onConfirm, color = ChameleonColors.Error) },
        dismissButton = { ChameleonTextButton(cancel, onCancel) },
    )
}

/**
 * An information dialog (23 About, the font licences; no frame): title, scrolling lines, one
 * [close] button, optional [action] (a text button before it). Back or a tap outside = [onClose].
 */
@Composable
fun InfoDialog(
    title: String,
    lines: List<@Composable () -> Unit>,
    close: String,
    onClose: () -> Unit,
    action: Pair<String, () -> Unit>? = null,
) {
    AlertDialog(
        onDismissRequest = onClose,
        containerColor = ChameleonColors.Card,
        title = { Text(title, style = ChameleonTheme.type.title, color = ChameleonColors.Ink) },
        text = {
            Column(Modifier.verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(ChameleonTheme.sizes.dialogGap)) {
                lines.forEach { it() }
            }
        },
        confirmButton = { ChameleonTextButton(close, onClose) },
        dismissButton = action?.let { (label, onClick) -> { ChameleonTextButton(label, onClick) } },
    )
}
