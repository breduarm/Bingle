package com.beam.bingle.feature.cards.di

import com.beam.bingle.core.model.CardId
import com.beam.bingle.core.model.GameId
import com.beam.bingle.feature.cards.data.DefaultCardRepository
import com.beam.bingle.feature.cards.domain.CardRepository
import com.beam.bingle.feature.cards.domain.DeleteCardUseCase
import com.beam.bingle.feature.cards.domain.LoadCardUseCase
import com.beam.bingle.feature.cards.domain.ObserveCardsUseCase
import com.beam.bingle.feature.cards.domain.SaveCardUseCase
import com.beam.bingle.feature.cards.presentation.CardEditorViewModel
import com.beam.bingle.feature.cards.presentation.CardListViewModel
import org.koin.core.module.Module
import org.koin.dsl.module

/**
 * Needs `CardDao`, `IdGenerator` and `Clock` from the app graph.
 * `CardListViewModel` takes a [GameId] parameter; `CardEditorViewModel` takes a [GameId] and, to edit, a [CardId].
 */
val cardsModule: Module = module {
    single<CardRepository> { DefaultCardRepository(get()) }
    factory { ObserveCardsUseCase(get()) }
    factory { LoadCardUseCase(get()) }
    factory { SaveCardUseCase(get(), get(), get()) }
    factory { DeleteCardUseCase(get()) }
    factory { params -> CardListViewModel(params.get<GameId>(), get()) }
    factory { params -> CardEditorViewModel(params.get<GameId>(), params.getOrNull<CardId>(), get(), get(), get()) }
}
