package com.beam.bingle.feature.patterns.domain

import com.beam.bingle.core.common.AppResult
import com.beam.bingle.core.model.BuiltInPattern
import com.beam.bingle.core.model.LuckyBuiltInPattern
import com.beam.bingle.core.model.PatternId
import com.beam.bingle.core.model.PatternKind
import com.beam.bingle.core.model.WinPattern
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import kotlin.time.Clock

/**
 * The Pattern library (AC-3): the built-ins in their fixed order, then the custom ones by name; then the lucky built-ins
 * and the custom lucky ones by name (spec 014 AC-30).
 */
internal data class PatternLibrary(
    val builtIns: List<WinPattern>,
    val custom: List<WinPattern>,
    val luckyBuiltIns: List<WinPattern> = LuckyBuiltInPattern.entries.map { it.pattern },
    val lucky: List<WinPattern> = emptyList(),
) {
    /** Every live custom Pattern, both kinds. */
    val allCustom: List<WinPattern> get() = custom + lucky
}

internal class ObservePatternLibraryUseCase(private val repository: PatternRepository) {
    operator fun invoke(): Flow<PatternLibrary> = repository.observeCustom().map { all ->
        val (lucky, regular) = all.partition { it.kind == PatternKind.LUCKY }
        PatternLibrary(BuiltInPattern.entries.map { it.pattern }, regular, lucky = lucky)
    }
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
