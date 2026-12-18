package com.beam.bingle.ui.play

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.VerticalDivider
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.saveable.rememberSaveableStateHolder
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.onClick
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.Preview
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import bingle.sharedui.generated.resources.Res
import bingle.sharedui.generated.resources.action_ok
import bingle.sharedui.generated.resources.card_tag_lucky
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
import bingle.sharedui.generated.resources.play_card_lucky_description
import bingle.sharedui.generated.resources.play_card_open
import bingle.sharedui.generated.resources.play_card_won
import bingle.sharedui.generated.resources.play_choose_patterns
import bingle.sharedui.generated.resources.play_error_load
import bingle.sharedui.generated.resources.play_error_save
import bingle.sharedui.generated.resources.play_incomplete_cards
import bingle.sharedui.generated.resources.play_latest_call_description
import bingle.sharedui.generated.resources.play_marked_cards
import bingle.sharedui.generated.resources.play_message_removed
import bingle.sharedui.generated.resources.play_more
import bingle.sharedui.generated.resources.play_no_calls
import bingle.sharedui.generated.resources.play_not_on_any_card
import bingle.sharedui.generated.resources.play_pattern_chip_description
import bingle.sharedui.generated.resources.play_pattern_chip_won
import bingle.sharedui.generated.resources.play_pattern_open
import bingle.sharedui.generated.resources.play_pattern_won
import bingle.sharedui.generated.resources.play_patterns
import bingle.sharedui.generated.resources.play_title
import com.beam.bingle.core.model.BuiltInPattern
import com.beam.bingle.core.model.GameId
import com.beam.bingle.core.model.PatternName
import com.beam.bingle.feature.games.presentation.GameDetailUiState
import com.beam.bingle.feature.games.presentation.GameDetailViewModel
import com.beam.bingle.feature.play.presentation.BingoUi
import com.beam.bingle.feature.play.presentation.BoardGroupUi
import com.beam.bingle.feature.play.presentation.BoardNumberUi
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
import com.beam.bingle.ui.designsystem.WinGlowProvider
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
    onEditCard: (cardId: String) -> Unit,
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
    PlayScreen(title = title, state = state, onEvent = viewModel::onEvent, onNewPattern = onNewPattern, onEditCard = onEditCard)
}

/**
 * Play, or Card detail over it while it is open (spec 013 AC-9). Won Cells glow on one shared clock, which runs only
 * while some Card has a win (AC-17, AC-22). The dialogs are drawn last, so Bingo! shows over Card detail (AC-13).
 */
@Composable
fun PlayScreen(
    title: String?,
    state: PlayUiState,
    onEvent: (PlayEvent) -> Unit,
    onNewPattern: () -> Unit,
    onEditCard: (cardId: String) -> Unit = {},
) {
    WinGlowProvider(active = state.bingo != null || state.cards.any { it.wonCells.isNotEmpty() }) {
        // Play's scroll positions (the Cards row, the board) are kept while Card detail is open.
        val saveable = rememberSaveableStateHolder()
        val detail = state.cardDetail
        if (detail != null) {
            CardDetailScreen(detail, onEvent, onEditCard)
        } else {
            saveable.SaveableStateProvider(PLAY_STATE_KEY) { PlayScaffold(title, state, onEvent) }
        }
        state.picker?.let { PatternPickerSheet(it, playPickerActions(onEvent, onNewPattern), onDismiss = { onEvent(PlayEvent.DismissPicker) }) }
        state.allCalls?.let { AllCallsSheet(it, onEvent) }
        state.bingo?.let { BingoDialog(it, onDismiss = { onEvent(PlayEvent.DismissBingo) }) }
        state.finishPrompt?.let { FinishDialog(it, isFinishing = state.isFinishing, onEvent = onEvent) }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun PlayScaffold(title: String?, state: PlayUiState, onEvent: (PlayEvent) -> Unit) {
    val ready = !state.isLoading && !state.loadFailed
    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text(title ?: stringResource(Res.string.play_title), maxLines = 1, overflow = TextOverflow.Ellipsis) },
                actions = {
                    if (ready) {
                        TextButton(onClick = { onEvent(PlayEvent.OpenPicker) }, enabled = state.bingo == null) {
                            Text(stringResource(Res.string.play_patterns))
                        }
                        // Away from the board, so it can't be hit between Calls (spec 004 AC-1, AC-2).
                        if (state.callCount > 0) FinishMenu(enabled = state.canFinish, onEvent = onEvent)
                    }
                },
            )
        },
    ) { padding ->
        val modifier = Modifier.fillMaxSize().padding(padding)
        when {
            state.loadFailed -> CenteredMessage(stringResource(Res.string.play_error_load), modifier)
            state.isLoading -> Box(modifier)
            else -> PlayContent(state, onEvent, modifier)
        }
    }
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
                Modifier.verticalScroll(rememberScrollState()), // never cut off at the largest font sizes (spec 011 AC-16a)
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

