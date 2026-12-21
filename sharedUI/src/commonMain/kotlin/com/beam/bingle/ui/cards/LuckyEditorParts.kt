package com.beam.bingle.ui.cards

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.RadioButton
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.input.ImeAction
import bingle.sharedui.generated.resources.Res
import bingle.sharedui.generated.resources.action_keep_editing
import bingle.sharedui.generated.resources.action_save
import bingle.sharedui.generated.resources.editor_lucky_pattern_choose
import bingle.sharedui.generated.resources.editor_lucky_pattern_description
import bingle.sharedui.generated.resources.editor_lucky_pattern_hint
import bingle.sharedui.generated.resources.editor_lucky_pattern_label
import bingle.sharedui.generated.resources.editor_lucky_pattern_none
import bingle.sharedui.generated.resources.editor_lucky_shape_empty
import bingle.sharedui.generated.resources.editor_lucky_shape_label
import bingle.sharedui.generated.resources.editor_lucky_shape_new
import bingle.sharedui.generated.resources.editor_name_pattern_body
import bingle.sharedui.generated.resources.editor_name_pattern_title
import bingle.sharedui.generated.resources.pattern_editor_name_label
import bingle.sharedui.generated.resources.patterns_tag_builtin
import bingle.sharedui.generated.resources.picker_preview_description
import com.beam.bingle.core.common.PatternNameProblem
import com.beam.bingle.core.model.PatternRules
import com.beam.bingle.feature.cards.presentation.CardEditorEvent
import com.beam.bingle.feature.cards.presentation.CardEditorUiState
import com.beam.bingle.feature.cards.presentation.EditorDialog
import com.beam.bingle.feature.cards.presentation.LuckyPatternUi
import com.beam.bingle.ui.designsystem.BingleSizes
import com.beam.bingle.ui.designsystem.BingleSpacing
import com.beam.bingle.ui.designsystem.BingleTag
import com.beam.bingle.ui.designsystem.PatternPreview
import com.beam.bingle.ui.patterns.nameProblemText
import org.jetbrains.compose.resources.stringResource

/**
 * The lucky Pattern choice above the grid (spec 014 AC-7a to AC-7c): the chosen Pattern, or "None", opening a sheet of
 * the lucky Patterns with their previews. With one chosen, a hint says typing follows its Cells.
 */
