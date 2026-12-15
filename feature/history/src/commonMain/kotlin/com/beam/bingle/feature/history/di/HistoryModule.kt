package com.beam.bingle.feature.history.di

import com.beam.bingle.core.model.GameId
import com.beam.bingle.feature.history.data.DefaultHistoryRepository
import com.beam.bingle.feature.history.domain.DeleteFinishedGameUseCase
import com.beam.bingle.feature.history.domain.HistoryRepository
import com.beam.bingle.feature.history.domain.ObserveFinishedGameUseCase
import com.beam.bingle.feature.history.domain.ObserveFinishedGamesUseCase
import com.beam.bingle.feature.history.presentation.FinishedGameViewModel
import com.beam.bingle.feature.history.presentation.HistoryViewModel
import org.koin.core.module.Module
import org.koin.dsl.module

/** Spec 004 (history). Needs `GameDao` and `PlayDao` from the app graph. `FinishedGameViewModel` takes a [GameId] parameter. */
val historyModule: Module = module {
    single<HistoryRepository> { DefaultHistoryRepository(get(), get()) }
    factory { ObserveFinishedGamesUseCase(get()) }
    factory { ObserveFinishedGameUseCase(get()) }
    factory { DeleteFinishedGameUseCase(get()) }
    factory { HistoryViewModel(get(), get()) }
    factory { params -> FinishedGameViewModel(params.get<GameId>(), get(), get()) }
}
