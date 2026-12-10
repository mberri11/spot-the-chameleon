package com.simobr.spotthechameleon.core.designsystem.component

import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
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
