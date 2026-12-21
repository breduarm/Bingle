package com.beam.bingle.ui.cards

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.MaterialTheme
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
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import bingle.sharedui.generated.resources.Res
import bingle.sharedui.generated.resources.action_cancel
import bingle.sharedui.generated.resources.action_delete
import bingle.sharedui.generated.resources.action_discard
import bingle.sharedui.generated.resources.action_discard_changes
import bingle.sharedui.generated.resources.action_done
import bingle.sharedui.generated.resources.action_keep_changes
import bingle.sharedui.generated.resources.action_keep_editing
import bingle.sharedui.generated.resources.action_save
import bingle.sharedui.generated.resources.action_save_anyway
import bingle.sharedui.generated.resources.action_save_as_draft
import bingle.sharedui.generated.resources.editor_delete_body
import bingle.sharedui.generated.resources.editor_delete_title
import bingle.sharedui.generated.resources.editor_duplicate_body
import bingle.sharedui.generated.resources.editor_duplicate_title
import bingle.sharedui.generated.resources.editor_empty_as_free
import bingle.sharedui.generated.resources.editor_error_delete
import bingle.sharedui.generated.resources.editor_error_flagged
import bingle.sharedui.generated.resources.editor_error_label_too_long
import bingle.sharedui.generated.resources.editor_error_load
import bingle.sharedui.generated.resources.editor_error_missing
import bingle.sharedui.generated.resources.editor_error_needs_number
import bingle.sharedui.generated.resources.editor_error_save
import bingle.sharedui.generated.resources.editor_label_counter
import bingle.sharedui.generated.resources.editor_label_counter_description
import bingle.sharedui.generated.resources.editor_label_label
import bingle.sharedui.generated.resources.editor_label_placeholder
import bingle.sharedui.generated.resources.editor_leave_import_body
import bingle.sharedui.generated.resources.editor_leave_import_title
import bingle.sharedui.generated.resources.editor_leave_invalid_body
import bingle.sharedui.generated.resources.editor_leave_invalid_title
import bingle.sharedui.generated.resources.editor_leave_valid_body
import bingle.sharedui.generated.resources.editor_leave_valid_title
import bingle.sharedui.generated.resources.editor_missing_cells
import bingle.sharedui.generated.resources.editor_reason_duplicate
import bingle.sharedui.generated.resources.editor_reason_out_of_range
import bingle.sharedui.generated.resources.editor_title_edit
import bingle.sharedui.generated.resources.editor_title_edit_lucky
import bingle.sharedui.generated.resources.editor_title_new
import bingle.sharedui.generated.resources.editor_title_new_lucky
import bingle.sharedui.generated.resources.import_editor_empty_kept_missing
import bingle.sharedui.generated.resources.import_editor_title
import bingle.sharedui.generated.resources.import_reason_check
import bingle.sharedui.generated.resources.import_reason_unreadable
import bingle.sharedui.generated.resources.import_remove
import com.beam.bingle.core.model.BuiltInPattern
import com.beam.bingle.core.model.CardId
import com.beam.bingle.core.model.CardKind
import com.beam.bingle.core.model.CardLayout
import com.beam.bingle.core.model.CellFlag
import com.beam.bingle.core.model.Column
import com.beam.bingle.core.model.GameId
import com.beam.bingle.core.model.PatternName
import com.beam.bingle.feature.cards.importing.presentation.ImportFlag
import com.beam.bingle.feature.cards.presentation.CardEditorEffect
import com.beam.bingle.feature.cards.presentation.CardEditorEvent
import com.beam.bingle.feature.cards.presentation.CardEditorUiState
import com.beam.bingle.feature.cards.presentation.CardEditorViewModel
import com.beam.bingle.feature.cards.presentation.CellUi
import com.beam.bingle.feature.cards.presentation.EditorDialog
import com.beam.bingle.feature.cards.presentation.EditorError
import com.beam.bingle.feature.cards.presentation.KeypadMode
import com.beam.bingle.feature.cards.presentation.LuckyPatternUi
import com.beam.bingle.feature.cards.presentation.RegularPatternNames
import com.beam.bingle.ui.designsystem.BingleAlert
import com.beam.bingle.ui.designsystem.BingleAlertAction
import com.beam.bingle.ui.designsystem.BingleSizes
import com.beam.bingle.ui.designsystem.BingleSpacing
import com.beam.bingle.ui.designsystem.BingleTheme
import com.beam.bingle.ui.designsystem.CenteredMessage
import com.beam.bingle.ui.designsystem.patternName
import org.jetbrains.compose.resources.pluralStringResource
import org.jetbrains.compose.resources.stringResource
import org.koin.compose.viewmodel.koinViewModel
import org.koin.core.parameter.parametersOf

