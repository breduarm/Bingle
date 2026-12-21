package com.beam.bingle.ui.cards.importing

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.heightIn
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExtendedFloatingActionButton
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.stateDescription
import bingle.sharedui.generated.resources.Res
import bingle.sharedui.generated.resources.add_card_camera
import bingle.sharedui.generated.resources.add_card_manual
import bingle.sharedui.generated.resources.add_card_pdf
import bingle.sharedui.generated.resources.add_card_photos
import bingle.sharedui.generated.resources.menu_collapsed
import bingle.sharedui.generated.resources.menu_expanded
import com.beam.bingle.ui.designsystem.BingleSizes
import org.jetbrains.compose.resources.stringResource

/**
 * "Add card" or "Add lucky card" (spec 006 AC-1): one menu with "Enter manually" and the three import sources. Manual
 * entry opens the editor of the section's kind; an import adds both kinds whatever section it starts from (AC-2).
 *
 * @param fab shown as the screen's floating action button; otherwise as a text button in a section header.
 */
@Composable
internal fun AddCardMenu(
    label: String,
    onManual: () -> Unit,
    onImport: (ImportSourceKind) -> Unit,
    fab: Boolean,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
) {
    val expandedLabel = stringResource(Res.string.menu_expanded)
    val collapsedLabel = stringResource(Res.string.menu_collapsed)
    var expanded by remember { mutableStateOf(false) }
    // Said as a menu button, with its state (spec 006 AC-46).
    Box(modifier.semantics { role = Role.DropdownList; stateDescription = if (expanded) expandedLabel else collapsedLabel }) {
        if (fab) {
            ExtendedFloatingActionButton(onClick = { if (enabled) expanded = true }) { Text(label) }
        } else {
            TextButton(onClick = { expanded = true }, enabled = enabled, modifier = Modifier.heightIn(min = BingleSizes.minTouchTarget)) {
                Text(label)
            }
        }
        DropdownMenu(expanded = expanded, onDismissRequest = { expanded = false }) {
            fun choose(action: () -> Unit) {
                expanded = false
                action()
            }
            DropdownMenuItem(text = { Text(stringResource(Res.string.add_card_manual)) }, onClick = { choose(onManual) })
            DropdownMenuItem(text = { Text(stringResource(Res.string.add_card_camera)) }, onClick = { choose { onImport(ImportSourceKind.CAMERA) } })
            DropdownMenuItem(text = { Text(stringResource(Res.string.add_card_photos)) }, onClick = { choose { onImport(ImportSourceKind.PHOTOS) } })
            DropdownMenuItem(text = { Text(stringResource(Res.string.add_card_pdf)) }, onClick = { choose { onImport(ImportSourceKind.PDF) } })
        }
    }
}
