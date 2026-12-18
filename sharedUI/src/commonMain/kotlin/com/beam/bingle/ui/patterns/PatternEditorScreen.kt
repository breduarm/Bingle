package com.beam.bingle.ui.patterns

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.tooling.preview.Preview
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import bingle.sharedui.generated.resources.Res
import bingle.sharedui.generated.resources.action_cancel
import bingle.sharedui.generated.resources.action_delete
import bingle.sharedui.generated.resources.action_discard
import bingle.sharedui.generated.resources.action_keep_editing
import bingle.sharedui.generated.resources.action_save
import bingle.sharedui.generated.resources.action_save_anyway
import bingle.sharedui.generated.resources.editor_label_counter
import bingle.sharedui.generated.resources.editor_label_counter_description
import bingle.sharedui.generated.resources.pattern_cell_count
import bingle.sharedui.generated.resources.pattern_delete_body
import bingle.sharedui.generated.resources.pattern_delete_body_in_use
import bingle.sharedui.generated.resources.pattern_delete_title
import bingle.sharedui.generated.resources.pattern_editor_clear
import bingle.sharedui.generated.resources.pattern_editor_more
import bingle.sharedui.generated.resources.pattern_editor_name_label
import bingle.sharedui.generated.resources.pattern_editor_name_placeholder
import bingle.sharedui.generated.resources.pattern_editor_shape_locked
import bingle.sharedui.generated.resources.pattern_editor_title_edit
import bingle.sharedui.generated.resources.pattern_editor_title_edit_lucky
import bingle.sharedui.generated.resources.pattern_editor_title_new
import bingle.sharedui.generated.resources.pattern_editor_title_new_lucky
import bingle.sharedui.generated.resources.pattern_error_delete
import bingle.sharedui.generated.resources.pattern_error_load
import bingle.sharedui.generated.resources.pattern_error_name_empty
import bingle.sharedui.generated.resources.pattern_error_name_taken
import bingle.sharedui.generated.resources.pattern_error_name_too_long
import bingle.sharedui.generated.resources.pattern_error_needs_cell
import bingle.sharedui.generated.resources.pattern_error_not_found
import bingle.sharedui.generated.resources.pattern_error_save
import bingle.sharedui.generated.resources.pattern_leave_invalid_body
import bingle.sharedui.generated.resources.pattern_leave_invalid_title
import bingle.sharedui.generated.resources.pattern_leave_valid_body
import bingle.sharedui.generated.resources.pattern_leave_valid_title
import bingle.sharedui.generated.resources.pattern_same_shape_body
import bingle.sharedui.generated.resources.pattern_same_shape_title
import bingle.sharedui.generated.resources.pattern_shape_taken_body
import bingle.sharedui.generated.resources.pattern_shape_taken_title
import com.beam.bingle.core.common.PatternNameProblem
import com.beam.bingle.core.model.BuiltInPattern
import com.beam.bingle.core.model.CardLayout
import com.beam.bingle.core.model.Column as BingoColumn
import com.beam.bingle.core.model.PatternId
import com.beam.bingle.core.model.PatternKind
import com.beam.bingle.core.model.PatternName
import com.beam.bingle.feature.patterns.presentation.BuiltInPatternNames
import com.beam.bingle.feature.patterns.presentation.PatternCellUi
import com.beam.bingle.feature.patterns.presentation.PatternEditorDialog
import com.beam.bingle.feature.patterns.presentation.PatternEditorEffect
import com.beam.bingle.feature.patterns.presentation.PatternEditorError
import com.beam.bingle.feature.patterns.presentation.PatternEditorEvent
import com.beam.bingle.feature.patterns.presentation.PatternEditorUiState
import com.beam.bingle.feature.patterns.presentation.PatternEditorViewModel
import com.beam.bingle.ui.designsystem.BingleAlert
import com.beam.bingle.ui.designsystem.BingleAlertAction
import com.beam.bingle.ui.designsystem.BingleSpacing
import com.beam.bingle.ui.designsystem.BingleTheme
import com.beam.bingle.ui.designsystem.CenteredMessage
import com.beam.bingle.ui.designsystem.patternName
import org.jetbrains.compose.resources.pluralStringResource
import org.jetbrains.compose.resources.stringResource
import org.koin.compose.viewmodel.koinViewModel
import org.koin.core.parameter.parametersOf

/**
 * The Pattern editor (spec 005 AC-8 to AC-24). [patternId] is null for a new Pattern. The built-ins' names are
 * this app's strings, passed to the shared rules so a custom name can't repeat one in the shown language (AC-14).
 * [lucky]: a new lucky Pattern (spec 014 AC-30a); a saved one keeps its own kind.
 */