/**
 * @param cardId the Card or Draft to edit, or null for a new Card (spec 002 AC-3, AC-39).
 * @param lucky a new lucky Card (spec 014 AC-6). An edited Card keeps its kind. The regular built-ins' names are this
 *   app's strings, so a lucky Card of a built-in's shape names its Pattern in the shown language (AC-12).
 */
@Composable
fun CardEditorRoute(
    gameId: String,
    cardId: String?,
    onClose: () -> Unit,
    lucky: Boolean = false,
) {
    val regularNames = RegularPatternNames(BuiltInPattern.entries.map { patternName(PatternName.BuiltIn(it)) })
    val viewModel: CardEditorViewModel = koinViewModel(key = "cardEditor:$gameId:${cardId.orEmpty()}:$lucky") {
        when {
            cardId != null -> parametersOf(GameId(gameId), CardId(cardId), regularNames)
            lucky -> parametersOf(GameId(gameId), CardKind.LUCKY_NUMBERS, regularNames)
            else -> parametersOf(GameId(gameId), regularNames)
        }
    }
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val currentOnClose by rememberUpdatedState(onClose)
    LaunchedEffect(viewModel) {
        viewModel.effects.collect { effect ->
            when (effect) {
                CardEditorEffect.Close -> currentOnClose()
            }
        }
    }
    CardEditorScreen(state = state, onEvent = viewModel::onEvent)
}

/**
 * @param region in an import's review, the part of its page the Card was read from (spec 006 AC-25a), to compare with.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun CardEditorScreen(state: CardEditorUiState, onEvent: (CardEditorEvent) -> Unit, region: ImageBitmap? = null) {
    // Every way out goes through Leave, which closes at once or asks first (AC-32, AC-34, AC-36).
    BackHandler { onEvent(CardEditorEvent.Leave) }
    val focusManager = LocalFocusManager.current
    // The keypad hides while the label is being typed with the system keyboard (plan decision 3).
    var isLabelFocused by remember { mutableStateOf(false) }
    val opened = !state.isLoading && state.error != EditorError.LoadFailed

    Scaffold(
        topBar = {
            TopAppBar(
                title = {
                    val title = when {
                        // Spec 006 UX notes: a Card of an import's review.
                        state.isImport -> Res.string.import_editor_title
                        state.isLuckyNumbers && state.isNew -> Res.string.editor_title_new_lucky
                        state.isLuckyNumbers -> Res.string.editor_title_edit_lucky
                        state.isNew -> Res.string.editor_title_new
                        else -> Res.string.editor_title_edit
                    }
                    Text(stringResource(title))
                },
                navigationIcon = {
                    TextButton(onClick = { onEvent(CardEditorEvent.Leave) }, enabled = !state.isSaving) {
                        Text(stringResource(Res.string.action_cancel))
                    }
                },
                actions = {
                    if (state.canDelete) {
                        // In an import, "Remove from import", with no prompt (spec 006 AC-32).
                        TextButton(onClick = { onEvent(CardEditorEvent.Delete) }, enabled = !state.isSaving) {
                            Text(stringResource(if (state.isImport) Res.string.import_remove else Res.string.action_delete))
                        }
                    }
                    // "Done" in an import: it changes the review list, not the Game (spec 006 AC-28).
                    TextButton(onClick = { onEvent(CardEditorEvent.Save) }, enabled = opened && !state.isSaving) {
                        Text(stringResource(if (state.isImport) Res.string.action_done else Res.string.action_save))
                    }
                },
            )
        },
        bottomBar = {
            val keypad = state.keypad
            val focused = state.focusedIndex
            if (opened && keypad != null && focused != null && !isLabelFocused) {
                CardKeypad(keypad, focused, onEvent)
            }
        },
    ) { padding ->
        val modifier = Modifier.fillMaxSize().padding(padding)
        when {
            state.isLoading -> Box(modifier)
            state.error == EditorError.LoadFailed -> CenteredMessage(stringResource(Res.string.editor_error_load), modifier)
            // The keypad is the bottom bar, so this height is what is left above it.
            else -> BoxWithConstraints(modifier) {
                // A lucky Card leaves most Cells empty on purpose: its shape preview says what is saved instead.
                // Missing Cells (spec 006 AC-29) are said on any Card.
                val hasTagLine = (!state.isLuckyNumbers && state.emptyCount > 0) || state.missingCount > 0
                val gridWidth = cardGridWidth(maxWidth, maxHeight, hasTagLine, hasPatternChoice = state.isLuckyNumbers)
                Column(
                    // Scrolls on a small screen; the keypad stays pinned below (plan risks).
                    Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(BingleSpacing.medium),
                    verticalArrangement = Arrangement.spacedBy(BingleSpacing.medium),
                ) {
                    LabelField(
                        state,
                        onEvent,
                        // "Done" leaves the label, so the keypad comes back.
                        onDone = { focusManager.clearFocus() },
                        modifier = Modifier.fillMaxWidth().onFocusChanged { isLabelFocused = it.isFocused },
                    )
                    if (hasTagLine) TagLine(state)
                    if (state.isLuckyNumbers) LuckyPatternChoice(state, onEvent)
                    region?.let {
                        // Spec 006 AC-25a: what is printed, to compare with what was read.
                        Image(
                            it,
                            contentDescription = null,
                            contentScale = ContentScale.Fit,
                            modifier = Modifier.fillMaxWidth().heightIn(max = BingleSizes.importRegionMaxHeight),
                        )
                    }
                    CardGrid(
                        state.cells,
                        onEvent = { event ->
                            focusManager.clearFocus() // leave the label, show the keypad
                            onEvent(event)
                        },
                        modifier = Modifier.width(gridWidth).align(Alignment.CenterHorizontally),
                    )
                    FlagReasons(state.cells)
                    EditorMessage(state.error)
                    if (state.isLuckyNumbers) LuckyShapePreview(state)
                }
            }
        }
    }

    EditorDialogs(state.dialog, onEvent)
}

/**
 * The whole Card fits above the keypad, so the user never scrolls to reach the last row. The grid shrinks to the
 * height left over, but a Cell never goes under the 48dp touch target: on a very small screen the content scrolls,
 * and the focused Cell is kept in view.
 */
