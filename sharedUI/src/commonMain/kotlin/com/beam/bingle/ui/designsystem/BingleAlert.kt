package com.beam.bingle.ui.designsystem

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier

/** One button of a [BingleAlert]. A destructive one, such as Discard or Delete, is drawn in the error color. */
internal class BingleAlertAction(val label: String, val destructive: Boolean = false, val onClick: () -> Unit)

/** The buttons are stacked, end-aligned, so three of them still fit with large text. The first one is the main action. */
@Composable
internal fun BingleAlert(title: String, body: String, actions: List<BingleAlertAction>, onDismiss: () -> Unit) {
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(title) },
        // Scrolls, so a long body (Spanish, the largest font sizes) is never cut off above the buttons (spec 011 AC-16a).
        text = { Text(body, Modifier.verticalScroll(rememberScrollState())) },
        confirmButton = {
            Column(horizontalAlignment = Alignment.End) {
                actions.forEach { action ->
                    TextButton(
                        onClick = action.onClick,
                        colors = if (action.destructive) {
                            ButtonDefaults.textButtonColors(contentColor = MaterialTheme.colorScheme.error)
                        } else {
                            ButtonDefaults.textButtonColors()
                        },
                    ) { Text(action.label) }
                }
            }
        },
    )
}
