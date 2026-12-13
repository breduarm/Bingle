package com.beam.bingle.ui.games

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.material3.ExtendedFloatingActionButton
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.tooling.preview.Preview
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import bingle.sharedui.generated.resources.Res
import bingle.sharedui.generated.resources.action_add_card
import bingle.sharedui.generated.resources.detail_cards_title
import bingle.sharedui.generated.resources.detail_error
import bingle.sharedui.generated.resources.detail_not_found
import com.beam.bingle.core.model.GameId
import com.beam.bingle.feature.cards.presentation.CardListUiState
import com.beam.bingle.feature.cards.presentation.CardListViewModel
import com.beam.bingle.feature.cards.presentation.CardRow
import com.beam.bingle.feature.games.presentation.GameDetailUiState
import com.beam.bingle.feature.games.presentation.GameDetailViewModel
import com.beam.bingle.ui.designsystem.BingleSpacing
import com.beam.bingle.ui.cards.cardListSection
import com.beam.bingle.ui.designsystem.BingleTheme
import com.beam.bingle.ui.designsystem.CenteredMessage
import kotlinx.datetime.LocalDate
import org.jetbrains.compose.resources.stringResource
import org.koin.compose.viewmodel.koinViewModel
import org.koin.core.parameter.parametersOf

@Composable
fun GameDetailRoute(
    gameId: String,
    onAddCard: () -> Unit,
    onOpenCard: (cardId: String) -> Unit,
    viewModel: GameDetailViewModel = koinViewModel(key = gameId) { parametersOf(GameId(gameId)) },
    cardsViewModel: CardListViewModel = koinViewModel(key = "cards:$gameId") { parametersOf(GameId(gameId)) },
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val cards by cardsViewModel.uiState.collectAsStateWithLifecycle()
    GameDetailScreen(state, cards, onAddCard = onAddCard, onOpenCard = onOpenCard)
}

/**
 * The Game header from `feature/games` and the cards section from `feature/cards`, composed here in
 * the app layer, so the features never depend on each other. No "Play" until spec 003.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun GameDetailScreen(
    state: GameDetailUiState,
    cards: CardListUiState,
    onAddCard: () -> Unit,
    onOpenCard: (cardId: String) -> Unit,
) {
    Scaffold(
        // The nickname is the header in the body, where a long one can wrap; the bar stays empty.
        topBar = { TopAppBar(title = {}) },
        floatingActionButton = {
            // Offered for every Game, with or without Cards (spec 002 AC-1, AC-2).
            if (state is GameDetailUiState.Content) {
                ExtendedFloatingActionButton(onClick = onAddCard) { Text(stringResource(Res.string.action_add_card)) }
            }
        },
    ) { padding ->
        val modifier = Modifier.fillMaxSize().padding(padding)
        when (state) {
            GameDetailUiState.Loading -> Box(modifier)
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
        onAddCard = {},
        onOpenCard = {},
    )
}

@Preview
@Composable
private fun GameDetailScreenNoCardsPreview() = BingleTheme {
    GameDetailScreen(previewGame, CardListUiState.Empty, onAddCard = {}, onOpenCard = {})
}

@Preview
@Composable
private fun GameDetailScreenCardsErrorPreview() = BingleTheme {
    GameDetailScreen(previewGame, CardListUiState.Error, onAddCard = {}, onOpenCard = {})
}

@Preview
@Composable
private fun GameDetailScreenLoadingPreview() = BingleTheme {
    GameDetailScreen(GameDetailUiState.Loading, CardListUiState.Loading, onAddCard = {}, onOpenCard = {})
}

@Preview
@Composable
private fun GameDetailScreenErrorPreview() = BingleTheme {
    GameDetailScreen(GameDetailUiState.Error, CardListUiState.Loading, onAddCard = {}, onOpenCard = {})
}

@Preview
@Composable
private fun GameDetailScreenNotFoundPreview() = BingleTheme {
    GameDetailScreen(GameDetailUiState.NotFound, CardListUiState.Loading, onAddCard = {}, onOpenCard = {})
}
