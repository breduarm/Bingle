package com.beam.bingle.ui.games

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExtendedFloatingActionButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.tooling.preview.Preview
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import bingle.sharedui.generated.resources.Res
import bingle.sharedui.generated.resources.action_add_card
import bingle.sharedui.generated.resources.action_edit_game
import bingle.sharedui.generated.resources.action_play
import bingle.sharedui.generated.resources.action_resume
import bingle.sharedui.generated.resources.detail_cards_title
import bingle.sharedui.generated.resources.detail_error
import bingle.sharedui.generated.resources.detail_not_found
import bingle.sharedui.generated.resources.detail_play_calls
import bingle.sharedui.generated.resources.detail_play_disabled
import com.beam.bingle.core.model.GameId
import com.beam.bingle.feature.cards.presentation.CardListUiState
import com.beam.bingle.feature.cards.presentation.CardListViewModel
import com.beam.bingle.feature.cards.presentation.CardRow
import com.beam.bingle.feature.games.presentation.GameDetailEffect
import com.beam.bingle.feature.games.presentation.GameDetailEvent
import com.beam.bingle.feature.games.presentation.GameDetailUiState
import com.beam.bingle.feature.games.presentation.GameDetailViewModel
import com.beam.bingle.feature.play.presentation.PlayEntryUiState
import com.beam.bingle.feature.play.presentation.PlayEntryViewModel
import com.beam.bingle.ui.cards.cardListSection
import com.beam.bingle.ui.designsystem.BingleSizes
import com.beam.bingle.ui.designsystem.BingleSpacing
import com.beam.bingle.ui.designsystem.BingleTheme
import com.beam.bingle.ui.designsystem.CenteredMessage
import com.beam.bingle.ui.designsystem.DeleteGameDialog
import com.beam.bingle.ui.designsystem.DeleteGameErrorAlert
import com.beam.bingle.ui.designsystem.GameOverflowMenu
import com.beam.bingle.ui.designsystem.formatMedium
import kotlinx.datetime.LocalDate
import org.jetbrains.compose.resources.pluralStringResource
import org.jetbrains.compose.resources.stringResource
import org.koin.compose.viewmodel.koinViewModel
import org.koin.core.parameter.parametersOf

@Composable
fun GameDetailRoute(
    gameId: String,
    onAddCard: () -> Unit,
    onOpenCard: (cardId: String) -> Unit,
    onPlay: () -> Unit,
    onEditGame: () -> Unit,
    onFinished: () -> Unit,
    onDeleted: () -> Unit,
    viewModel: GameDetailViewModel = koinViewModel(key = gameId) { parametersOf(GameId(gameId)) },
    cardsViewModel: CardListViewModel = koinViewModel(key = "cards:$gameId") { parametersOf(GameId(gameId)) },
    playEntryViewModel: PlayEntryViewModel = koinViewModel(key = "playEntry:$gameId") { parametersOf(GameId(gameId)) },
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val cards by cardsViewModel.uiState.collectAsStateWithLifecycle()
    val playEntry by playEntryViewModel.uiState.collectAsStateWithLifecycle()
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
        onAddCard = { if (!deleting) onAddCard() },
        onOpenCard = { cardId -> if (!deleting) onOpenCard(cardId) },
        onPlay = { if (!deleting) onPlay() },
        onEditGame = onEditGame,
        onEvent = viewModel::onEvent,
    )
}

