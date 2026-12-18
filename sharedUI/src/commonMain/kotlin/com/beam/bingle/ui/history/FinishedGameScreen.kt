package com.beam.bingle.ui.history

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.Preview
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import bingle.sharedui.generated.resources.Res
import bingle.sharedui.generated.resources.action_edit_game
import bingle.sharedui.generated.resources.card_badge_incomplete
import bingle.sharedui.generated.resources.card_tag_lucky
import bingle.sharedui.generated.resources.finished_call
import bingle.sharedui.generated.resources.finished_call_description
import bingle.sharedui.generated.resources.finished_calls
import bingle.sharedui.generated.resources.finished_card_won
import bingle.sharedui.generated.resources.finished_cards
import bingle.sharedui.generated.resources.finished_draft_description
import bingle.sharedui.generated.resources.finished_error
import bingle.sharedui.generated.resources.finished_finished_on
import bingle.sharedui.generated.resources.finished_no_bingo
import bingle.sharedui.generated.resources.finished_not_found
import bingle.sharedui.generated.resources.finished_not_played
import bingle.sharedui.generated.resources.finished_pattern_not_won
import bingle.sharedui.generated.resources.finished_patterns
import bingle.sharedui.generated.resources.finished_played_on
import bingle.sharedui.generated.resources.finished_win
import bingle.sharedui.generated.resources.finished_win_description
import bingle.sharedui.generated.resources.finished_wins
import bingle.sharedui.generated.resources.play_call_count
import bingle.sharedui.generated.resources.play_card_description
import bingle.sharedui.generated.resources.play_pattern_chip_won
import bingle.sharedui.generated.resources.play_pattern_won
import com.beam.bingle.core.model.BuiltInPattern
import com.beam.bingle.core.model.GameId
import com.beam.bingle.core.model.PatternName
import com.beam.bingle.feature.history.presentation.CardWinUi
import com.beam.bingle.feature.history.presentation.FinishedCallUi
import com.beam.bingle.feature.history.presentation.FinishedCardUi
import com.beam.bingle.feature.history.presentation.FinishedCellUi
import com.beam.bingle.feature.history.presentation.FinishedGameEffect
import com.beam.bingle.feature.history.presentation.FinishedGameEvent
import com.beam.bingle.feature.history.presentation.FinishedGameUiState
import com.beam.bingle.feature.history.presentation.FinishedGameViewModel
import com.beam.bingle.feature.history.presentation.FinishedWinUi
import com.beam.bingle.feature.history.presentation.PatternResultUi
import com.beam.bingle.ui.designsystem.BingleSpacing
import com.beam.bingle.ui.designsystem.BingleTag
import com.beam.bingle.ui.designsystem.BingleTheme
import com.beam.bingle.ui.designsystem.CenteredMessage
import com.beam.bingle.ui.designsystem.DeleteGameDialog
import com.beam.bingle.ui.designsystem.DeleteGameErrorAlert
import com.beam.bingle.ui.designsystem.GameOverflowMenu
import com.beam.bingle.ui.designsystem.GridCell
import com.beam.bingle.ui.designsystem.ReadOnlyCardGrid
import com.beam.bingle.ui.designsystem.callText
import com.beam.bingle.ui.designsystem.cardTitle
import com.beam.bingle.ui.designsystem.formatMedium
import com.beam.bingle.ui.designsystem.formatMediumShort
import com.beam.bingle.ui.designsystem.patternName
import kotlinx.datetime.LocalDate
import kotlinx.datetime.LocalDateTime
import org.jetbrains.compose.resources.pluralStringResource
import org.jetbrains.compose.resources.stringResource
import org.koin.compose.viewmodel.koinViewModel
import org.koin.core.parameter.parametersOf

@Composable
fun FinishedGameRoute(
    gameId: String,
    onEditGame: () -> Unit,
    onDeleted: () -> Unit,
    viewModel: FinishedGameViewModel = koinViewModel(key = "finished:$gameId") { parametersOf(GameId(gameId)) },
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val currentOnDeleted by rememberUpdatedState(onDeleted)
    LaunchedEffect(viewModel) {
        viewModel.effects.collect { effect ->
            when (effect) {
                FinishedGameEffect.Deleted -> currentOnDeleted()
            }
        }
    }
    FinishedGameScreen(state, onEditGame, viewModel::onEvent)
}

