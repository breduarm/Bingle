package com.beam.bingle.ui.games

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.tooling.preview.Preview
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import bingle.sharedui.generated.resources.Res
import bingle.sharedui.generated.resources.action_add_card
import bingle.sharedui.generated.resources.action_add_lucky_card
import bingle.sharedui.generated.resources.action_change
import bingle.sharedui.generated.resources.action_edit_game
import bingle.sharedui.generated.resources.action_resume
import bingle.sharedui.generated.resources.action_start_playing
import bingle.sharedui.generated.resources.card_tag_lucky
import bingle.sharedui.generated.resources.detail_cards_title
import bingle.sharedui.generated.resources.detail_error
import bingle.sharedui.generated.resources.detail_not_found
import bingle.sharedui.generated.resources.detail_patterns_error
import bingle.sharedui.generated.resources.detail_patterns_title
import bingle.sharedui.generated.resources.detail_play_calls
import bingle.sharedui.generated.resources.detail_play_disabled
import bingle.sharedui.generated.resources.picker_preview_description
import bingle.sharedui.generated.resources.play_error_save
import bingle.sharedui.generated.resources.play_pattern_won
import com.beam.bingle.core.model.BuiltInPattern
import com.beam.bingle.core.model.CardKind
import com.beam.bingle.core.model.GameId
import com.beam.bingle.core.model.PatternName
import com.beam.bingle.feature.cards.presentation.CardListUiState
import com.beam.bingle.feature.cards.presentation.CardListViewModel
import com.beam.bingle.feature.cards.presentation.CardRow
import com.beam.bingle.feature.games.presentation.GameDetailEffect
import com.beam.bingle.feature.games.presentation.GameDetailEvent
import com.beam.bingle.feature.games.presentation.GameDetailUiState
import com.beam.bingle.feature.games.presentation.GameDetailViewModel
import com.beam.bingle.feature.play.presentation.ActivePatternUi
import com.beam.bingle.feature.play.presentation.GamePatternsEvent
import com.beam.bingle.feature.play.presentation.GamePatternsUiState
import com.beam.bingle.feature.play.presentation.GamePatternsViewModel
import com.beam.bingle.feature.play.presentation.PlayEntryUiState
import com.beam.bingle.feature.play.presentation.PlayEntryViewModel
import com.beam.bingle.ui.cards.cardListSection
import com.beam.bingle.ui.cards.importing.AddCardMenu
import com.beam.bingle.ui.cards.importing.ImportResult
import com.beam.bingle.ui.cards.importing.ImportResultEffect
import com.beam.bingle.ui.cards.importing.ImportSourceKind
import com.beam.bingle.ui.designsystem.BingleSizes
import com.beam.bingle.ui.designsystem.BingleSpacing
import com.beam.bingle.ui.designsystem.BingleTag
import com.beam.bingle.ui.designsystem.BingleTheme
import com.beam.bingle.ui.designsystem.CenteredMessage
import com.beam.bingle.ui.designsystem.DeleteGameDialog
import com.beam.bingle.ui.designsystem.DeleteGameErrorAlert
import com.beam.bingle.ui.designsystem.GameOverflowMenu
import com.beam.bingle.ui.designsystem.PatternPreview
import com.beam.bingle.ui.designsystem.formatMedium
import com.beam.bingle.ui.designsystem.patternName
import com.beam.bingle.ui.play.BingoDialog
import com.beam.bingle.ui.play.PatternPickerActions
import com.beam.bingle.ui.play.PatternPickerSheet
import kotlinx.datetime.LocalDate
import org.jetbrains.compose.resources.pluralStringResource
import org.jetbrains.compose.resources.stringResource
import org.koin.compose.viewmodel.koinViewModel
import org.koin.core.parameter.parametersOf