@Composable
internal fun LuckyPatternChoice(state: CardEditorUiState, onEvent: (CardEditorEvent) -> Unit) {
    var isSheetOpen by remember { mutableStateOf(false) }
    val chosen = state.chosenPattern
    Column(verticalArrangement = Arrangement.spacedBy(BingleSpacing.small)) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(BingleSpacing.medium),
        ) {
            Text(stringResource(Res.string.editor_lucky_pattern_label), style = MaterialTheme.typography.titleSmall)
            val chosenName = chosen?.name ?: stringResource(Res.string.editor_lucky_pattern_none)
            // Read as "Pattern: +", not the bare name apart from its label.
            val description = stringResource(Res.string.editor_lucky_pattern_description, chosenName)
            OutlinedButton(
                onClick = { isSheetOpen = true },
                enabled = !state.isSaving,
                modifier = Modifier
                    .weight(1f)
                    .heightIn(min = BingleSizes.minTouchTarget)
                    .semantics { contentDescription = description },
            ) {
                Text(chosenName, maxLines = 1)
            }
        }
        if (chosen != null) {
            Text(
                stringResource(Res.string.editor_lucky_pattern_hint),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
    }
    if (isSheetOpen) {
        LuckyPatternSheet(
            patterns = state.luckyPatterns,
            chosenId = state.chosenPatternId,
            onChoose = { id ->
                isSheetOpen = false
                onEvent(CardEditorEvent.ChoosePattern(id))
            },
            onDismiss = { isSheetOpen = false },
        )
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun LuckyPatternSheet(patterns: List<LuckyPatternUi>, chosenId: String?, onChoose: (String?) -> Unit, onDismiss: () -> Unit) {
    ModalBottomSheet(onDismissRequest = onDismiss) {
        Column(
            Modifier.navigationBarsPadding().verticalScroll(rememberScrollState()).padding(BingleSpacing.medium).selectableGroup(),
            verticalArrangement = Arrangement.spacedBy(BingleSpacing.small),
        ) {
            Text(
                stringResource(Res.string.editor_lucky_pattern_choose),
                style = MaterialTheme.typography.titleLarge,
                modifier = Modifier.semantics { heading() },
            )
            ChoiceRow(selected = chosenId == null, onClick = { onChoose(null) }) {
                Text(stringResource(Res.string.editor_lucky_pattern_none), style = MaterialTheme.typography.titleMedium)
            }
            patterns.forEach { pattern ->
                ChoiceRow(selected = pattern.id == chosenId, onClick = { onChoose(pattern.id) }) {
                    PatternPreview(pattern.shape, stringResource(Res.string.picker_preview_description, pattern.name))
                    Text(pattern.name, style = MaterialTheme.typography.titleMedium, modifier = Modifier.weight(1f))
                    if (pattern.isBuiltIn) BingleTag(stringResource(Res.string.patterns_tag_builtin))
                }
            }
        }
    }
}

@Composable
private fun ChoiceRow(selected: Boolean, onClick: () -> Unit, content: @Composable androidx.compose.foundation.layout.RowScope.() -> Unit) {
    Row(
        Modifier
            .fillMaxWidth()
            .heightIn(min = BingleSizes.minTouchTarget)
            .selectable(selected = selected, role = Role.RadioButton, onClick = onClick),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(BingleSpacing.medium),
    ) {
        RadioButton(selected = selected, onClick = null)
        content()
    }
}

/** The shape the numbers make, with its lucky Pattern's name or "New pattern", live as Cells change (spec 014 AC-7). */
@Composable
internal fun LuckyShapePreview(state: CardEditorUiState) {
    val label = stringResource(Res.string.editor_lucky_shape_label)
    Column(verticalArrangement = Arrangement.spacedBy(BingleSpacing.small)) {
        Text(label, style = MaterialTheme.typography.titleSmall)
        if (state.luckyShape.isEmpty()) {
            Text(
                stringResource(Res.string.editor_lucky_shape_empty),
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        } else {
            val name = state.luckyShapeName ?: stringResource(Res.string.editor_lucky_shape_new)
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(BingleSpacing.medium)) {
                PatternPreview(state.luckyShape, stringResource(Res.string.picker_preview_description, name))
                Text(name, style = MaterialTheme.typography.titleMedium)
            }
        }
    }
}

/** Spec 014 AC-12: names the new lucky Pattern; the Card and the Pattern are saved together once it is named. */
@Composable
internal fun NameLuckyPatternDialog(dialog: EditorDialog.NameLuckyPattern, onEvent: (CardEditorEvent) -> Unit) {
    NameLuckyPatternDialog(
        name = dialog.name,
        problem = dialog.problem,
        onNameChange = { onEvent(CardEditorEvent.PatternNameChanged(it)) },
        onConfirm = { onEvent(CardEditorEvent.ConfirmPatternName) },
        onDismiss = { onEvent(CardEditorEvent.KeepEditing) },
        dismissLabel = stringResource(Res.string.action_keep_editing),
    )
}

/** The name prompt for a new lucky Pattern, from the Card editor or an import's review (spec 006 AC-31). */
@Composable
internal fun NameLuckyPatternDialog(
    name: String,
    problem: PatternNameProblem?,
    onNameChange: (String) -> Unit,
    onConfirm: () -> Unit,
    onDismiss: () -> Unit,
    dismissLabel: String,
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(stringResource(Res.string.editor_name_pattern_title)) },
        text = {
            Column(Modifier.verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(BingleSpacing.small)) {
                Text(stringResource(Res.string.editor_name_pattern_body))
                OutlinedTextField(
                    value = name,
                    onValueChange = onNameChange,
                    label = { Text(stringResource(Res.string.pattern_editor_name_label)) },
                    supportingText = problem?.let { { Text(nameProblemText(it, PatternRules.NAME_MAX_LENGTH)) } },
                    isError = problem != null,
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(imeAction = ImeAction.Done),
                    keyboardActions = KeyboardActions(onDone = { onConfirm() }),
                    modifier = Modifier.fillMaxWidth(),
                )
            }
        },
        confirmButton = { TextButton(onClick = onConfirm) { Text(stringResource(Res.string.action_save)) } },
        dismissButton = { TextButton(onClick = onDismiss) { Text(dismissLabel) } },
    )
}