/**
 * The Game header from `feature/games`, the Play entry point from `feature/play` and the cards section
 * from `feature/cards`, composed here in the app layer, so the features never depend on each other.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun GameDetailScreen(
    state: GameDetailUiState,
    cards: CardListUiState,
    playEntry: PlayEntryUiState,
    onAddCard: () -> Unit,
    onOpenCard: (cardId: String) -> Unit,
    onPlay: () -> Unit,
    onEditGame: () -> Unit,
    onEvent: (GameDetailEvent) -> Unit,
) {
    if (state is GameDetailUiState.Content) DeleteDialogs(state, onEvent)
    Scaffold(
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
        floatingActionButton = {
            // Offered for every Game, with or without Cards (spec 002 AC-1, AC-2).
            if (state is GameDetailUiState.Content) {
                ExtendedFloatingActionButton(onClick = onAddCard) { Text(stringResource(Res.string.action_add_card)) }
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
                        PlayEntry(playEntry, onPlay)
                        Text(
                            stringResource(Res.string.detail_cards_title),
                            style = MaterialTheme.typography.titleMedium,
                            modifier = Modifier.padding(top = BingleSpacing.large, bottom = BingleSpacing.small)
                                .semantics { heading() },
                        )
                    }
                }
                cardListSection(cards, onOpenCard)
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

/** Play, or Resume with the number of Calls; disabled with a reason until a Card is complete (spec 003 AC-1 to AC-3). */
@Composable
private fun PlayEntry(state: PlayEntryUiState, onPlay: () -> Unit) {
    when (state) {
        // Nothing while loading, once finished, or when the play state can't be read; the cards section still works.
        PlayEntryUiState.Loading, PlayEntryUiState.Hidden, PlayEntryUiState.Error -> Unit
        PlayEntryUiState.Disabled -> Column(verticalArrangement = Arrangement.spacedBy(BingleSpacing.small)) {
            Button(onClick = {}, enabled = false, modifier = Modifier.fillMaxWidth().heightIn(min = BingleSizes.primaryButton)) {
                Text(stringResource(Res.string.action_play))
            }
            Text(
                stringResource(Res.string.detail_play_disabled),
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
        is PlayEntryUiState.Enabled -> Column(verticalArrangement = Arrangement.spacedBy(BingleSpacing.small)) {
            Button(onClick = onPlay, modifier = Modifier.fillMaxWidth().heightIn(min = BingleSizes.primaryButton)) {
                Text(stringResource(if (state.callCount == 0) Res.string.action_play else Res.string.action_resume))
            }
            if (state.callCount > 0) {
                Text(
                    pluralStringResource(Res.plurals.detail_play_calls, state.callCount, state.callCount),
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }
    }
}

private val previewGame = GameDetailUiState.Content("Friday at St. Mary's", LocalDate(2026, 12, 12))

@Preview
@Composable
private fun GameDetailScreenPreview() = BingleTheme {
    GameDetailScreen(
        previewGame,
        CardListUiState.Content(
            listOf(
                CardRow("a", label = null, number = 1, isDraft = false, isLuckyNumbers = false),
                CardRow("b", label = "Blue 0042 with a very long label", number = 2, isDraft = false, isLuckyNumbers = true),
                CardRow("c", label = null, number = 3, isDraft = true, isLuckyNumbers = false),
            ),
        ),
        PlayEntryUiState.Enabled(callCount = 12),
        onAddCard = {},
        onOpenCard = {},
        onPlay = {},
        onEditGame = {},
        onEvent = {},
    )
}

@Preview
@Composable
private fun GameDetailScreenDeletePromptPreview() = BingleTheme {
    GameDetailScreen(
        previewGame.copy(cardCount = 4, callCount = 23, isDeletePromptShown = true),
        CardListUiState.Empty,
        PlayEntryUiState.Enabled(callCount = 23),
        onAddCard = {},
        onOpenCard = {},
        onPlay = {},
        onEditGame = {},
        onEvent = {},
    )
}

@Preview
@Composable
private fun GameDetailScreenNoCardsPreview() = BingleTheme {
    GameDetailScreen(previewGame, CardListUiState.Empty, PlayEntryUiState.Disabled, onAddCard = {}, onOpenCard = {}, onPlay = {}, onEditGame = {}, onEvent = {})
}

@Preview
@Composable
private fun GameDetailScreenCardsErrorPreview() = BingleTheme {
    GameDetailScreen(previewGame, CardListUiState.Error, PlayEntryUiState.Error, onAddCard = {}, onOpenCard = {}, onPlay = {}, onEditGame = {}, onEvent = {})
}

@Preview
@Composable
private fun GameDetailScreenLoadingPreview() = BingleTheme {
    GameDetailScreen(GameDetailUiState.Loading, CardListUiState.Loading, PlayEntryUiState.Loading, onAddCard = {}, onOpenCard = {}, onPlay = {}, onEditGame = {}, onEvent = {})
}

@Preview
@Composable
private fun GameDetailScreenErrorPreview() = BingleTheme {
    GameDetailScreen(GameDetailUiState.Error, CardListUiState.Loading, PlayEntryUiState.Loading, onAddCard = {}, onOpenCard = {}, onPlay = {}, onEditGame = {}, onEvent = {})
}

@Preview
@Composable
private fun GameDetailScreenNotFoundPreview() = BingleTheme {
    GameDetailScreen(GameDetailUiState.NotFound, CardListUiState.Loading, PlayEntryUiState.Loading, onAddCard = {}, onOpenCard = {}, onPlay = {}, onEditGame = {}, onEvent = {})
}