private fun cardGridWidth(maxWidth: Dp, maxHeight: Dp, hasTagLine: Boolean, hasPatternChoice: Boolean): Dp {
    val columns = CardLayout.SIZE_PER_SIDE
    val gaps = BingleSizes.cellGap * (columns - 1)
    // Padding, the label with its counter, the column headers and the gaps around them (measured on a 360dp phone).
    val reserved = 160.dp + (if (hasTagLine) 40.dp else 0.dp) + (if (hasPatternChoice) 64.dp else 0.dp)
    val cell = maxOf(BingleSizes.minTouchTarget, (maxHeight - reserved - gaps) / columns)
    return minOf(maxWidth - BingleSpacing.medium * 2, cell * columns + gaps)
}

/**
 * The count of empty Cells that Save stores as FREE (spec 008 AC-14), and of Missing Cells that it never does (spec 006
 * AC-29). The kind is in the title (spec 014 AC-6, AC-8).
 */
@Composable
private fun TagLine(state: CardEditorUiState) {
    Column(verticalArrangement = Arrangement.spacedBy(BingleSpacing.small)) {
        if (state.missingCount > 0) {
            Text(
                pluralStringResource(Res.plurals.editor_missing_cells, state.missingCount, state.missingCount),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.error,
                maxLines = 2,
            )
        }
        if (!state.isLuckyNumbers && state.emptyCount > 0) {
            // Spec 006 AC-29: an import keeps them as missing, not FREE.
            val note = if (state.isImport) Res.plurals.import_editor_empty_kept_missing else Res.plurals.editor_empty_as_free
            Text(
                pluralStringResource(note, state.emptyCount, state.emptyCount),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 2,
            )
        }
    }
}

