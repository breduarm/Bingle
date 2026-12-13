package com.beam.bingle.feature.cards.di

import com.beam.bingle.feature.cards.data.DefaultCardRepository
import com.beam.bingle.feature.cards.domain.CardRepository
import com.beam.bingle.feature.cards.domain.DeleteCardUseCase
import com.beam.bingle.feature.cards.domain.LoadCardUseCase
import com.beam.bingle.feature.cards.domain.ObserveCardsUseCase
import com.beam.bingle.feature.cards.domain.SaveCardUseCase
import org.koin.core.module.Module
import org.koin.dsl.module

/** Needs `CardDao`, `IdGenerator` and `Clock` from the app graph. ViewModels arrive in step 2b. */
val cardsModule: Module = module {
    single<CardRepository> { DefaultCardRepository(get()) }
    factory { ObserveCardsUseCase(get()) }
    factory { LoadCardUseCase(get()) }
    factory { SaveCardUseCase(get(), get(), get()) }
    factory { DeleteCardUseCase(get()) }
}