@Composable
fun PatternEditorRoute(patternId: String?, onSaved: (patternId: String) -> Unit, onClose: () -> Unit, lucky: Boolean = false) {
    val builtInNames = BuiltInPattern.entries.map { patternName(PatternName.BuiltIn(it)) }
    val viewModel: PatternEditorViewModel = koinViewModel(key = "patternEditor:${patternId.orEmpty()}:$lucky") {
        val names = BuiltInPatternNames(builtInNames)
        when {
            patternId != null -> parametersOf(names, PatternId(patternId))
            lucky -> parametersOf(names, PatternKind.LUCKY)
            else -> parametersOf(names)
        }
    }
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val currentOnSaved by rememberUpdatedState(onSaved)
    val currentOnClose by rememberUpdatedState(onClose)
    LaunchedEffect(viewModel) {
        viewModel.effects.collect { effect ->
            when (effect) {
                is PatternEditorEffect.Saved -> currentOnSaved(effect.patternId)
                PatternEditorEffect.Closed -> currentOnClose()
            }
        }
    }
    PatternEditorScreen(state, viewModel::onEvent)
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun PatternEditorScreen(state: PatternEditorUiState, onEvent: (PatternEditorEvent) -> Unit) {
    // Every way out goes through Leave, which closes at once or asks first (AC-18 to AC-21).
    BackHandler { onEvent(PatternEditorEvent.Leave) }
    val focusManager = LocalFocusManager.current
    Scaffold(
        topBar = {
            TopAppBar(
                title = {
                    val title = when {
                        state.isLucky && state.isNew -> Res.string.pattern_editor_title_new_lucky
                        state.isLucky -> Res.string.pattern_editor_title_edit_lucky
                        state.isNew -> Res.string.pattern_editor_title_new
                        else -> Res.string.pattern_editor_title_edit
                    }
                    Text(stringResource(title))
                },
                navigationIcon = {
                    TextButton(onClick = { onEvent(PatternEditorEvent.Leave) }, enabled = !state.isSaving) {
                        Text(stringResource(Res.string.action_cancel))
                    }
                },
                actions = {
                    TextButton(onClick = { onEvent(PatternEditorEvent.Save) }, enabled = state.canEdit) {
                        Text(stringResource(Res.string.action_save))
                    }
                    if (state.canDelete) DeleteMenu(onEvent)
                },
            )
        },
    ) { padding ->
        val modifier = Modifier.fillMaxSize().padding(padding)
        when {
            state.isLoading -> Box(modifier)
            state.cells.isEmpty() -> CenteredMessage(
                stringResource(if (state.error == PatternEditorError.NOT_FOUND) Res.string.pattern_error_not_found else Res.string.pattern_error_load),
                modifier,
            )
            else -> Column(
                modifier.verticalScroll(rememberScrollState()).padding(BingleSpacing.medium),
                verticalArrangement = Arrangement.spacedBy(BingleSpacing.medium),
            ) {
                // Not focused on open: the user draws first, then names (UX notes).
                NameField(state, onEvent, onDone = { focusManager.clearFocus() })
                CountRow(state, onEvent)
                // Spec 014 AC-30b: a saved lucky Pattern's shape is shown, not edited; only its name can change.
                if (!state.canEditShape) {
                    Text(
                        stringResource(Res.string.pattern_editor_shape_locked),
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
                PatternGrid(
                    state.cells,
                    enabled = state.canEdit && state.canEditShape,
                    onToggle = { index ->
                        focusManager.clearFocus()
                        onEvent(PatternEditorEvent.ToggleCell(index))
                    },
                )
                if (state.needsCell) ErrorText(stringResource(Res.string.pattern_error_needs_cell))
                when (state.error) {
                    PatternEditorError.SAVE_FAILED -> ErrorText(stringResource(Res.string.pattern_error_save))
                    PatternEditorError.DELETE_FAILED -> ErrorText(stringResource(Res.string.pattern_error_delete))
                    else -> Unit
                }
            }
        }
    }
    EditorDialogs(state.dialog, onEvent)
}

@Composable
private fun NameField(state: PatternEditorUiState, onEvent: (PatternEditorEvent) -> Unit, onDone: () -> Unit) {
    val problem = state.nameProblem
    val counterDescription = stringResource(Res.string.editor_label_counter_description, state.nameLength, state.maxNameLength)
    OutlinedTextField(
        value = state.name,
        onValueChange = { onEvent(PatternEditorEvent.NameChanged(it)) },
        label = { Text(stringResource(Res.string.pattern_editor_name_label)) },
        placeholder = { Text(stringResource(Res.string.pattern_editor_name_placeholder)) },
        supportingText = {
            if (problem != null) {
                Text(nameProblemText(problem, state.maxNameLength))
            } else {
                Text(
                    stringResource(Res.string.editor_label_counter, state.nameLength, state.maxNameLength),
                    modifier = Modifier.semantics { contentDescription = counterDescription },
                )
            }
        },
        isError = problem != null,
        singleLine = true,
        enabled = state.canEdit,
        keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Sentences, imeAction = ImeAction.Done),
        keyboardActions = KeyboardActions(onDone = { onDone() }),
        modifier = Modifier.fillMaxWidth(),
    )
}

@Composable
internal fun nameProblemText(problem: PatternNameProblem, max: Int): String = when (problem) {
    PatternNameProblem.EMPTY -> stringResource(Res.string.pattern_error_name_empty)
    PatternNameProblem.TOO_LONG -> stringResource(Res.string.pattern_error_name_too_long, max)
    PatternNameProblem.TAKEN -> stringResource(Res.string.pattern_error_name_taken)
}

/** "9 cells" and Clear (AC-10). The count is announced as it changes. */
@Composable
private fun CountRow(state: PatternEditorUiState, onEvent: (PatternEditorEvent) -> Unit) {
    Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
        Text(
            pluralStringResource(Res.plurals.pattern_cell_count, state.cellCount, state.cellCount),
            style = MaterialTheme.typography.titleMedium,
            modifier = Modifier.weight(1f).semantics { liveRegion = LiveRegionMode.Polite },
        )
        OutlinedButton(onClick = { onEvent(PatternEditorEvent.Clear) }, enabled = state.canEdit && state.canEditShape && state.cellCount > 0) {
            Text(stringResource(Res.string.pattern_editor_clear))
        }
    }
}

@Composable
private fun ErrorText(text: String) {
    Text(
        text,
        color = MaterialTheme.colorScheme.error,
        style = MaterialTheme.typography.bodyMedium,
        modifier = Modifier.semantics { liveRegion = LiveRegionMode.Polite },
    )
}

/** Delete sits in the overflow menu, away from Save (UX notes). No icon library yet: a "⋮" text glyph. */
@Composable
private fun DeleteMenu(onEvent: (PatternEditorEvent) -> Unit) {
    var expanded by remember { mutableStateOf(false) }
    val more = stringResource(Res.string.pattern_editor_more)
    Box {
        TextButton(onClick = { expanded = true }, modifier = Modifier.semantics { contentDescription = more }) {
            Text("⋮", style = MaterialTheme.typography.titleLarge, modifier = Modifier.clearAndSetSemantics {})
        }
        DropdownMenu(expanded = expanded, onDismissRequest = { expanded = false }) {
            DropdownMenuItem(
                text = { Text(stringResource(Res.string.action_delete), color = MaterialTheme.colorScheme.error) },
                onClick = {
                    expanded = false
                    onEvent(PatternEditorEvent.Delete)
                },
            )
        }
    }
}

@Composable
private fun EditorDialogs(dialog: PatternEditorDialog?, onEvent: (PatternEditorEvent) -> Unit) {
    val keepEditing = BingleAlertAction(stringResource(Res.string.action_keep_editing)) { onEvent(PatternEditorEvent.KeepEditing) }
    val discard = BingleAlertAction(stringResource(Res.string.action_discard), destructive = true) { onEvent(PatternEditorEvent.Discard) }
    when (dialog) {
        null -> Unit
        // Spec 014 AC-31: two lucky Patterns never share a shape.
        is PatternEditorDialog.ShapeTaken -> BingleAlert(
            title = stringResource(Res.string.pattern_shape_taken_title, patternName(dialog.name)),
            body = stringResource(Res.string.pattern_shape_taken_body),
            actions = listOf(keepEditing),
            onDismiss = { onEvent(PatternEditorEvent.KeepEditing) },
        )
        is PatternEditorDialog.SameShape -> BingleAlert(
            title = stringResource(Res.string.pattern_same_shape_title, patternName(dialog.name)),
            body = stringResource(Res.string.pattern_same_shape_body),
            actions = listOf(
                BingleAlertAction(stringResource(Res.string.action_save_anyway)) { onEvent(PatternEditorEvent.SaveAnyway) },
                keepEditing,
            ),
            onDismiss = keepEditing.onClick,
        )
        PatternEditorDialog.LeaveSavable -> BingleAlert(
            title = stringResource(Res.string.pattern_leave_valid_title),
            body = stringResource(Res.string.pattern_leave_valid_body),
            actions = listOf(
                BingleAlertAction(stringResource(Res.string.action_save)) { onEvent(PatternEditorEvent.Save) },
                discard,
                keepEditing,
            ),
            onDismiss = keepEditing.onClick,
        )
        PatternEditorDialog.LeaveUnsavable -> BingleAlert(
            title = stringResource(Res.string.pattern_leave_invalid_title),
            body = stringResource(Res.string.pattern_leave_invalid_body),
            actions = listOf(discard, keepEditing),
            onDismiss = keepEditing.onClick,
        )
        is PatternEditorDialog.ConfirmDelete -> BingleAlert(
            title = stringResource(Res.string.pattern_delete_title),
            body = dialog.activeGameCount?.takeIf { it > 0 }?.let { pluralStringResource(Res.plurals.pattern_delete_body_in_use, it, it) }
                ?: stringResource(Res.string.pattern_delete_body),
            actions = listOf(
                BingleAlertAction(stringResource(Res.string.action_delete), destructive = true) { onEvent(PatternEditorEvent.ConfirmDelete) },
                BingleAlertAction(stringResource(Res.string.action_cancel)) { onEvent(PatternEditorEvent.KeepEditing) },
            ),
            onDismiss = { onEvent(PatternEditorEvent.KeepEditing) },
        )
    }
}

// Previews. The states are built by hand: the rules that produce them live in the ViewModel.

private fun previewCells(selected: Set<Int>): List<PatternCellUi> = (0 until CardLayout.CELL_COUNT).map { index ->
    PatternCellUi(
        index = index,
        column = BingoColumn.entries[index % CardLayout.SIZE_PER_SIDE],
        row = index / CardLayout.SIZE_PER_SIDE + 1,
        isCenter = index == CardLayout.CENTER,
        isSelected = index in selected,
    )
}

private val letterT = setOf(0, 1, 2, 3, 4, 7, 12, 17, 22)

/** Spec 014 AC-30b: a saved lucky Pattern can be renamed; its shape is shown, locked. No FREE center. */
@Preview
@Composable
private fun PatternEditorLuckyLockedPreview() = BingleTheme {
    PatternEditorScreen(
        PatternEditorUiState(
            isNew = false,
            cells = previewCells(setOf(0, 24)).map { it.copy(isCenter = false) },
            cellCount = 2,
            name = "Diagonal ends",
            nameLength = 13,
            isLucky = true,
            canEditShape = false,
        ),
        onEvent = {},
    )
}

/** Spec 014 AC-30a: two lucky Patterns never share a shape. */
@Preview
@Composable
private fun PatternEditorShapeTakenPreview() = BingleTheme {
    PatternEditorScreen(
        PatternEditorUiState(
            isNew = true,
            cells = previewCells(setOf(0, 24)).map { it.copy(isCenter = false) },
            cellCount = 2,
            name = "Corners",
            nameLength = 7,
            isLucky = true,
            dialog = PatternEditorDialog.ShapeTaken(PatternName.Custom("Diagonal ends")),
        ),
        onEvent = {},
    )
}

@Preview
@Composable
private fun PatternEditorBlankPreview() = BingleTheme {
    PatternEditorScreen(PatternEditorUiState(isNew = true, cells = previewCells(emptySet())), onEvent = {})
}

@Preview
@Composable
private fun PatternEditorEditingPreview() = BingleTheme {
    PatternEditorScreen(
        PatternEditorUiState(isNew = false, cells = previewCells(letterT), cellCount = 9, name = "Letter T", nameLength = 8),
        onEvent = {},
    )
}

@Preview
@Composable
private fun PatternEditorErrorsPreview() = BingleTheme {
    PatternEditorScreen(
        PatternEditorUiState(
            isNew = true,
            cells = previewCells(setOf(CardLayout.CENTER)),
            cellCount = 1,
            name = "Blackout",
            nameLength = 8,
            nameProblem = PatternNameProblem.TAKEN,
            needsCell = true,
            error = PatternEditorError.SAVE_FAILED,
        ),
        onEvent = {},
    )
}

@Preview
@Composable
private fun PatternEditorDeletePreview() = BingleTheme {
    PatternEditorScreen(
        PatternEditorUiState(
            isNew = false,
            cells = previewCells(letterT),
            cellCount = 9,
            name = "Letter T",
            nameLength = 8,
            dialog = PatternEditorDialog.ConfirmDelete(activeGameCount = 2),
        ),
        onEvent = {},
    )
}

@Preview
@Composable
private fun PatternEditorNotFoundPreview() = BingleTheme {
    PatternEditorScreen(PatternEditorUiState(isNew = false, error = PatternEditorError.NOT_FOUND), onEvent = {})
}
