package com.beam.bingle.feature.play.di

import com.beam.bingle.core.model.GameId
import com.beam.bingle.feature.play.data.DefaultPatternCatalog
import com.beam.bingle.feature.play.data.DefaultPlayRepository
import com.beam.bingle.feature.play.domain.EnterCallUseCase
import com.beam.bingle.feature.play.domain.FinishGameUseCase
import com.beam.bingle.feature.play.domain.ObservePlayEntryUseCase
import com.beam.bingle.feature.play.domain.ObservePlayUseCase
import com.beam.bingle.feature.play.domain.PatternCatalog
import com.beam.bingle.feature.play.domain.PlayRepository
import com.beam.bingle.feature.play.domain.ReconcileWinsUseCase
import com.beam.bingle.feature.play.domain.SetActivePatternsUseCase
import com.beam.bingle.feature.play.domain.TapNumberUseCase
import com.beam.bingle.feature.play.domain.UndoCallUseCase
import com.beam.bingle.feature.play.presentation.PlayEntryViewModel
import com.beam.bingle.feature.play.presentation.PlayViewModel
import org.koin.core.module.Module
import org.koin.dsl.module

/**
 * Spec 003 (play), finishing a Game (spec 004) and custom Patterns (spec 005). Needs `CardDao`, `PlayDao`, `PatternDao` and `Clock` from the app graph.
 * Both ViewModels take a [GameId] parameter.
 */
val playModule: Module = module {
    single<PlayRepository> { DefaultPlayRepository(get(), get()) }
    single<PatternCatalog> { DefaultPatternCatalog(get()) }
    factory { ObservePlayUseCase(get(), get()) }
    factory { ObservePlayEntryUseCase(get()) }
    factory { EnterCallUseCase(get()) }
    factory { UndoCallUseCase(get()) }
    factory { SetActivePatternsUseCase(get()) }
    factory { ReconcileWinsUseCase(get()) }
    factory { FinishGameUseCase(get(), get()) }
    factory { TapNumberUseCase(get(), get()) }
    factory { params -> PlayEntryViewModel(params.get<GameId>(), get()) }
    factory { params -> PlayViewModel(params.get<GameId>(), get(), get(), get(), get(), get(), get(), get()) }
}
