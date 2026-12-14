package com.beam.bingle.ui.play

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.Checkbox
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import bingle.sharedui.generated.resources.Res
import bingle.sharedui.generated.resources.picker_body
import bingle.sharedui.generated.resources.picker_confirm
import bingle.sharedui.generated.resources.picker_preview_description
import bingle.sharedui.generated.resources.picker_title
import bingle.sharedui.generated.resources.play_pattern_won
import com.beam.bingle.core.model.CardLayout
import com.beam.bingle.feature.play.presentation.PatternOptionUi
import com.beam.bingle.feature.play.presentation.PatternPickerUi
import com.beam.bingle.feature.play.presentation.PlayEvent
import com.beam.bingle.ui.designsystem.BingleSizes
import com.beam.bingle.ui.designsystem.BingleSpacing
import com.beam.bingle.ui.designsystem.BingleTag
import org.jetbrains.compose.resources.stringResource

/** Choose one or more active Patterns (spec 003 AC-4 to AC-9). "New pattern" arrives with spec 005. */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun PatternPickerSheet(picker: PatternPickerUi, onEvent: (PlayEvent) -> Unit) {
    ModalBottomSheet(onDismissRequest = { onEvent(PlayEvent.DismissPicker) }) {
        PatternPickerContent(picker, onEvent)
    }
}

@Composable
internal fun PatternPickerContent(picker: PatternPickerUi, onEvent: (PlayEvent) -> Unit) {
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

/** The shape on a small 5×5 grid: filled squares for the cells in it. */
@Composable
private fun PatternPreview(cells: Set<Int>, description: String) {
    val side = CardLayout.SIZE_PER_SIDE
    val colors = MaterialTheme.colorScheme
    Column(
        Modifier.semantics { contentDescription = description },
        verticalArrangement = Arrangement.spacedBy(BingleSizes.cellBorder),
    ) {
        for (row in 0 until side) {
            Row(horizontalArrangement = Arrangement.spacedBy(BingleSizes.cellBorder)) {
                for (column in 0 until side) {
                    val filled = row * side + column in cells
                    Box(
                        Modifier
                            .size(BingleSizes.previewCell)
                            .background(if (filled) colors.primary else colors.surface)
                            .border(BingleSizes.cellBorder, colors.outline),
                    )
                }
            }
        }
    }
}
