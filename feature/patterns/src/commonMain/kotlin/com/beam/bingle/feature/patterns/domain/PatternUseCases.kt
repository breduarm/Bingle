package com.beam.bingle.feature.patterns.domain

import com.beam.bingle.core.common.AppResult
import com.beam.bingle.core.model.BuiltInPattern
import com.beam.bingle.core.model.PatternId
import com.beam.bingle.core.model.WinPattern
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import kotlin.time.Clock

/** The Pattern library (AC-3): the built-ins in their fixed order, then the custom ones by name. */
internal data class PatternLibrary(val builtIns: List<WinPattern>, val custom: List<WinPattern>)

internal class ObservePatternLibraryUseCase(private val repository: PatternRepository) {
    operator fun invoke(): Flow<PatternLibrary> =
        repository.observeCustom().map { PatternLibrary(BuiltInPattern.entries.map { it.pattern }, it) }
}

internal class LoadPatternUseCase(private val repository: PatternRepository) {
    suspend operator fun invoke(id: PatternId): AppResult<WinPattern?> = repository.getCustom(id)
}

internal class CountActiveGamesUseCase(private val repository: PatternRepository) {
    suspend operator fun invoke(id: PatternId): AppResult<Int> = repository.activeGameCount(id)
}

/** Deletes a custom Pattern (AC-24, AC-25). One that is already gone counts as deleted. */
internal class DeletePatternUseCase(private val repository: PatternRepository, private val clock: Clock) {
    suspend operator fun invoke(id: PatternId): AppResult<Unit> = when (val result = repository.delete(id, clock.now())) {
        is AppResult.Success -> AppResult.Success(Unit)
        is AppResult.Failure -> result
    }
}
