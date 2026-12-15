package com.beam.bingle.feature.games.di

import com.beam.bingle.core.model.GameId
import com.beam.bingle.feature.games.data.DefaultGameRepository
import com.beam.bingle.feature.games.domain.CreateGameUseCase
import com.beam.bingle.feature.games.domain.DeleteAllGamesUseCase
import com.beam.bingle.feature.games.domain.DeleteGameUseCase
import com.beam.bingle.feature.games.domain.GameRepository
import com.beam.bingle.feature.games.domain.ObserveActiveGamesUseCase
import com.beam.bingle.feature.games.domain.ObserveGameContentsUseCase
import com.beam.bingle.feature.games.domain.ObserveGameCountsUseCase
import com.beam.bingle.feature.games.domain.ObserveGameUseCase
import com.beam.bingle.feature.games.domain.TodayProvider
import com.beam.bingle.feature.games.domain.UpdateGameUseCase
import com.beam.bingle.feature.games.presentation.CreateGameViewModel
import com.beam.bingle.feature.games.presentation.DeleteAllGamesViewModel
import com.beam.bingle.feature.games.presentation.EditGameViewModel
import com.beam.bingle.feature.games.presentation.GameDetailViewModel
import com.beam.bingle.feature.games.presentation.HomeViewModel
import org.koin.core.module.Module
import org.koin.dsl.module

/** Needs `GameDao`, `IdGenerator` and `Clock` from the app graph. `GameDetailViewModel` and `EditGameViewModel` take a [GameId] parameter. */
val gamesModule: Module = module {
    single<GameRepository> { DefaultGameRepository(get()) }
    factory { CreateGameUseCase(get(), get(), get()) }
    factory { ObserveActiveGamesUseCase(get()) }
    factory { ObserveGameUseCase(get()) }
    factory { ObserveGameContentsUseCase(get()) }
    factory { DeleteGameUseCase(get()) }
    factory { ObserveGameCountsUseCase(get()) }
    factory { DeleteAllGamesUseCase(get()) }
    factory { TodayProvider(get()) }
    factory { HomeViewModel(get(), get()) }
    factory { CreateGameViewModel(get(), get()) }
    factory { UpdateGameUseCase(get()) }
    factory { params -> EditGameViewModel(params.get<GameId>(), get(), get(), get()) }
    factory { params -> GameDetailViewModel(params.get<GameId>(), get(), get(), get()) }
    factory { DeleteAllGamesViewModel(get(), get()) }
}
