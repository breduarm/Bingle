package com.beam.bingle.ui.play

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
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
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.Preview
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import bingle.sharedui.generated.resources.Res
import bingle.sharedui.generated.resources.action_ok
import bingle.sharedui.generated.resources.finish_action
import bingle.sharedui.generated.resources.finish_body
import bingle.sharedui.generated.resources.finish_cancel
import bingle.sharedui.generated.resources.finish_confirm
import bingle.sharedui.generated.resources.finish_title
import bingle.sharedui.generated.resources.finish_win_count
import bingle.sharedui.generated.resources.play_all_calls
import bingle.sharedui.generated.resources.play_all_numbers_called
import bingle.sharedui.generated.resources.play_all_patterns_won
import bingle.sharedui.generated.resources.play_call_count
import bingle.sharedui.generated.resources.play_choose_patterns
import bingle.sharedui.generated.resources.play_entry_description
import bingle.sharedui.generated.resources.play_entry_placeholder
import bingle.sharedui.generated.resources.play_error_load
import bingle.sharedui.generated.resources.play_error_save
import bingle.sharedui.generated.resources.play_incomplete_cards
import bingle.sharedui.generated.resources.play_latest_call_description
import bingle.sharedui.generated.resources.play_marked_cards
import bingle.sharedui.generated.resources.play_message_already_called
import bingle.sharedui.generated.resources.play_message_out_of_range
import bingle.sharedui.generated.resources.play_message_removed
import bingle.sharedui.generated.resources.play_message_undid
import bingle.sharedui.generated.resources.play_more
import bingle.sharedui.generated.resources.play_no_calls
import bingle.sharedui.generated.resources.play_not_on_any_card
import bingle.sharedui.generated.resources.play_pattern_chip_description
import bingle.sharedui.generated.resources.play_pattern_chip_won
import bingle.sharedui.generated.resources.play_pattern_open
import bingle.sharedui.generated.resources.play_pattern_won
import bingle.sharedui.generated.resources.play_patterns
import bingle.sharedui.generated.resources.play_recent_calls_description
import bingle.sharedui.generated.resources.play_title
import com.beam.bingle.core.model.BuiltInPattern
import com.beam.bingle.core.model.GameId
import com.beam.bingle.core.model.PatternName
import com.beam.bingle.feature.games.presentation.GameDetailUiState
import com.beam.bingle.feature.games.presentation.GameDetailViewModel
import com.beam.bingle.feature.play.presentation.BingoUi
import com.beam.bingle.feature.play.presentation.CallUi
import com.beam.bingle.feature.play.presentation.FinishPromptUi
import com.beam.bingle.feature.play.presentation.LatestCallUi
import com.beam.bingle.feature.play.presentation.PatternChipUi
import com.beam.bingle.feature.play.presentation.PatternOptionUi
import com.beam.bingle.feature.play.presentation.PatternPickerUi
import com.beam.bingle.feature.play.presentation.PlayCardUi
import com.beam.bingle.feature.play.presentation.PlayCellUi
import com.beam.bingle.feature.play.presentation.PlayEffect
import com.beam.bingle.feature.play.presentation.PlayEvent
import com.beam.bingle.feature.play.presentation.PlayMessage
import com.beam.bingle.feature.play.presentation.PlayUiState
import com.beam.bingle.feature.play.presentation.PlayViewModel
import com.beam.bingle.feature.play.presentation.WinUi
import com.beam.bingle.ui.designsystem.BingleSizes
import com.beam.bingle.ui.designsystem.BingleSpacing
import com.beam.bingle.ui.designsystem.BingleTag
import com.beam.bingle.ui.designsystem.BingleTheme
import com.beam.bingle.ui.designsystem.CenteredMessage
import com.beam.bingle.ui.designsystem.patternName
import org.jetbrains.compose.resources.pluralStringResource
import org.jetbrains.compose.resources.stringResource
import org.koin.compose.viewmodel.koinViewModel
import org.koin.core.parameter.parametersOf

/**
 * Play for one Game (spec 003). The title is the Game's nickname, from `feature/games`, composed here in
 * the app layer so the features never depend on each other. Leaving needs no prompt (AC-33).
 */