@Composable
internal fun GameDetailRoute(
    gameId: String,
    onAddCard: () -> Unit,
    onImport: (ImportSourceKind) -> Unit,
    importResult: ImportResult?,
    onImportResultShown: () -> Unit,
    onOpenCard: (cardId: String) -> Unit,
    onPlay: () -> Unit,
    onEditGame: () -> Unit,
    onNewPattern: () -> Unit,
    onAddLuckyCard: () -> Unit,
    createdPatternId: String?,
    onCreatedPatternHandled: () -> Unit,
    onFinished: () -> Unit,
    onDeleted: () -> Unit,
    viewModel: GameDetailViewModel = koinViewModel(key = gameId) { parametersOf(GameId(gameId)) },
    cardsViewModel: CardListViewModel = koinViewModel(key = "cards:$gameId") { parametersOf(GameId(gameId)) },
    luckyCardsViewModel: CardListViewModel = koinViewModel(key = "luckyCards:$gameId") {
        parametersOf(GameId(gameId), CardKind.LUCKY_NUMBERS)
    },
    playEntryViewModel: PlayEntryViewModel = koinViewModel(key = "playEntry:$gameId") { parametersOf(GameId(gameId)) },
    patternsViewModel: GamePatternsViewModel = koinViewModel(key = "gamePatterns:detail:$gameId") { parametersOf(GameId(gameId), false) },
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val cards by cardsViewModel.uiState.collectAsStateWithLifecycle()
    val luckyCards by luckyCardsViewModel.uiState.collectAsStateWithLifecycle()
    val playEntry by playEntryViewModel.uiState.collectAsStateWithLifecycle()
    val patterns by patternsViewModel.uiState.collectAsStateWithLifecycle()
    // A Pattern drawn with the sheet's "New pattern" comes back selected (spec 005 AC-28).
    val currentOnCreatedPatternHandled by rememberUpdatedState(onCreatedPatternHandled)
    LaunchedEffect(createdPatternId) {
        if (createdPatternId != null) {
            patternsViewModel.onEvent(GamePatternsEvent.PatternCreated(createdPatternId))
            currentOnCreatedPatternHandled()
        }
    }
    // A finished Game never opens here (spec 004 AC-7): leave as soon as it is seen.
    val currentOnFinished by rememberUpdatedState(onFinished)
    LaunchedEffect(state) {
        if (state == GameDetailUiState.Finished) currentOnFinished()
    }
    // Spec 009 AC-7: deleted, so back to Home.
    val currentOnDeleted by rememberUpdatedState(onDeleted)
    LaunchedEffect(viewModel) {
        viewModel.effects.collect { effect ->
            when (effect) {
                GameDetailEffect.Deleted -> currentOnDeleted()
            }
        }
    }
    // Nothing else opens while the Game is being deleted (spec 009): it would open a Game that's about to be gone.
    val deleting = (state as? GameDetailUiState.Content)?.isDeleting == true
    GameDetailScreen(
        state,
        cards,
        playEntry,
        patterns,
        onAddCard = { if (!deleting) onAddCard() },
        onOpenCard = { cardId -> if (!deleting) onOpenCard(cardId) },
        onPlay = { if (!deleting) onPlay() },
        onEditGame = onEditGame,
        onEvent = viewModel::onEvent,
        onPatternsEvent = { event -> if (!deleting) patternsViewModel.onEvent(event) },
        onNewPattern = { if (!deleting) onNewPattern() },
        luckyCards = luckyCards,
        onAddLuckyCard = { if (!deleting) onAddLuckyCard() },
        onImport = { kind -> if (!deleting) onImport(kind) },
        importResult = importResult,
        onImportResultShown = onImportResultShown,
    )
}

