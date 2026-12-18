package com.beam.bingle.feature.patterns.di

import com.beam.bingle.core.model.PatternId
import com.beam.bingle.core.model.PatternKind
import com.beam.bingle.feature.patterns.data.DefaultPatternRepository
import com.beam.bingle.feature.patterns.domain.CountActiveGamesUseCase
import com.beam.bingle.feature.patterns.domain.DeletePatternUseCase
import com.beam.bingle.feature.patterns.domain.LoadPatternUseCase
import com.beam.bingle.feature.patterns.domain.ObservePatternLibraryUseCase
import com.beam.bingle.feature.patterns.domain.PatternRepository
import com.beam.bingle.feature.patterns.domain.SavePatternUseCase
import com.beam.bingle.feature.patterns.presentation.BuiltInPatternNames
import com.beam.bingle.feature.patterns.presentation.PatternEditorViewModel
import com.beam.bingle.feature.patterns.presentation.PatternLibraryViewModel
import org.koin.core.module.Module
import org.koin.dsl.module

/**
 * Spec 005 (Pattern library and editor). Needs `PatternDao`, `IdGenerator` and `Clock` from the app graph.
 * `PatternEditorViewModel` takes [BuiltInPatternNames]; to edit, a [PatternId]; for a new lucky Pattern, [PatternKind.LUCKY].
 */
val patternsModule: Module = module {
    single<PatternRepository> { DefaultPatternRepository(get()) }
    factory { ObservePatternLibraryUseCase(get()) }
    factory { LoadPatternUseCase(get()) }
    factory { SavePatternUseCase(get(), get(), get()) }
    factory { CountActiveGamesUseCase(get()) }
    factory { DeletePatternUseCase(get(), get()) }
    factory { PatternLibraryViewModel(get()) }
    factory { params ->
        PatternEditorViewModel(
            params.getOrNull<PatternId>(),
            params.get<BuiltInPatternNames>(),
            params.getOrNull<PatternKind>() ?: PatternKind.REGULAR,
            get(), get(), get(), get(), get(),
        )
    }
}