@Composable
private fun LabelField(state: CardEditorUiState, onEvent: (CardEditorEvent) -> Unit, onDone: () -> Unit, modifier: Modifier) {
    val tooLong = state.error == EditorError.LabelTooLong
    val counterDescription = stringResource(Res.string.editor_label_counter_description, state.labelLength, state.maxLabelLength)
    OutlinedTextField(
        value = state.label,
        onValueChange = { onEvent(CardEditorEvent.LabelChanged(it)) },
        label = { Text(stringResource(Res.string.editor_label_label)) },
        placeholder = { Text(stringResource(Res.string.editor_label_placeholder)) },
        supportingText = {
            if (tooLong) {
                Text(stringResource(Res.string.editor_error_label_too_long, state.maxLabelLength))
            } else {
                // The field stops at the limit, and the counter shows it (AC-15).
                Text(
                    stringResource(Res.string.editor_label_counter, state.labelLength, state.maxLabelLength),
                    modifier = Modifier.semantics { contentDescription = counterDescription },
                )
            }
        },
        isError = tooLong,
        singleLine = true,
        enabled = !state.isSaving,
        keyboardOptions = KeyboardOptions(imeAction = ImeAction.Done),
        keyboardActions = KeyboardActions(onDone = { onDone() }),
        modifier = modifier,
    )
}

/** The inline reason for each flagged Cell, in text, so the grid's markers never rely on color (AC-21, AC-22). */
@Composable
private fun FlagReasons(cells: List<CellUi>) {
    val flagged = cells.filter { it.flags.isNotEmpty() || it.readFlag == ImportFlag.CHECK || it.readFlag == ImportFlag.UNREADABLE }
    if (flagged.isEmpty()) return
    Column(verticalArrangement = Arrangement.spacedBy(BingleSpacing.small)) {
        flagged.forEach { cell ->
            // Spec 006 AC-26, AC-28: what reading found, until the Cell changes.
            when (cell.readFlag) {
                ImportFlag.CHECK -> ReasonText(stringResource(Res.string.import_reason_check, cell.column.name, cell.row, cell.text))
                ImportFlag.UNREADABLE -> ReasonText(stringResource(Res.string.import_reason_unreadable, cell.column.name, cell.row))
                ImportFlag.MISSING, null -> Unit
            }
            if (CellFlag.OUT_OF_RANGE in cell.flags) {
                ReasonText(
                    stringResource(
                        Res.string.editor_reason_out_of_range,
                        cell.column.name, cell.row, cell.text, cell.rangeStart, cell.rangeEnd,
                    ),
                )
            }
            if (CellFlag.DUPLICATE in cell.flags) {
                ReasonText(stringResource(Res.string.editor_reason_duplicate, cell.column.name, cell.row, cell.text))
            }
        }
    }
}

@Composable
private fun ReasonText(text: String) {
    Text(text, color = MaterialTheme.colorScheme.error, style = MaterialTheme.typography.bodyMedium)
}

@Composable
private fun EditorMessage(error: EditorError?) {
    val message = when (error) {
        EditorError.NeedsANumber -> stringResource(Res.string.editor_error_needs_number)
        EditorError.FlaggedCells -> stringResource(Res.string.editor_error_flagged)
        EditorError.MissingCells -> stringResource(Res.string.editor_error_missing)
        EditorError.SaveFailed -> stringResource(Res.string.editor_error_save)
        EditorError.DeleteFailed -> stringResource(Res.string.editor_error_delete)
        // Shown by the label field, and in place of the editor.
        EditorError.LabelTooLong, EditorError.LoadFailed, null -> null
    } ?: return
    ReasonText(message)
}

