package com.beam.bingle.feature.cards.presentation

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.beam.bingle.core.model.CardKind
import com.beam.bingle.core.model.GameId
import com.beam.bingle.feature.cards.domain.ObserveCardsUseCase
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn

/**
 * No events: "Add card" and row taps are navigation, wired by the app layer (AC-3, AC-39).
 *
 * @param kind the list shows only Cards of this kind, numbered among themselves (spec 014 AC-3, AC-9).
 */
class CardListViewModel internal constructor(gameId: GameId, kind: CardKind, observeCards: ObserveCardsUseCase) : ViewModel() {
    val uiState: StateFlow<CardListUiState> = observeCards(gameId)
        .map<_, CardListUiState> { all ->
            val cards = all.filter { it.kind == kind }
            if (cards.isEmpty()) {
                CardListUiState.Empty
            } else {
                CardListUiState.Content(cards.mapIndexed { index, card -> card.toRow(number = index + 1) })
            }
        }
        .catch { emit(CardListUiState.Error) } // a read failure must not crash the app; cancellation is not caught here
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), CardListUiState.Loading)
}
