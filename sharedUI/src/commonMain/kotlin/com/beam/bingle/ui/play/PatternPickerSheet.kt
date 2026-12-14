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
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import bingle.sharedui.generated.resources.Res
import bingle.sharedui.generated.resources.picker_body
import bingle.sharedui.generated.resources.picker_confirm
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
import org.jetbrains.compose.resources.stringResource

/** Choose one or more active Patterns (spec 003 AC-4 to AC-9), or draw a new one (spec 005 AC-28). */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun PatternPickerSheet(picker: PatternPickerUi, onEvent: (PlayEvent) -> Unit, onNewPattern: () -> Unit) {
    ModalBottomSheet(onDismissRequest = { onEvent(PlayEvent.DismissPicker) }) {
        PatternPickerContent(picker, onEvent, onNewPattern)
    }
}

@Composable
internal fun PatternPickerContent(picker: PatternPickerUi, onEvent: (PlayEvent) -> Unit, onNewPattern: () -> Unit) {
    Column(
        Modifier.navigationBarsPadding().verticalScroll(rememberScrollState()).padding(BingleSpacing.medium),
        verticalArrangement = Arrangement.spacedBy(BingleSpacing.small),
    ) {
        Text(
            stringResource(Res.string.picker_title),
            style = MaterialTheme.typography.titleLarge,
            modifier = Modifier.semantics { heading() },
        )
        Text(stringResource(Res.string.picker_body), style = MaterialTheme.typography.bodyMedium)
        picker.options.forEach { option -> PatternOption(option, onEvent) }
        // The editor opens over Play; the selection waits in Play's state and comes back with the new Pattern (AC-28).
        OutlinedButton(
            onClick = onNewPattern,
            enabled = picker.canCreate,
            modifier = Modifier.fillMaxWidth().heightIn(min = BingleSizes.minTouchTarget),
        ) { Text(stringResource(Res.string.picker_new_pattern)) }
        Button(
            onClick = { onEvent(PlayEvent.ConfirmPicker) },
            enabled = picker.canConfirm,
            modifier = Modifier.fillMaxWidth().heightIn(min = BingleSizes.primaryButton),
        ) { Text(stringResource(Res.string.picker_confirm)) }
    }
}

@Composable
private fun PatternOption(option: PatternOptionUi, onEvent: (PlayEvent) -> Unit) {
    val name = patternName(option.name)
    Row(
        Modifier
            .fillMaxWidth()
            .heightIn(min = BingleSizes.minTouchTarget)
            .toggleable(value = option.isSelected, role = Role.Checkbox) { onEvent(PlayEvent.TogglePattern(option.id)) },
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(BingleSpacing.medium),
    ) {
        Checkbox(checked = option.isSelected, onCheckedChange = null)
        PatternPreview(option.preview.toSet(), stringResource(Res.string.picker_preview_description, name))
        Text(name, style = MaterialTheme.typography.titleMedium, modifier = Modifier.weight(1f))
        if (option.isWon) BingleTag(stringResource(Res.string.play_pattern_won))
    }
}