@Composable
private fun EditorDialogs(dialog: EditorDialog?, onEvent: (CardEditorEvent) -> Unit) {
    val keepEditing = BingleAlertAction(stringResource(Res.string.action_keep_editing)) { onEvent(CardEditorEvent.KeepEditing) }
    val discard = BingleAlertAction(stringResource(Res.string.action_discard), destructive = true) { onEvent(CardEditorEvent.Discard) }
    when (dialog) {
        null -> Unit
        is EditorDialog.NameLuckyPattern -> NameLuckyPatternDialog(dialog, onEvent)
        EditorDialog.LeaveInvalid -> BingleAlert(
            title = stringResource(Res.string.editor_leave_invalid_title),
            body = stringResource(Res.string.editor_leave_invalid_body),
            actions = listOf(
                BingleAlertAction(stringResource(Res.string.action_save_as_draft)) { onEvent(CardEditorEvent.SaveAsDraft) },
                discard,
                keepEditing,
            ),
            onDismiss = keepEditing.onClick,
        )
        EditorDialog.LeaveValid -> BingleAlert(
            title = stringResource(Res.string.editor_leave_valid_title),
            body = stringResource(Res.string.editor_leave_valid_body),
            actions = listOf(
                BingleAlertAction(stringResource(Res.string.action_save)) { onEvent(CardEditorEvent.Save) },
                discard,
                keepEditing,
            ),
            onDismiss = keepEditing.onClick,
        )
        // Spec 006 AC-28: an import's Card; "Keep changes" writes them into the import.
        EditorDialog.LeaveImport -> BingleAlert(
            title = stringResource(Res.string.editor_leave_import_title),
            body = stringResource(Res.string.editor_leave_import_body),
            actions = listOf(
                BingleAlertAction(stringResource(Res.string.action_keep_changes)) { onEvent(CardEditorEvent.Save) },
                BingleAlertAction(stringResource(Res.string.action_discard_changes), destructive = true) { onEvent(CardEditorEvent.Discard) },
                keepEditing,
            ),
            onDismiss = keepEditing.onClick,
        )
        EditorDialog.DuplicateCard -> BingleAlert(
            title = stringResource(Res.string.editor_duplicate_title),
            body = stringResource(Res.string.editor_duplicate_body),
            actions = listOf(
                BingleAlertAction(stringResource(Res.string.action_save_anyway)) { onEvent(CardEditorEvent.SaveAnyway) },
                keepEditing,
            ),
            onDismiss = keepEditing.onClick,
        )
        EditorDialog.ConfirmDelete -> BingleAlert(
            title = stringResource(Res.string.editor_delete_title),
            body = stringResource(Res.string.editor_delete_body),
            actions = listOf(
                BingleAlertAction(stringResource(Res.string.action_delete), destructive = true) { onEvent(CardEditorEvent.ConfirmDelete) },
                BingleAlertAction(stringResource(Res.string.action_cancel)) { onEvent(CardEditorEvent.KeepEditing) },
            ),
            onDismiss = { onEvent(CardEditorEvent.KeepEditing) },
        )
    }
}

// Previews. The states are built by hand: the rules that produce them live in the ViewModel.

private fun previewCells(vararg rows: List<Any?>, focused: Int? = 0): List<CellUi> =
    rows.flatMap { it }.mapIndexed { index, token ->
        val column = Column.of(index)
        val flags = when (token) {
            is Pair<*, *> -> @Suppress("UNCHECKED_CAST") (token.second as Set<CellFlag>)
            else -> emptySet()
        }
        val value = if (token is Pair<*, *>) token.first else token
        CellUi(
            column = column,
            row = index / CardLayout.SIZE_PER_SIDE + 1,
            rangeStart = column.range.first,
            rangeEnd = column.range.last,
            text = (value as? Int)?.toString().orEmpty(),
            isFree = value == "F",
            isEmpty = value == null,
            flags = flags,
            isFocused = index == focused,
        )
    }

private val blankCells = previewCells(
    List(5) { null }, List(5) { null }, listOf(null, null, "F", null, null), List(5) { null }, List(5) { null },
)

private val flaggedCells = previewCells(
    listOf(14, 16, 31, 46, 61),
    listOf(22 to setOf(CellFlag.OUT_OF_RANGE), 17, 32, 47, 62),
    listOf(11 to setOf(CellFlag.DUPLICATE), 18, "F", 48, 63),
    listOf(1, 19, 33, 49, null),
    listOf(11 to setOf(CellFlag.DUPLICATE), null, 34, 50, null),
    focused = 21,
)

@Preview
@Composable
private fun CardEditorBlankPreview() = BingleTheme {
    CardEditorScreen(CardEditorUiState(isNew = true, cells = blankCells, focusedIndex = 0, keypad = KeypadMode.NUMBER), onEvent = {})
}

@Preview
@Composable
private fun CardEditorFlaggedPreview() = BingleTheme {
    CardEditorScreen(
        CardEditorUiState(
            isNew = false,
            cells = flaggedCells,
            focusedIndex = 21,
            keypad = KeypadMode.NUMBER,
            label = "Blue 0042",
            labelLength = 9,
            error = EditorError.FlaggedCells,
            emptyCount = 3,
        ),
        onEvent = {},
    )
}