@Composable
fun PlayRoute(
    gameId: String,
    onFinished: () -> Unit,
    onNewPattern: () -> Unit,
    createdPatternId: String?,
    onCreatedPatternHandled: () -> Unit,
    viewModel: PlayViewModel = koinViewModel(key = "play:$gameId") { parametersOf(GameId(gameId)) },
    gameViewModel: GameDetailViewModel = koinViewModel(key = gameId) { parametersOf(GameId(gameId)) },
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val game by gameViewModel.uiState.collectAsStateWithLifecycle()
    // Keep the nickname once the Game is finished, while Play leaves (spec 004 AC-4).
    var title by remember { mutableStateOf<String?>(null) }
    LaunchedEffect(game) {
        (game as? GameDetailUiState.Content)?.let { title = it.nickname }
    }
    val currentOnFinished by rememberUpdatedState(onFinished)
    LaunchedEffect(viewModel) {
        viewModel.effects.collect { effect ->
            when (effect) {
                PlayEffect.Finished -> currentOnFinished()
            }
        }
    }
    // A Pattern drawn from the picker comes back selected (spec 005 AC-28).
    val currentOnCreatedPatternHandled by rememberUpdatedState(onCreatedPatternHandled)
    LaunchedEffect(createdPatternId) {
        if (createdPatternId != null) {
            viewModel.onEvent(PlayEvent.PatternCreated(createdPatternId))
            currentOnCreatedPatternHandled()
        }
    }
    PlayScreen(title = title, state = state, onEvent = viewModel::onEvent, onNewPattern = onNewPattern)
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun PlayScreen(title: String?, state: PlayUiState, onEvent: (PlayEvent) -> Unit, onNewPattern: () -> Unit) {
    val ready = !state.isLoading && !state.loadFailed
    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text(title ?: stringResource(Res.string.play_title), maxLines = 1, overflow = TextOverflow.Ellipsis) },
                actions = {
                    if (ready) {
                        TextButton(onClick = { onEvent(PlayEvent.ShowAllCalls) }) { Text(stringResource(Res.string.play_all_calls)) }
                        TextButton(onClick = { onEvent(PlayEvent.OpenPicker) }, enabled = state.bingo == null) {
                            Text(stringResource(Res.string.play_patterns))
                        }
                        // Away from the keypad, Call and Undo, so it can't be hit between Calls (spec 004 AC-1, AC-2).
                        if (state.callCount > 0) FinishMenu(enabled = state.canFinish, onEvent = onEvent)
                    }
                },
            )
        },
        // Pinned, so the user never scrolls to reach it while the Cards scroll (UX notes).
        bottomBar = {
            if (ready) {
                CallKeypad(
                    enabled = state.isEntryEnabled,
                    canCall = state.entry.isNotEmpty(),
                    canUndo = state.canUndo,
                    onEvent = onEvent,
                ) { EntryLine(state, onEvent) }
            }
        },
    ) { padding ->
        val modifier = Modifier.fillMaxSize().padding(padding)
        when {
            state.loadFailed -> CenteredMessage(stringResource(Res.string.play_error_load), modifier)
            state.isLoading -> Box(modifier)
            else -> PlayContent(state, onEvent, modifier)
        }
    }
    state.picker?.let { PatternPickerSheet(it, onEvent, onNewPattern) }
    state.allCalls?.let { AllCallsSheet(it, onEvent) }
    state.bingo?.let { BingoDialog(it, onEvent) }
    state.finishPrompt?.let { FinishDialog(it, isFinishing = state.isFinishing, onEvent = onEvent) }
}

/** No icon library yet: a "⋮" text glyph, read as "More options". */
@Composable
private fun FinishMenu(enabled: Boolean, onEvent: (PlayEvent) -> Unit) {
    var expanded by remember { mutableStateOf(false) }
    val more = stringResource(Res.string.play_more)
    Box {
        TextButton(onClick = { expanded = true }, modifier = Modifier.semantics { contentDescription = more }) {
            Text("⋮", style = MaterialTheme.typography.titleLarge, modifier = Modifier.clearAndSetSemantics {})
        }
        DropdownMenu(expanded = expanded, onDismissRequest = { expanded = false }) {
            DropdownMenuItem(
                text = { Text(stringResource(Res.string.finish_action)) },
                enabled = enabled,
                onClick = {
                    expanded = false
                    onEvent(PlayEvent.OpenFinish)
                },
            )
        }
    }
}