/**
 * The Game header from `feature/games`, the Patterns section and Play entry point from `feature/play` and the cards
 * section from `feature/cards`, composed here in the app layer, so the features never depend on each other. In the
 * order of spec 014 AC-25: header, Patterns, Cards, Lucky numbers, and the play action as the screen's main button.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun GameDetailScreen(
    state: GameDetailUiState,
    cards: CardListUiState,
    playEntry: PlayEntryUiState,
    patterns: GamePatternsUiState,
    onAddCard: () -> Unit,
    onOpenCard: (cardId: String) -> Unit,
    onPlay: () -> Unit,
    onEditGame: () -> Unit,
    onEvent: (GameDetailEvent) -> Unit,
    onPatternsEvent: (GamePatternsEvent) -> Unit,
    onNewPattern: () -> Unit,
    luckyCards: CardListUiState = CardListUiState.Empty,
    onAddLuckyCard: () -> Unit = {},
    onImport: (ImportSourceKind) -> Unit = {},
    importResult: ImportResult? = null,
    onImportResultShown: () -> Unit = {},
) {
    val snackbarHostState = remember { SnackbarHostState() }
    ImportResultEffect(importResult, snackbarHostState, onImportResultShown)
    if (state is GameDetailUiState.Content) DeleteDialogs(state, onEvent)
    // AC-20: "Change" opens the picker over Game detail; each tap is saved at once (spec 013 AC-1, AC-2).
    patterns.picker?.let { picker ->
        PatternPickerSheet(
            picker,
            PatternPickerActions(
                onToggle = { onPatternsEvent(GamePatternsEvent.TogglePattern(it)) },
                onNewPattern = onNewPattern,
            ),
            // A save error belongs to this opening of the sheet; the next "Change" starts clean.
            onDismiss = {
                onPatternsEvent(GamePatternsEvent.DismissPicker)
                onPatternsEvent(GamePatternsEvent.SaveErrorShown)
            },
            errorMessage = if (patterns.saveFailed) stringResource(Res.string.play_error_save) else null,
        )
    }
    // Plan R1: a change that completes a Pattern is announced here, at once, and only here.
    patterns.bingo?.let { BingoDialog(it, onDismiss = { onPatternsEvent(GamePatternsEvent.DismissBingo) }) }
    Scaffold(
        snackbarHost = { SnackbarHost(snackbarHostState) },
        // The nickname is the header in the body, where a long one can wrap; the bar stays empty.
        topBar = {
            TopAppBar(
                title = {},
                actions = {
                    // Spec 008 AC-1: the nickname and date can be fixed.
                    if (state is GameDetailUiState.Content) {
                        TextButton(onClick = onEditGame, enabled = !state.isDeleting) { Text(stringResource(Res.string.action_edit_game)) }
                        // Spec 009 AC-1.
                        GameOverflowMenu(onDeleteGame = { onEvent(GameDetailEvent.DeleteTapped) }, enabled = !state.isDeleting)
                    }
                },
            )
        },
        // The main action, always in reach (spec 012 AC-19).
        bottomBar = { if (state is GameDetailUiState.Content) PlayEntry(playEntry, onPlay) },
        floatingActionButton = {
            // Offered for every Game, with or without Cards (spec 002 AC-1, AC-2): by hand or imported (spec 006 AC-1).
            if (state is GameDetailUiState.Content) {
                AddCardMenu(stringResource(Res.string.action_add_card), onManual = onAddCard, onImport = onImport, fab = true, enabled = !state.isDeleting)
            }
        },
    ) { padding ->
        val modifier = Modifier.fillMaxSize().padding(padding)
        when (state) {
            // A finished Game never shows here (spec 004 AC-7); the route leaves at once.
            GameDetailUiState.Loading, GameDetailUiState.Finished -> Box(modifier)
            GameDetailUiState.NotFound -> CenteredMessage(stringResource(Res.string.detail_not_found), modifier)
            GameDetailUiState.Error -> CenteredMessage(stringResource(Res.string.detail_error), modifier)
            is GameDetailUiState.Content -> LazyColumn(
                modifier,
                contentPadding = PaddingValues(top = BingleSpacing.medium, bottom = BingleSpacing.fabClearance),
            ) {
                item(key = "header") {
                    Column(
                        Modifier.padding(horizontal = BingleSpacing.medium),
                        verticalArrangement = Arrangement.spacedBy(BingleSpacing.small),
                    ) {
                        Text(
                            state.nickname,
                            style = MaterialTheme.typography.headlineSmall,
                            modifier = Modifier.semantics { heading() },
                        )
                        Text(state.date.formatMedium(), style = MaterialTheme.typography.bodyLarge)
                        PatternsSection(patterns, onChange = { onPatternsEvent(GamePatternsEvent.OpenPicker) }, enabled = !state.isDeleting)
                        Text(
                            stringResource(Res.string.detail_cards_title),
                            style = MaterialTheme.typography.titleMedium,
                            modifier = Modifier.padding(top = BingleSpacing.large, bottom = BingleSpacing.small)
                                .semantics { heading() },
                        )
                    }
                }
                cardListSection(cards, onOpenCard)
                // Spec 014 AC-25: the lucky Cards, with their own "Add lucky card".
                item(key = "lucky-header") {
                    Row(
                        Modifier.padding(start = BingleSpacing.medium, end = BingleSpacing.small, top = BingleSpacing.large),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Text(
                            stringResource(Res.string.card_tag_lucky),
                            style = MaterialTheme.typography.titleMedium,
                            modifier = Modifier.weight(1f).semantics { heading() },
                        )
                        AddCardMenu(
                            stringResource(Res.string.action_add_lucky_card),
                            onManual = onAddLuckyCard,
                            onImport = onImport,
                            fab = false,
                            enabled = !state.isDeleting,
                        )
                    }
                }
                cardListSection(luckyCards, onOpenCard, lucky = true)
            }
        }
    }
}

@Composable
private fun DeleteDialogs(state: GameDetailUiState.Content, onEvent: (GameDetailEvent) -> Unit) {
    when {
        state.deleteFailed -> DeleteGameErrorAlert(onDismiss = { onEvent(GameDetailEvent.DeleteErrorShown) })
        state.isDeletePromptShown -> DeleteGameDialog(
            nickname = state.nickname,
            date = state.date,
            cardCount = state.cardCount,
            callCount = state.callCount,
            onConfirm = { onEvent(GameDetailEvent.DeleteConfirmed) },
            onDismiss = { onEvent(GameDetailEvent.DeleteDismissed) },
        )
    }
}

/** The active Patterns with their shapes and "Won" marks, and "Change" (spec 012 AC-18, AC-20). */
@Composable
private fun PatternsSection(patterns: GamePatternsUiState, onChange: () -> Unit, enabled: Boolean) {
    Column(Modifier.padding(top = BingleSpacing.large), verticalArrangement = Arrangement.spacedBy(BingleSpacing.small)) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text(
                stringResource(Res.string.detail_patterns_title),
                style = MaterialTheme.typography.titleMedium,
                modifier = Modifier.weight(1f).semantics { heading() },
            )
            TextButton(onClick = onChange, enabled = enabled && !patterns.isLoading && !patterns.loadFailed) {
                Text(stringResource(Res.string.action_change))
            }
        }
        if (patterns.loadFailed) {
            Text(stringResource(Res.string.detail_patterns_error), style = MaterialTheme.typography.bodyLarge)
        }
        patterns.activeRegular.forEach { pattern -> ActivePatternRow(pattern) }
        // Spec 014 AC-25: the selected lucky Patterns as their own group.
        if (patterns.activeLucky.isNotEmpty()) {
            Text(
                stringResource(Res.string.card_tag_lucky),
                style = MaterialTheme.typography.titleSmall,
                modifier = Modifier.padding(top = BingleSpacing.small).semantics { heading() },
            )
            patterns.activeLucky.forEach { pattern -> ActivePatternRow(pattern) }
        }
    }
}