/**
 * Spec 010. Portrait: the Pattern chips, the board (which scrolls), the strip, and the Cards row, which stays
 * in place under it (AC-2, AC-12, AC-13). Wider than tall (AC-19): the board on the start side, and the
 * chips, the strip and the Cards row on the other. Everything lives in the ViewModel, so turning the device
 * loses nothing.
 */
@Composable
private fun PlayContent(state: PlayUiState, onEvent: (PlayEvent) -> Unit, modifier: Modifier) {
    BoxWithConstraints(modifier) {
        if (maxWidth > maxHeight) {
            Row(Modifier.fillMaxSize()) {
                CallBoard(state.board, enabled = state.isBoardEnabled, onEvent = onEvent, modifier = Modifier.weight(1f).fillMaxHeight())
                VerticalDivider()
                Column(Modifier.weight(1f).fillMaxHeight().verticalScroll(rememberScrollState())) {
                    PatternsLine(state, onEvent)
                    CallStrip(state, onEvent)
                    CardsRow(state, onEvent)
                }
            }
        } else {
            Column(Modifier.fillMaxSize()) {
                PatternsLine(state, onEvent)
                CallBoard(state.board, enabled = state.isBoardEnabled, onEvent = onEvent, modifier = Modifier.weight(1f).fillMaxWidth())
                HorizontalDivider()
                CallStrip(state, onEvent)
                CardsRow(state, onEvent)
            }
        }
    }
}

/** The active Patterns on one line, or the prompt to choose them (spec 003 AC-4 to AC-9; spec 010 AC-12). */
@Composable
private fun PatternsLine(state: PlayUiState, onEvent: (PlayEvent) -> Unit) {
    Column(
        Modifier.padding(horizontal = BingleSpacing.medium, vertical = BingleSpacing.small),
        verticalArrangement = Arrangement.spacedBy(BingleSpacing.small),
    ) {
        if (state.activePatterns.isNotEmpty()) {
            LazyRow(horizontalArrangement = Arrangement.spacedBy(BingleSpacing.small)) {
                items(state.activePatterns, key = { it.id }) { PatternChip(it) }
            }
        }
        if (state.needsPatterns) {
            Text(stringResource(Res.string.play_choose_patterns), style = MaterialTheme.typography.bodyLarge)
            OutlinedButton(onClick = { onEvent(PlayEvent.OpenPicker) }, modifier = Modifier.heightIn(min = BingleSizes.minTouchTarget)) {
                Text(stringResource(Res.string.play_patterns))
            }
        }
        if (state.allPatternsWon) Text(stringResource(Res.string.play_all_patterns_won), style = MaterialTheme.typography.bodyMedium)
        if (state.allNumbersCalled) Text(stringResource(Res.string.play_all_numbers_called), style = MaterialTheme.typography.bodyMedium)
    }
}

