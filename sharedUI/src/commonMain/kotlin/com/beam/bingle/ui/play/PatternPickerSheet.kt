package com.beam.bingle.ui.play

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.Checkbox
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import bingle.sharedui.generated.resources.Res
import bingle.sharedui.generated.resources.action_close
import bingle.sharedui.generated.resources.card_tag_lucky
import bingle.sharedui.generated.resources.picker_body
import bingle.sharedui.generated.resources.picker_confirm
import bingle.sharedui.generated.resources.picker_needs_one
import bingle.sharedui.generated.resources.picker_new_pattern
import bingle.sharedui.generated.resources.picker_preview_description
import bingle.sharedui.generated.resources.picker_title
import bingle.sharedui.generated.resources.play_pattern_won
import com.beam.bingle.feature.play.presentation.PatternOptionUi
import com.beam.bingle.feature.play.presentation.PatternPickerUi
import com.beam.bingle.feature.play.presentation.PlayEvent
import com.beam.bingle.ui.designsystem.BingleSizes
import com.beam.bingle.ui.designsystem.BingleSpacing
import com.beam.bingle.ui.designsystem.BingleTag
import com.beam.bingle.ui.designsystem.PatternPreview
import com.beam.bingle.ui.designsystem.patternName
import org.jetbrains.compose.resources.StringResource
import org.jetbrains.compose.resources.stringResource

/**
 * What a picker does; Play, setup step 3 and Game detail each send their own ViewModel's events (spec 012).
 * [onConfirm] is only used by a picker that does not save on each tap (setup step 3, spec 013 AC-8).
 */
internal class PatternPickerActions(
    val onToggle: (patternId: String) -> Unit,
    val onNewPattern: () -> Unit,
    val onConfirm: () -> Unit = {},
)

/** Play's picker (spec 003 AC-4 to AC-9; spec 005 AC-28): each tap is saved (spec 013 AC-2). */
internal fun playPickerActions(onEvent: (PlayEvent) -> Unit, onNewPattern: () -> Unit) = PatternPickerActions(
    onToggle = { onEvent(PlayEvent.TogglePattern(it)) },
    onNewPattern = onNewPattern,
)

/**
 * Choose one or more active Patterns, or draw a new one, in a sheet over Play or Game detail. Each tap is saved, so
 * the sheet has a close action and no confirm (spec 013 AC-1); a swipe down or back closes it too.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun PatternPickerSheet(
    picker: PatternPickerUi,
    actions: PatternPickerActions,
    onDismiss: () -> Unit,
    errorMessage: String? = null,
) {
    ModalBottomSheet(onDismissRequest = onDismiss) {
        PatternPickerContent(picker, actions, Modifier.navigationBarsPadding(), errorMessage = errorMessage, onClose = onDismiss)
    }
}

/**
 * The picker's options and buttons. [showTitle] is false when the screen gives the heading, as setup step 3 does with
 * its step indicator (spec 012 AC-10).
 */
@Composable
internal fun PatternPickerContent(
    picker: PatternPickerUi,
    actions: PatternPickerActions,
    modifier: Modifier = Modifier,
    confirmLabel: StringResource = Res.string.picker_confirm,
    showTitle: Boolean = true,
    errorMessage: String? = null,
    onClose: (() -> Unit)? = null,
) {
    Column(
        modifier.verticalScroll(rememberScrollState()).padding(BingleSpacing.medium),
        verticalArrangement = Arrangement.spacedBy(BingleSpacing.small),
    ) {
        if (showTitle) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(
                    stringResource(Res.string.picker_title),
                    style = MaterialTheme.typography.titleLarge,
                    modifier = Modifier.weight(1f).semantics { heading() },
                )
                if (picker.savesOnTap && onClose != null) {
                    TextButton(onClick = onClose, modifier = Modifier.heightIn(min = BingleSizes.minTouchTarget)) {
                        Text(stringResource(Res.string.action_close))
                    }
                }
            }
        }
        Text(stringResource(Res.string.picker_body), style = MaterialTheme.typography.bodyMedium)
        picker.options.forEach { option -> PatternOption(option, actions.onToggle) }
        // Spec 014 AC-15: the Game's lucky Patterns under a visible heading; hidden when it has none.
        if (picker.luckyOptions.isNotEmpty()) {
            Text(
                stringResource(Res.string.card_tag_lucky),
                style = MaterialTheme.typography.titleSmall,
                modifier = Modifier.padding(top = BingleSpacing.small).semantics { heading() },
            )
            picker.luckyOptions.forEach { option -> PatternOption(option, actions.onToggle) }
        }
        // Spec 013 AC-3: the only selected Pattern stays; say why the tap did nothing.
        if (picker.needsOneHint) {
            Text(
                stringResource(Res.string.picker_needs_one),
                color = MaterialTheme.colorScheme.error,
                style = MaterialTheme.typography.bodyMedium,
                modifier = Modifier.semantics { liveRegion = LiveRegionMode.Polite },
            )
        }
        // The editor opens on top; the selection waits in the ViewModel and comes back with the new Pattern (AC-28).
        OutlinedButton(
            onClick = actions.onNewPattern,
            enabled = picker.canCreate,
            modifier = Modifier.fillMaxWidth().heightIn(min = BingleSizes.minTouchTarget),
        ) { Text(stringResource(Res.string.picker_new_pattern)) }
        // A failed save keeps the selection, with the reason next to the button that failed.
        if (errorMessage != null) {
            Text(
                errorMessage,
                color = MaterialTheme.colorScheme.error,
                style = MaterialTheme.typography.bodyMedium,
                modifier = Modifier.semantics { liveRegion = LiveRegionMode.Polite },
            )
        }
        if (!picker.savesOnTap) {
            Button(
                onClick = actions.onConfirm,
                enabled = picker.canConfirm,
                modifier = Modifier.fillMaxWidth().heightIn(min = BingleSizes.primaryButton),
            ) { Text(stringResource(confirmLabel)) }
        }
    }
}

@Composable
private fun PatternOption(option: PatternOptionUi, onToggle: (patternId: String) -> Unit) {
    val name = patternName(option.name)
    Row(
        Modifier
            .fillMaxWidth()
            .heightIn(min = BingleSizes.minTouchTarget)
            .toggleable(value = option.isSelected, role = Role.Checkbox) { onToggle(option.id) },
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(BingleSpacing.medium),
    ) {
        Checkbox(checked = option.isSelected, onCheckedChange = null)
        PatternPreview(option.preview.toSet(), stringResource(Res.string.picker_preview_description, name))
        Text(name, style = MaterialTheme.typography.titleMedium, modifier = Modifier.weight(1f))
        if (option.isWon) BingleTag(stringResource(Res.string.play_pattern_won))
    }
}