/**
 * A finished Game, read-only (spec 004 AC-14 to AC-18): Play with the input removed. Nothing here can
 * change the Game, so there is no keypad, Undo, or edit action.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun FinishedGameScreen(state: FinishedGameUiState, onEditGame: () -> Unit, onEvent: (FinishedGameEvent) -> Unit) {
    if (state is FinishedGameUiState.Content) DeleteDialogs(state, onEvent)
    Scaffold(
        // The nickname is the header in the body, where a long one can wrap; the bar stays empty, as in Game detail.
        topBar = {
            TopAppBar(
                title = {},
                actions = {
                    // Spec 008 AC-2: only the nickname and date can change; everything else stays read-only.
                    if (state is FinishedGameUiState.Content) {
                        TextButton(onClick = onEditGame, enabled = !state.isDeleting) { Text(stringResource(Res.string.action_edit_game)) }
                        // Spec 009 AC-2.
                        GameOverflowMenu(onDeleteGame = { onEvent(FinishedGameEvent.DeleteTapped) }, enabled = !state.isDeleting)
                    }
                },
            )
        },
    ) { padding ->
        val modifier = Modifier.fillMaxSize().padding(padding)
        when (state) {
            FinishedGameUiState.Loading -> Box(modifier)
            FinishedGameUiState.NotFound -> CenteredMessage(stringResource(Res.string.finished_not_found), modifier)
            FinishedGameUiState.Error -> CenteredMessage(stringResource(Res.string.finished_error), modifier)
            is FinishedGameUiState.Content -> FinishedGameContent(state, modifier)
        }
    }
}

@Composable
private fun DeleteDialogs(state: FinishedGameUiState.Content, onEvent: (FinishedGameEvent) -> Unit) {
    when {
        state.deleteFailed -> DeleteGameErrorAlert(onDismiss = { onEvent(FinishedGameEvent.DeleteErrorShown) })
        // A finished Game always asks first (spec 009 AC-5).
        state.isDeletePromptShown -> DeleteGameDialog(
            nickname = state.nickname,
            date = state.date,
            cardCount = state.cards.size,
            callCount = state.calls.size,
            onConfirm = { onEvent(FinishedGameEvent.DeleteConfirmed) },
            onDismiss = { onEvent(FinishedGameEvent.DeleteDismissed) },
        )
    }
}

@Composable
private fun FinishedGameContent(state: FinishedGameUiState.Content, modifier: Modifier) {
    LazyColumn(
        modifier,
        contentPadding = PaddingValues(BingleSpacing.medium),
        verticalArrangement = Arrangement.spacedBy(BingleSpacing.medium),
    ) {
        item(key = "header") { Header(state) }
        item(key = "wins") { Wins(state.wins) }
        if (state.patterns.isNotEmpty()) item(key = "patterns") { Patterns(state.patterns) }
        item(key = "calls") { Calls(state.calls) }
        item(key = "cardsTitle") { SectionTitle(stringResource(Res.string.finished_cards)) }
        // One item per Card, so a Game with 36 Cards scrolls smoothly (AC-21).
        items(state.cards, key = { it.id }) { FinishedCard(it) }
    }
}

@Composable
private fun Header(state: FinishedGameUiState.Content) {
    Column(verticalArrangement = Arrangement.spacedBy(BingleSpacing.small)) {
        Text(state.nickname, style = MaterialTheme.typography.headlineSmall, modifier = Modifier.semantics { heading() })
        Text(stringResource(Res.string.finished_played_on, state.date.formatMedium()), style = MaterialTheme.typography.bodyLarge)
        Text(stringResource(Res.string.finished_finished_on, state.finishedAt.formatMediumShort()), style = MaterialTheme.typography.bodyLarge)
    }
}

@Composable
private fun SectionTitle(text: String) {
    Text(text, style = MaterialTheme.typography.titleMedium, modifier = Modifier.semantics { heading() })
}

/** Each win is one item, read as "Card 2, Single line, winning call B 7" (AC-15, UX notes). */
@Composable
private fun Wins(wins: List<FinishedWinUi>) {
    Column(verticalArrangement = Arrangement.spacedBy(BingleSpacing.small)) {
        SectionTitle(stringResource(Res.string.finished_wins))
        if (wins.isEmpty()) {
            Text(stringResource(Res.string.finished_no_bingo), style = MaterialTheme.typography.bodyLarge)
        }
        wins.forEach { win ->
            val card = cardTitle(win.cardLabel, win.cardNumber, win.isLuckyCard)
            val pattern = patternName(win.patternName, win.isLuckyPattern)
            val description = stringResource(Res.string.finished_win_description, card, pattern, win.call.letter, win.call.number)
            Text(
                stringResource(Res.string.finished_win, card, pattern, callText(win.call.letter, win.call.number)),
                style = MaterialTheme.typography.bodyLarge,
                modifier = Modifier.clearAndSetSemantics { contentDescription = description },
            )
        }
    }
}