@Preview
@Composable
private fun CardEditorLuckyPreview() = BingleTheme {
    CardEditorScreen(
        CardEditorUiState(
            isNew = true,
            // Spec 014 AC-6: a lucky Card starts with every Cell empty, and no Pattern chosen.
            cells = previewCells(*Array(5) { List(5) { null } }, focused = 0),
            focusedIndex = 0,
            keypad = KeypadMode.NUMBER,
            isLuckyNumbers = true,
            luckyPatterns = previewLuckyPatterns,
        ),
        onEvent = {},
    )
}

private val previewLuckyPatterns = listOf(
    LuckyPatternUi("lucky_plus", "+", setOf(2, 7, 10, 11, 13, 14, 17, 22), isBuiltIn = true),
    LuckyPatternUi("pair", "Diagonal ends", setOf(0, 24), isBuiltIn = false),
)

/** Spec 014 AC-7b: "+" chosen, its Cells marked, half typed, focus on its next Cell. */
@Preview
@Composable
private fun CardEditorLuckyChosenPreview() = BingleTheme {
    val route = setOf(2, 7, 10, 11, 13, 14, 17, 22)
    CardEditorScreen(
        CardEditorUiState(
            isNew = true,
            cells = previewCells(
                listOf(null, null, 31, null, null), listOf(null, null, 32, null, null), listOf(5, 20, null, null, null),
                List(5) { null }, List(5) { null },
                focused = 17,
            ).mapIndexed { i, cell -> cell.copy(isInRoute = i in route) },
            focusedIndex = 17,
            keypad = KeypadMode.NUMBER,
            isLuckyNumbers = true,
            luckyPatterns = previewLuckyPatterns,
            chosenPatternId = "lucky_plus",
            luckyShape = setOf(2, 7, 10, 11),
        ),
        onEvent = {},
    )
}

/** Spec 014 AC-12: a new shape asks for its Pattern's name before the Card is saved. */
@Preview
@Composable
private fun CardEditorNamePatternPreview() = BingleTheme {
    CardEditorScreen(
        CardEditorUiState(
            isNew = true,
            cells = previewCells(listOf(11, null, null, null, null), *Array(3) { List(5) { null } }, listOf(null, null, null, null, 75), focused = null),
            isLuckyNumbers = true,
            luckyPatterns = previewLuckyPatterns,
            luckyShape = setOf(0, 24),
            dialog = EditorDialog.NameLuckyPattern(name = "", problem = null),
        ),
        onEvent = {},
    )
}

@Preview
@Composable
private fun CardEditorLeavePromptPreview() = BingleTheme {
    CardEditorScreen(CardEditorUiState(isNew = true, cells = blankCells, dialog = EditorDialog.LeaveInvalid), onEvent = {})
}

@Preview
@Composable
private fun CardEditorLeaveValidPreview() = BingleTheme {
    CardEditorScreen(CardEditorUiState(isNew = true, cells = blankCells, dialog = EditorDialog.LeaveValid), onEvent = {})
}

@Preview
@Composable
private fun CardEditorSaveFailedPreview() = BingleTheme {
    CardEditorScreen(CardEditorUiState(isNew = false, cells = flaggedCells, error = EditorError.SaveFailed), onEvent = {})
}

@Preview
@Composable
private fun CardEditorDuplicatePreview() = BingleTheme {
    CardEditorScreen(CardEditorUiState(isNew = true, cells = flaggedCells, dialog = EditorDialog.DuplicateCard), onEvent = {})
}

@Preview
@Composable
private fun CardEditorDeletePreview() = BingleTheme {
    CardEditorScreen(CardEditorUiState(isNew = false, cells = flaggedCells, dialog = EditorDialog.ConfirmDelete), onEvent = {})
}

@Preview
@Composable
private fun CardEditorLoadingPreview() = BingleTheme {
    CardEditorScreen(CardEditorUiState(isNew = false, isLoading = true), onEvent = {})
}

@Preview
@Composable
private fun CardEditorLoadFailedPreview() = BingleTheme {
    CardEditorScreen(CardEditorUiState(isNew = false, error = EditorError.LoadFailed), onEvent = {})
}