@Composable
private fun PatternChip(chip: PatternChipUi) {
    val name = patternName(chip.name, chip.isLucky)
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

/**
 * Between the board and the Cards: the latest Call with how many Cards it marked, the count and All calls
 * (spec 010 AC-12), then any message about the last tap. No Undo (Q9).
 */
@Composable
private fun CallStrip(state: PlayUiState, onEvent: (PlayEvent) -> Unit) {
    val latest = state.latestCall
    Column(Modifier.padding(horizontal = BingleSpacing.medium, vertical = BingleSpacing.small)) {
        // A flowing row: at large font sizes, when even one word of the counts can't fit beside All calls, All calls moves to
        // its own line instead of squeezing the counts to one letter per line (spec 011 AC-16a).
        FlowRow(
            itemVerticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(BingleSpacing.medium),
        ) {
            if (latest == null) {
                Text(stringResource(Res.string.play_no_calls), style = MaterialTheme.typography.titleMedium, modifier = Modifier.weight(1f))
            } else {
                val latestDescription = stringResource(Res.string.play_latest_call_description, latest.call.letter, latest.call.number)
                Text(
                    callText(latest.call),
                    style = MaterialTheme.typography.headlineMedium,
                    fontWeight = FontWeight.Bold,
                    modifier = Modifier.semantics { contentDescription = latestDescription; liveRegion = LiveRegionMode.Polite },
                )
                Column(Modifier.weight(1f)) {
                    Text(
                        if (latest.markedCards == 0) {
                            stringResource(Res.string.play_not_on_any_card)
                        } else {
                            pluralStringResource(Res.plurals.play_marked_cards, latest.markedCards, latest.markedCards)
                        },
                        style = MaterialTheme.typography.bodyMedium,
                    )
                    Text(
                        pluralStringResource(Res.plurals.play_call_count, state.callCount, state.callCount),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
                TextButton(onClick = { onEvent(PlayEvent.ShowAllCalls) }, modifier = Modifier.heightIn(min = BingleSizes.minTouchTarget)) {
                    Text(stringResource(Res.string.play_all_calls))
                }
            }
        }
        StatusLine(state, onEvent)
    }
}

/** "B-7 removed", or a failed save with OK. Always composed, so TalkBack announces each change. */
@Composable
private fun StatusLine(state: PlayUiState, onEvent: (PlayEvent) -> Unit) {
    val status = when {
        state.saveFailed -> stringResource(Res.string.play_error_save)
        else -> when (val m = state.message) {
            null -> null
            is PlayMessage.Removed -> stringResource(Res.string.play_message_removed, m.call.letter, m.call.number)
        }
    }
    Row(verticalAlignment = Alignment.CenterVertically) {
        Text(
            status.orEmpty(),
            style = MaterialTheme.typography.bodyMedium,
            color = if (state.saveFailed) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.onSurface,
            modifier = Modifier.weight(1f).semantics { liveRegion = LiveRegionMode.Polite },
        )
        if (state.saveFailed) {
            TextButton(onClick = { onEvent(PlayEvent.DismissMessage) }) { Text(stringResource(Res.string.action_ok)) }
        }
    }
}

/**
 * The valid Cards in one row, in Game detail's order, each at [BingleSizes.playCardWidth] on every device
 * (spec 010 AC-13 to AC-15). The row keeps its height while the board scrolls; a part of the next Card shows
 * when there are more. A tap opens Card detail (spec 013 AC-9); TalkBack reads one button per Card.
 */
@Composable
private fun CardsRow(state: PlayUiState, onEvent: (PlayEvent) -> Unit) {
    Column(Modifier.padding(bottom = BingleSpacing.small), verticalArrangement = Arrangement.spacedBy(BingleSpacing.small)) {
        if (state.incompleteCards > 0) {
            Text(
                pluralStringResource(Res.plurals.play_incomplete_cards, state.incompleteCards, state.incompleteCards),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.padding(horizontal = BingleSpacing.medium),
            )
        }
        LazyRow(
            contentPadding = PaddingValues(horizontal = BingleSpacing.small),
            horizontalArrangement = Arrangement.spacedBy(BingleSpacing.small),
        ) {
            items(state.cards, key = { it.id }) { card ->
                val name = cardTitle(card)
                // "Gold 7, Lucky numbers, won": the kind is said even when a label replaces "Lucky card N".
                val named = if (card.isLuckyNumbers) stringResource(Res.string.play_card_lucky_description, name) else name
                val description = if (card.wonCells.isEmpty()) named else stringResource(Res.string.play_card_won, named)
                val openLabel = stringResource(Res.string.play_card_open)
                Column(
                    Modifier
                        .width(BingleSizes.playCardWidth)
                        .clickable(role = Role.Button, onClickLabel = openLabel) { onEvent(PlayEvent.OpenCard(card.id)) }
                        // One button per Card for TalkBack: "Card 3, won", double tap to open. Clearing the children
                        // drops the click's own semantics too, so the role and action are set again here.
                        .clearAndSetSemantics {
                            contentDescription = description
                            role = Role.Button
                            onClick(label = openLabel) {
                                onEvent(PlayEvent.OpenCard(card.id))
                                true
                            }
                        },
                    verticalArrangement = Arrangement.spacedBy(BingleSizes.compactCellGap),
                ) {
                    Text(
                        name,
                        style = MaterialTheme.typography.labelSmall,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.clearAndSetSemantics {},
                    )
                    PlayCardGrid(card, Modifier.fillMaxWidth(), compact = true)
                    // Spec 014 AC-27: lucky Cards come after the regular ones, tagged. Below the grid, so every grid
                    // in the row starts at the same height.
                    if (card.isLuckyNumbers) BingleTag(stringResource(Res.string.card_tag_lucky))
                }
            }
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

private fun previewBoard(called: Set<Int>): List<BoardGroupUi> =
    "BINGO".mapIndexed { i, letter ->
        BoardGroupUi(letter.toString(), (i * 15 + 1..i * 15 + 15).map { BoardNumberUi(it, it in called) })
    }

private val previewPlaying = PlayUiState(
    isLoading = false,
    activePatterns = listOf(
        PatternChipUi("single_line", PatternName.BuiltIn(BuiltInPattern.SINGLE_LINE), isWon = false),
        PatternChipUi("blackout", PatternName.BuiltIn(BuiltInPattern.BLACKOUT), isWon = false),
    ),
    board = previewBoard(setOf(14, 16, 17, 18, 61)),
    isBoardEnabled = true,
    latestCall = LatestCallUi(CallUi(61, "O"), markedCards = 2),
    callCount = 5,
    cards = listOf(previewCard("a", 1), previewCard("b", 2, label = "Blue 0042"), previewCard("c", 3), previewCard("d", 4), previewCard("e", 5)),
    incompleteCards = 1,
)

@Preview
@Composable
private fun PlayScreenPlayingPreview() = BingleTheme { PlayScreen("Friday at St. Mary's", previewPlaying, onEvent = {}, onNewPattern = {}) }

@Preview(widthDp = 891, heightDp = 411)
@Composable
private fun PlayScreenLandscapePreview() = BingleTheme { PlayScreen("Friday at St. Mary's", previewPlaying, onEvent = {}, onNewPattern = {}) }

@Preview
@Composable
private fun PlayScreenRemovedPreview() = BingleTheme {
    PlayScreen("Friday at St. Mary's", previewPlaying.copy(message = PlayMessage.Removed(CallUi(17, "I"))), onEvent = {}, onNewPattern = {})
}

@Preview
@Composable
private fun PlayScreenAllCalledPreview() = BingleTheme {
    PlayScreen(
        "Friday at St. Mary's",
        previewPlaying.copy(board = previewBoard((1..75).toSet()), allNumbersCalled = true, callCount = 75),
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
    PlayScreen("Friday at St. Mary's", previewPlaying.copy(saveFailed = true), onEvent = {}, onNewPattern = {})
}

@Preview
@Composable
private fun PlayScreenFirstOpenPreview() = BingleTheme {
    PlayScreen(
        "Friday at St. Mary's",
        PlayUiState(isLoading = false, needsPatterns = true, board = previewBoard(emptySet()), cards = listOf(previewCard("a", 1, marked = emptySet()))),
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
            savesOnTap = true,
            needsOneHint = true,
        ),
        PatternPickerActions(onToggle = {}, onNewPattern = {}),
        onClose = {},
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
        onDismiss = {},
    )
}

/** Spec 014 AC-24: a lucky win names its Pattern with "(Lucky numbers)". */
@Preview
@Composable
private fun BingoLuckyPreview() = BingleTheme {
    val card = previewCard("l", 1, marked = setOf(14, 65)).copy(isLuckyNumbers = true)
    BingoContent(
        BingoUi(listOf(WinUi(card, PatternName.Custom("Diagonal ends"), listOf(0, 24), isLuckyPattern = true))),
        onDismiss = {},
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

private const val PLAY_STATE_KEY = "play"
