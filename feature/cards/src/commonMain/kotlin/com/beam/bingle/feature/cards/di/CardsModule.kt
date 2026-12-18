package com.beam.bingle.feature.cards.di

import com.beam.bingle.core.model.CardId
import com.beam.bingle.core.model.CardKind
import com.beam.bingle.core.model.GameId
import com.beam.bingle.feature.cards.data.DefaultCardRepository
import com.beam.bingle.feature.cards.domain.CardRepository
import com.beam.bingle.feature.cards.domain.DeleteCardUseCase
import com.beam.bingle.feature.cards.domain.LoadCardUseCase
import com.beam.bingle.feature.cards.domain.ObserveCardsUseCase
import com.beam.bingle.feature.cards.domain.ObserveLuckyPatternsUseCase
import com.beam.bingle.feature.cards.domain.SaveCardUseCase
import com.beam.bingle.feature.cards.presentation.CardEditorViewModel
import com.beam.bingle.feature.cards.presentation.CardListViewModel
import com.beam.bingle.feature.cards.presentation.RegularPatternNames
import org.koin.core.module.Module
import org.koin.dsl.module

/**
 * Needs `CardDao`, `PatternDao`, `PlayDao`, `IdGenerator` and `Clock` from the app graph.
 * `CardListViewModel` takes a [GameId] and, for lucky Cards, [CardKind.LUCKY_NUMBERS]. `CardEditorViewModel` takes a
 * [GameId]; to edit, a [CardId]; for a new lucky Card, [CardKind.LUCKY_NUMBERS]. Give [RegularPatternNames] to any editor
 * that may hold a lucky Card, new or edited: without them, a lucky shape of a regular built-in asks for a name (spec 014 AC-12).
 */
val cardsModule: Module = module {
    single<CardRepository> { DefaultCardRepository(get(), get(), get(), get()) }
    factory { ObserveCardsUseCase(get()) }
    factory { LoadCardUseCase(get()) }
    factory { SaveCardUseCase(get(), get(), get()) }
    factory { DeleteCardUseCase(get()) }
    factory { ObserveLuckyPatternsUseCase(get()) }
    factory { params -> CardListViewModel(params.get<GameId>(), params.getOrNull<CardKind>() ?: CardKind.REGULAR, get()) }
    factory { params ->
        CardEditorViewModel(
            gameId = params.get<GameId>(),
            cardId = params.getOrNull<CardId>(),
            kind = params.getOrNull<CardKind>() ?: CardKind.REGULAR,
            regularNames = params.getOrNull<RegularPatternNames>() ?: RegularPatternNames(emptyList()),
            loadCard = get(),
            saveCard = get(),
            deleteCard = get(),
            observeLuckyPatterns = get(),
        )
    }
}