/** Every active Pattern, "Won" or "Not won" in words, not color alone (AC-18). */
@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun Patterns(patterns: List<PatternResultUi>) {
    Column(verticalArrangement = Arrangement.spacedBy(BingleSpacing.small)) {
        SectionTitle(stringResource(Res.string.finished_patterns))
        FlowRow(
            horizontalArrangement = Arrangement.spacedBy(BingleSpacing.small),
            verticalArrangement = Arrangement.spacedBy(BingleSpacing.small),
        ) {
            patterns.forEach { pattern ->
                val result = stringResource(if (pattern.isWon) Res.string.play_pattern_won else Res.string.finished_pattern_not_won)
                BingleTag(stringResource(Res.string.play_pattern_chip_won, patternName(pattern.name, pattern.isLucky), result))
            }
        }
    }
}

/** Compact numbered chips, first Call first, read as "B 7, call 1 of 20" (AC-16). */
@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun Calls(calls: List<FinishedCallUi>) {
    Column(verticalArrangement = Arrangement.spacedBy(BingleSpacing.small)) {
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(BingleSpacing.small)) {
            SectionTitle(stringResource(Res.string.finished_calls))
            Text(pluralStringResource(Res.plurals.play_call_count, calls.size, calls.size), style = MaterialTheme.typography.bodyMedium)
        }
        FlowRow(
            horizontalArrangement = Arrangement.spacedBy(BingleSpacing.small),
            verticalArrangement = Arrangement.spacedBy(BingleSpacing.small),
        ) {
            calls.forEach { call ->
                val description = stringResource(Res.string.finished_call_description, call.letter, call.number, call.position, calls.size)
                Surface(
                    shape = MaterialTheme.shapes.small,
                    color = MaterialTheme.colorScheme.surfaceVariant,
                    modifier = Modifier.clearAndSetSemantics { contentDescription = description },
                ) {
                    Text(
                        stringResource(Res.string.finished_call, call.position, call.letter, call.number),
                        style = MaterialTheme.typography.labelLarge,
                        modifier = Modifier.padding(horizontal = BingleSpacing.small, vertical = BingleSpacing.small / 2),
                    )
                }
            }
        }
    }
}

/**
 * A played Card is marked by the Game's Calls, with its wins named and their shapes outlined. A Draft is
 * shown as saved, unmarked, with "Incomplete" and "Not played" in words (AC-17).
 */
@Composable
private fun FinishedCard(card: FinishedCardUi) {
    val title = cardTitle(card.label, card.number, card.isLuckyNumbers)
    Column(verticalArrangement = Arrangement.spacedBy(BingleSpacing.small)) {
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(BingleSpacing.small)) {
            Text(title, style = MaterialTheme.typography.titleMedium, maxLines = 1, overflow = TextOverflow.Ellipsis, modifier = Modifier.weight(1f, fill = false))
            if (card.isLuckyNumbers) BingleTag(stringResource(Res.string.card_tag_lucky))
            if (card.isDraft) BingleTag(stringResource(Res.string.card_badge_incomplete))
        }
        when {
            card.isDraft -> Text(stringResource(Res.string.finished_not_played), style = MaterialTheme.typography.bodyMedium)
            card.wins.isNotEmpty() -> Text(
                stringResource(Res.string.finished_card_won, card.wins.map { patternName(it.patternName, it.isLucky) }.joinToString(", ")),
                style = MaterialTheme.typography.bodyMedium,
            )
        }
        ReadOnlyCardGrid(
            cells = card.cells.map { GridCell(it.number, it.isFree, it.isMarked, it.column, it.row) },
            description = if (card.isDraft) {
                stringResource(Res.string.finished_draft_description, title)
            } else {
                stringResource(Res.string.play_card_description, title)
            },
            modifier = Modifier.fillMaxWidth(),
            winningCells = card.wins.flatMapTo(mutableSetOf()) { it.winningCells },
        )
    }
}