/** "Finish this game? 20 calls, 2 bingos. …" (spec 004 AC-3). Confirm is disabled while it saves (AC-5). */
@Composable
internal fun FinishDialog(prompt: FinishPromptUi, isFinishing: Boolean, onEvent: (PlayEvent) -> Unit) {
    AlertDialog(
        onDismissRequest = { if (!isFinishing) onEvent(PlayEvent.CancelFinish) },
        title = { Text(stringResource(Res.string.finish_title)) },
        text = {
            Text(
                stringResource(
                    Res.string.finish_body,
                    pluralStringResource(Res.plurals.play_call_count, prompt.callCount, prompt.callCount),
                    pluralStringResource(Res.plurals.finish_win_count, prompt.winCount, prompt.winCount),
                ),
            )
        },
        confirmButton = {
            TextButton(onClick = { onEvent(PlayEvent.ConfirmFinish) }, enabled = !isFinishing) {
                Text(stringResource(Res.string.finish_confirm))
            }
        },
        dismissButton = {
            TextButton(onClick = { onEvent(PlayEvent.CancelFinish) }, enabled = !isFinishing) {
                Text(stringResource(Res.string.finish_cancel))
            }
        },
    )
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun PlayContent(state: PlayUiState, onEvent: (PlayEvent) -> Unit, modifier: Modifier) {
    LazyColumn(
        modifier,
        contentPadding = PaddingValues(BingleSpacing.medium),
        verticalArrangement = Arrangement.spacedBy(BingleSpacing.medium),
    ) {
        item(key = "patterns") {
            Column(verticalArrangement = Arrangement.spacedBy(BingleSpacing.small)) {
                FlowRow(horizontalArrangement = Arrangement.spacedBy(BingleSpacing.small)) {
                    state.activePatterns.forEach { PatternChip(it) }
                }
                if (state.needsPatterns) {
                    Text(stringResource(Res.string.play_choose_patterns), style = MaterialTheme.typography.bodyLarge)
                    OutlinedButton(onClick = { onEvent(PlayEvent.OpenPicker) }, modifier = Modifier.heightIn(min = BingleSizes.minTouchTarget)) {
                        Text(stringResource(Res.string.play_patterns))
                    }
                }
                if (state.allPatternsWon) Text(stringResource(Res.string.play_all_patterns_won), style = MaterialTheme.typography.bodyLarge)
                if (state.allNumbersCalled) Text(stringResource(Res.string.play_all_numbers_called), style = MaterialTheme.typography.bodyLarge)
            }
        }
        item(key = "calls") { CallsHeader(state) }
        if (state.incompleteCards > 0) {
            item(key = "incomplete") {
                Text(
                    pluralStringResource(Res.plurals.play_incomplete_cards, state.incompleteCards, state.incompleteCards),
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }
        items(state.cards, key = { it.id }) { card ->
            Column(verticalArrangement = Arrangement.spacedBy(BingleSpacing.small)) {
                Text(cardTitle(card), style = MaterialTheme.typography.titleMedium, maxLines = 1, overflow = TextOverflow.Ellipsis)
                PlayCardGrid(card, Modifier.fillMaxWidth())
            }
        }
    }
}

@Composable
private fun PatternChip(chip: PatternChipUi) {
    val name = patternName(chip.name)
    val status = stringResource(if (chip.isWon) Res.string.play_pattern_won else Res.string.play_pattern_open)
    val description = stringResource(Res.string.play_pattern_chip_description, name, status)
    // Won is said in words, never by color alone; the primary tone marks it as good news, not an error.
    Surface(
        shape = MaterialTheme.shapes.small,
        color = if (chip.isWon) MaterialTheme.colorScheme.primaryContainer else MaterialTheme.colorScheme.secondaryContainer,
        contentColor = if (chip.isWon) MaterialTheme.colorScheme.onPrimaryContainer else MaterialTheme.colorScheme.onSecondaryContainer,
        modifier = Modifier.clearAndSetSemantics { contentDescription = description },
    ) {
        Text(
            if (chip.isWon) stringResource(Res.string.play_pattern_chip_won, name, status) else name,
            style = MaterialTheme.typography.labelMedium,
            fontWeight = if (chip.isWon) FontWeight.Bold else null,
            modifier = Modifier.padding(horizontal = BingleSpacing.small, vertical = BingleSizes.tagVerticalPadding),
        )
    }
}

/** The latest Call large, with how many Cards it marked, then the few before it and the count (AC-17, AC-21). */
@Composable
private fun CallsHeader(state: PlayUiState) {
    val latest = state.latestCall
    Column(verticalArrangement = Arrangement.spacedBy(BingleSpacing.small)) {
        if (latest == null) {
            Text(stringResource(Res.string.play_no_calls), style = MaterialTheme.typography.titleMedium)
            return@Column
        }
        val latestDescription = stringResource(Res.string.play_latest_call_description, latest.call.letter, latest.call.number)
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(BingleSpacing.medium)) {
            Text(
                callText(latest.call),
                style = MaterialTheme.typography.displayMedium,
                fontWeight = FontWeight.Bold,
                modifier = Modifier.heightIn(min = BingleSizes.latestCallMinHeight)
                    .semantics { contentDescription = latestDescription; liveRegion = LiveRegionMode.Polite },
            )
            Column {
                Text(
                    if (latest.markedCards == 0) {
                        stringResource(Res.string.play_not_on_any_card)
                    } else {
                        pluralStringResource(Res.plurals.play_marked_cards, latest.markedCards, latest.markedCards)
                    },
                    style = MaterialTheme.typography.bodyLarge,
                )
                Text(
                    pluralStringResource(Res.plurals.play_call_count, state.callCount, state.callCount),
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }
        if (state.recentCalls.isNotEmpty()) {
            val recent = state.recentCalls.map { callText(it) }
            val recentDescription = stringResource(Res.string.play_recent_calls_description, recent.joinToString(", "))
            Row(
                horizontalArrangement = Arrangement.spacedBy(BingleSpacing.small),
                modifier = Modifier.clearAndSetSemantics { contentDescription = recentDescription },
            ) { recent.forEach { BingleTag(it) } }
        }
    }
}

/** The number being typed, and any message about the last action. */
@Composable
private fun EntryLine(state: PlayUiState, onEvent: (PlayEvent) -> Unit) {
    val message = when (val m = state.message) {
        null -> null
        PlayMessage.OutOfRange -> stringResource(Res.string.play_message_out_of_range)
        is PlayMessage.AlreadyCalled -> stringResource(Res.string.play_message_already_called, m.call.letter, m.call.number)
        is PlayMessage.Undid -> stringResource(Res.string.play_message_undid, m.call.letter, m.call.number)
        is PlayMessage.Removed -> stringResource(Res.string.play_message_removed, m.call.letter, m.call.number)
    }
    val entryDescription = if (state.entry.isEmpty()) {
        stringResource(Res.string.play_entry_placeholder)
    } else {
        stringResource(Res.string.play_entry_description, state.entry)
    }
    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(BingleSpacing.medium)) {
        Text(
            state.entry.ifEmpty { stringResource(Res.string.play_entry_placeholder) },
            style = if (state.entry.isEmpty()) MaterialTheme.typography.titleMedium else MaterialTheme.typography.headlineMedium,
            color = if (state.entry.isEmpty()) MaterialTheme.colorScheme.onSurfaceVariant else MaterialTheme.colorScheme.onSurface,
            textAlign = TextAlign.Center,
            modifier = Modifier.weight(1f).semantics { contentDescription = entryDescription },
        )
        val status = if (state.saveFailed) stringResource(Res.string.play_error_save) else message
        // Always composed, so TalkBack announces each new message as a change of this live region.
        Text(
            status.orEmpty(),
            style = MaterialTheme.typography.bodyMedium,
            color = if (state.saveFailed || (state.message !is PlayMessage.Undid && state.message !is PlayMessage.Removed)) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.onSurface,
            modifier = Modifier.weight(2f).semantics { liveRegion = LiveRegionMode.Polite },
        )
        if (state.saveFailed) {
            TextButton(onClick = { onEvent(PlayEvent.DismissMessage) }) { Text(stringResource(Res.string.action_ok)) }
        }
    }
}

// Previews

private fun previewCard(id: String, number: Int, label: String? = null, marked: Set<Int> = setOf(14, 16, 17, 18, 61)): PlayCardUi {
    val numbers = listOf(14, 16, 31, 46, 61, 3, 17, 32, 47, 62, 11, 18, null, 48, 63, 1, 19, 33, 49, 64, 7, 20, 34, 50, 65)
    return PlayCardUi(
        id, label, number,
        numbers.mapIndexed { i, n ->
            PlayCellUi(n, isFree = n == null, isMarked = n == null || n in marked, column = "BINGO"[i % 5].toString(), row = i / 5 + 1)
        },
    )
}

private val previewPlaying = PlayUiState(
    isLoading = false,
    activePatterns = listOf(
        PatternChipUi("single_line", PatternName.BuiltIn(BuiltInPattern.SINGLE_LINE), isWon = false),
        PatternChipUi("blackout", PatternName.BuiltIn(BuiltInPattern.BLACKOUT), isWon = false),
    ),
    entry = "5",
    isEntryEnabled = true,
    canUndo = true,
    latestCall = LatestCallUi(CallUi(61, "O"), markedCards = 2),
    recentCalls = listOf(CallUi(18, "I"), CallUi(17, "I"), CallUi(16, "I"), CallUi(14, "B")),
    callCount = 5,
    cards = listOf(previewCard("a", 1), previewCard("b", 2, label = "Blue 0042")),
    incompleteCards = 1,
)

@Preview
@Composable
private fun PlayScreenPlayingPreview() = BingleTheme { PlayScreen("Friday at St. Mary's", previewPlaying, onEvent = {}, onNewPattern = {}) }

@Preview
@Composable
private fun PlayScreenMessagePreview() = BingleTheme {
    PlayScreen("Friday at St. Mary's", previewPlaying.copy(entry = "", message = PlayMessage.AlreadyCalled(CallUi(7, "B"))), onEvent = {}, onNewPattern = {})
}

@Preview
@Composable
private fun PlayScreenOutOfRangePreview() = BingleTheme {
    PlayScreen("Friday at St. Mary's", previewPlaying.copy(entry = "", message = PlayMessage.OutOfRange), onEvent = {}, onNewPattern = {})
}

@Preview
@Composable
private fun PlayScreenUndidPreview() = BingleTheme {
    PlayScreen("Friday at St. Mary's", previewPlaying.copy(entry = "", message = PlayMessage.Undid(CallUi(61, "O"))), onEvent = {}, onNewPattern = {})
}

@Preview
@Composable
private fun PlayScreenAllCalledPreview() = BingleTheme {
    PlayScreen(
        "Friday at St. Mary's",
        previewPlaying.copy(entry = "", isEntryEnabled = false, allNumbersCalled = true, callCount = 75),
        onEvent = {},
        onNewPattern = {},
    )
}

@Preview
@Composable
private fun PlayScreenWonPreview() = BingleTheme {
    PlayScreen(
        "Friday at St. Mary's",
        previewPlaying.copy(
            activePatterns = listOf(PatternChipUi("x", PatternName.BuiltIn(BuiltInPattern.X), isWon = true)),
            allPatternsWon = true,
            latestCall = LatestCallUi(CallUi(75, "O"), markedCards = 0),
        ),
        onEvent = {},
        onNewPattern = {},
    )
}

@Preview
@Composable
private fun PlayScreenSaveFailedPreview() = BingleTheme {
    PlayScreen("Friday at St. Mary's", previewPlaying.copy(saveFailed = true, entry = "52"), onEvent = {}, onNewPattern = {})
}

@Preview
@Composable
private fun PlayScreenFirstOpenPreview() = BingleTheme {
    PlayScreen(
        "Friday at St. Mary's",
        PlayUiState(isLoading = false, needsPatterns = true, cards = listOf(previewCard("a", 1, marked = emptySet()))),
        onEvent = {},
        onNewPattern = {},
    )
}

@Preview
@Composable
private fun PatternPickerPreview() = BingleTheme {
    PatternPickerContent(
        PatternPickerUi(
            listOf(
                PatternOptionUi("single_line", PatternName.BuiltIn(BuiltInPattern.SINGLE_LINE), listOf(0, 1, 2, 3, 4), isSelected = true, isWon = false),
                PatternOptionUi("four_corners", PatternName.BuiltIn(BuiltInPattern.FOUR_CORNERS), listOf(0, 4, 20, 24), isSelected = false, isWon = true),
                PatternOptionUi("x", PatternName.BuiltIn(BuiltInPattern.X), listOf(0, 4, 6, 8, 12, 16, 18, 20, 24), isSelected = false, isWon = false),
                PatternOptionUi("blackout", PatternName.BuiltIn(BuiltInPattern.BLACKOUT), (0 until 25).toList(), isSelected = false, isWon = false),
                PatternOptionUi("t", PatternName.Custom("Letter T"), listOf(0, 1, 2, 3, 4, 7, 12, 17, 22), isSelected = true, isWon = false),
            ),
            canConfirm = true,
        ),
        onEvent = {},
        onNewPattern = {},
    )
}

@Preview
@Composable
private fun BingoPreview() = BingleTheme {
    BingoContent(
        BingoUi(
            listOf(
                WinUi(previewCard("a", 1, marked = setOf(16, 17, 18, 19, 20)), PatternName.BuiltIn(BuiltInPattern.SINGLE_LINE), listOf(1, 6, 11, 16, 21)),
            ),
        ),
        onEvent = {},
    )
}

@Preview
@Composable
private fun FinishDialogPreview() = BingleTheme {
    FinishDialog(FinishPromptUi(callCount = 20, winCount = 2), isFinishing = false, onEvent = {})
}

@Preview
@Composable
private fun PlayScreenLoadErrorPreview() = BingleTheme {
    PlayScreen("Friday at St. Mary's", PlayUiState(isLoading = false, loadFailed = true), onEvent = {}, onNewPattern = {})
}
