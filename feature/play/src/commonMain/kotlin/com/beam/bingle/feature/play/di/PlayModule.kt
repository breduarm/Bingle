package com.beam.bingle.feature.play.di

import com.beam.bingle.core.model.GameId
import com.beam.bingle.feature.play.data.DefaultPatternCatalog
import com.beam.bingle.feature.play.data.DefaultPlayRepository
import com.beam.bingle.feature.play.domain.DeleteCardUseCase
import com.beam.bingle.feature.play.domain.EnterCallUseCase
import com.beam.bingle.feature.play.domain.FinishGameUseCase
import com.beam.bingle.feature.play.domain.ObservePlayEntryUseCase
import com.beam.bingle.feature.play.domain.ObservePlayUseCase
import com.beam.bingle.feature.play.domain.PatternCatalog
import com.beam.bingle.feature.play.domain.PlayRepository
import com.beam.bingle.feature.play.domain.ReconcileWinsUseCase
import com.beam.bingle.feature.play.domain.SetActivePatternsUseCase
import com.beam.bingle.feature.play.domain.TapNumberUseCase
import com.beam.bingle.feature.play.presentation.GamePatternsViewModel
import com.beam.bingle.feature.play.presentation.PlayEntryViewModel
import com.beam.bingle.feature.play.presentation.PlayViewModel
import org.koin.core.module.Module
import org.koin.dsl.module

/**
 * Spec 003 (play), finishing a Game (spec 004) and custom Patterns (spec 005). Needs `CardDao`, `PlayDao`, `PatternDao` and `Clock` from the app graph.
 * Every ViewModel takes a [GameId] parameter; [GamePatternsViewModel] also takes `openPickerAtStart: Boolean`
 * (spec 012: true for setup step 3, false for Game detail).
 */
val playModule: Module = module {
    single<PlayRepository> { DefaultPlayRepository(get(), get()) }
    single<PatternCatalog> { DefaultPatternCatalog(get()) }
    factory { ObservePlayUseCase(get(), get()) }
    factory { ObservePlayEntryUseCase(get()) }
    factory { EnterCallUseCase(get()) }
    factory { SetActivePatternsUseCase(get()) }
    factory { ReconcileWinsUseCase(get()) }
    factory { FinishGameUseCase(get(), get()) }
    factory { TapNumberUseCase(get(), get()) }
    factory { DeleteCardUseCase(get()) }
    factory { params -> PlayEntryViewModel(params.get<GameId>(), get()) }
    factory { params -> PlayViewModel(params.get<GameId>(), get(), get(), get(), get(), get(), get()) }
    factory { params -> GamePatternsViewModel(params.get<GameId>(), params.get<Boolean>(), get(), get()) }
}