private val previewRows = listOf(
    listOf(14, 16, 31, 46, 61),
    listOf(3, 17, 32, 47, 62),
    listOf(11, 18, null, 48, 63),
    listOf(1, 19, 33, 49, 64),
    listOf(7, 20, 34, 50, 65),
)
private val previewCalls = listOf(52, 1, 19, 33, 49, 64, 14, 17, 65, 61, 47, 7)

private fun previewCard(id: String, number: Int, isDraft: Boolean = false, wins: List<CardWinUi> = emptyList()) = FinishedCardUi(
    id = id,
    label = null,
    number = number,
    isDraft = isDraft,
    cells = previewRows.flatMapIndexed { row, values ->
        values.mapIndexed { column, value ->
            val isFree = value == null && !isDraft
            FinishedCellUi(
                number = value,
                isFree = isFree,
                isMarked = !isDraft && (isFree || value in previewCalls),
                column = "BINGO"[column].toString(),
                row = row + 1,
            )
        }
    },
    wins = wins,
)

private val previewCallsUi = previewCalls.mapIndexed { i, n -> FinishedCallUi(i + 1, n, "BINGO"[(n - 1) / 15].toString()) }

@Preview
@Composable
private fun FinishedGameContentPreview() = BingleTheme {
    val singleLine = PatternName.BuiltIn(BuiltInPattern.SINGLE_LINE)
    FinishedGameScreen(
        FinishedGameUiState.Content(
            nickname = "Friday at St. Mary's",
            date = LocalDate(2026, 12, 12),
            finishedAt = LocalDateTime(2026, 12, 14, 21, 30),
            wins = listOf(FinishedWinUi(null, 1, singleLine, previewCallsUi[5])),
            patterns = listOf(
                PatternResultUi("single_line", singleLine, isWon = true),
                PatternResultUi("x", PatternName.BuiltIn(BuiltInPattern.X), isWon = false),
            ),
            calls = previewCallsUi,
            cards = listOf(
                previewCard("a", 1, wins = listOf(CardWinUi(singleLine, listOf(15, 16, 17, 18, 19)))),
                previewCard("d", 2, isDraft = true),
            ),
        ),
        onEditGame = {},
        onEvent = {},
    )
}

@Preview
@Composable
private fun FinishedGameNoBingoPreview() = BingleTheme {
    FinishedGameScreen(
        FinishedGameUiState.Content(
            nickname = "Bingo night",
            date = LocalDate(2026, 12, 5),
            finishedAt = LocalDateTime(2026, 12, 5, 22, 5),
            wins = emptyList(),
            patterns = listOf(PatternResultUi("x", PatternName.BuiltIn(BuiltInPattern.X), isWon = false)),
            calls = previewCallsUi.take(3),
            cards = listOf(previewCard("a", 1)),
        ),
        onEditGame = {},
        onEvent = {},
    )
}

@Preview
@Composable
private fun FinishedGameDeletePromptPreview() = BingleTheme {
    FinishedGameScreen(
        FinishedGameUiState.Content(
            nickname = "Bingo night",
            date = LocalDate(2026, 12, 5),
            finishedAt = LocalDateTime(2026, 12, 5, 22, 5),
            wins = emptyList(),
            patterns = emptyList(),
            calls = previewCallsUi.take(3),
            cards = listOf(previewCard("a", 1)),
            isDeletePromptShown = true,
        ),
        onEditGame = {},
        onEvent = {},
    )
}

@Preview
@Composable
private fun FinishedGameErrorPreview() = BingleTheme { FinishedGameScreen(FinishedGameUiState.Error, onEditGame = {}, onEvent = {}) }

@Preview
@Composable
private fun FinishedGameNotFoundPreview() = BingleTheme { FinishedGameScreen(FinishedGameUiState.NotFound, onEditGame = {}, onEvent = {}) }

@Preview
@Composable
private fun FinishedGameLoadingPreview() = BingleTheme { FinishedGameScreen(FinishedGameUiState.Loading, onEditGame = {}, onEvent = {}) }