@Composable
private fun ActivePatternRow(pattern: ActivePatternUi) {
    val name = patternName(pattern.name)
    Row(
        Modifier.fillMaxWidth().heightIn(min = BingleSizes.minTouchTarget),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(BingleSpacing.medium),
    ) {
        PatternPreview(pattern.preview.toSet(), stringResource(Res.string.picker_preview_description, name))
        Text(name, style = MaterialTheme.typography.bodyLarge, modifier = Modifier.weight(1f))
        if (pattern.isWon) BingleTag(stringResource(Res.string.play_pattern_won))
    }
}

/**
 * "Start playing", or "Resume" with the number of Calls; disabled with a reason until a Card is complete (spec 003
 * AC-1 to AC-3, spec 012 AC-19). The screen's bottom bar.
 */
@Composable
private fun PlayEntry(state: PlayEntryUiState, onPlay: () -> Unit) {
    val modifier = Modifier.fillMaxWidth().navigationBarsPadding().padding(BingleSpacing.medium)
    when (state) {
        // Nothing while loading, once finished, or when the play state can't be read; the cards section still works.
        PlayEntryUiState.Loading, PlayEntryUiState.Hidden, PlayEntryUiState.Error -> Unit
        PlayEntryUiState.Disabled -> Surface { Column(modifier, verticalArrangement = Arrangement.spacedBy(BingleSpacing.small)) {
            Button(onClick = {}, enabled = false, modifier = Modifier.fillMaxWidth().heightIn(min = BingleSizes.primaryButton)) {
                Text(stringResource(Res.string.action_start_playing))
            }
            Text(
                stringResource(Res.string.detail_play_disabled),
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        } }
        is PlayEntryUiState.Enabled -> Surface { Column(modifier, verticalArrangement = Arrangement.spacedBy(BingleSpacing.small)) {
            Button(onClick = onPlay, modifier = Modifier.fillMaxWidth().heightIn(min = BingleSizes.primaryButton)) {
                Text(stringResource(if (state.callCount == 0) Res.string.action_start_playing else Res.string.action_resume))
            }
            if (state.callCount > 0) {
                Text(
                    pluralStringResource(Res.plurals.detail_play_calls, state.callCount, state.callCount),
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        } }
    }
}

private val previewGame = GameDetailUiState.Content("Friday at St. Mary's", LocalDate(2026, 12, 12))

private val previewPatterns = GamePatternsUiState(
    isLoading = false,
    active = listOf(
        ActivePatternUi("single_line", PatternName.BuiltIn(BuiltInPattern.SINGLE_LINE), listOf(0, 1, 2, 3, 4), isWon = true),
        ActivePatternUi("four_corners", PatternName.BuiltIn(BuiltInPattern.FOUR_CORNERS), listOf(0, 4, 20, 24), isWon = false),
        ActivePatternUi("lucky_plus", PatternName.Custom("+"), listOf(2, 7, 10, 11, 13, 14, 17, 22), isWon = false, isLucky = true),
    ),
)

@Preview
@Composable
private fun GameDetailScreenPreview() = BingleTheme {
    GameDetailScreen(
        previewGame,
        CardListUiState.Content(
            listOf(
                CardRow("a", label = null, number = 1, isDraft = false, isLuckyNumbers = false),
                CardRow("b", label = "Blue 0042 with a very long label", number = 2, isDraft = false, isLuckyNumbers = false),
                CardRow("c", label = null, number = 3, isDraft = true, isLuckyNumbers = false),
            ),
        ),
        PlayEntryUiState.Enabled(callCount = 12), previewPatterns,
        onAddCard = {},
        onOpenCard = {},
        onPlay = {},
        onEditGame = {},
        onEvent = {},
        onPatternsEvent = {},
        onNewPattern = {},
        luckyCards = CardListUiState.Content(
            listOf(CardRow("l", label = null, number = 1, isDraft = false, isLuckyNumbers = true, shape = setOf(2, 7, 10, 11, 13, 14, 17, 22))),
        ),
        onAddLuckyCard = {},
    )
}

@Preview
@Composable
private fun GameDetailScreenDeletePromptPreview() = BingleTheme {
    GameDetailScreen(
        previewGame.copy(cardCount = 4, callCount = 23, isDeletePromptShown = true),
        CardListUiState.Empty,
        PlayEntryUiState.Enabled(callCount = 23), previewPatterns,
        onAddCard = {},
        onOpenCard = {},
        onPlay = {},
        onEditGame = {},
        onEvent = {},
        onPatternsEvent = {},
        onNewPattern = {},
    )
}

@Preview
@Composable
private fun GameDetailScreenNoCardsPreview() = BingleTheme {
    GameDetailScreen(previewGame, CardListUiState.Empty, PlayEntryUiState.Disabled, previewPatterns, onAddCard = {}, onOpenCard = {}, onPlay = {}, onEditGame = {}, onEvent = {}, onPatternsEvent = {}, onNewPattern = {})
}

@Preview
@Composable
private fun GameDetailScreenCardsErrorPreview() = BingleTheme {
    GameDetailScreen(previewGame, CardListUiState.Error, PlayEntryUiState.Error, previewPatterns, onAddCard = {}, onOpenCard = {}, onPlay = {}, onEditGame = {}, onEvent = {}, onPatternsEvent = {}, onNewPattern = {})
}

@Preview
@Composable
private fun GameDetailScreenLoadingPreview() = BingleTheme {
    GameDetailScreen(GameDetailUiState.Loading, CardListUiState.Loading, PlayEntryUiState.Loading, previewPatterns, onAddCard = {}, onOpenCard = {}, onPlay = {}, onEditGame = {}, onEvent = {}, onPatternsEvent = {}, onNewPattern = {})
}

@Preview
@Composable
private fun GameDetailScreenErrorPreview() = BingleTheme {
    GameDetailScreen(GameDetailUiState.Error, CardListUiState.Loading, PlayEntryUiState.Loading, previewPatterns, onAddCard = {}, onOpenCard = {}, onPlay = {}, onEditGame = {}, onEvent = {}, onPatternsEvent = {}, onNewPattern = {})
}

@Preview
@Composable
private fun GameDetailScreenNotFoundPreview() = BingleTheme {
    GameDetailScreen(GameDetailUiState.NotFound, CardListUiState.Loading, PlayEntryUiState.Loading, previewPatterns, onAddCard = {}, onOpenCard = {}, onPlay = {}, onEditGame = {}, onEvent = {}, onPatternsEvent = {}, onNewPattern = {})
}

@Preview
@Composable
private fun GameDetailScreenPatternsErrorPreview() = BingleTheme {
    GameDetailScreen(previewGame, CardListUiState.Empty, PlayEntryUiState.Disabled, GamePatternsUiState(isLoading = false, loadFailed = true), onAddCard = {}, onOpenCard = {}, onPlay = {}, onEditGame = {}, onEvent = {}, onPatternsEvent = {}, onNewPattern = {})
}
