package com.beam.bingle.feature.patterns.domain

import com.beam.bingle.core.common.AppError
import com.beam.bingle.core.common.AppResult
import com.beam.bingle.core.common.IdGenerator
import com.beam.bingle.core.common.PatternNameProblem
import com.beam.bingle.core.model.BuiltInPattern
import com.beam.bingle.core.model.PatternId
import com.beam.bingle.core.model.PatternRules
import com.beam.bingle.core.model.WinPattern
import kotlin.time.Clock

internal sealed interface SavePatternResult {
    data class Saved(val id: PatternId) : SavePatternResult

    data class Invalid(val check: PatternCheck) : SavePatternResult

    /** Another Pattern has exactly this shape (AC-15): "Save anyway" or "Keep editing". */
    data class SameShape(val pattern: WinPattern) : SavePatternResult

    /** The Pattern being edited was deleted meanwhile. Nothing was saved. */
    data object NotFound : SavePatternResult

    data class Failed(val error: AppError) : SavePatternResult
}

/**
 * Saves a new or edited custom Pattern (spec 005 AC-11 to AC-17, AC-22).
 *
 * @param builtInNames the built-ins' names as the app shows them, in its language (AC-14): they're platform
 *   strings, so the screen passes them in.
 */
internal class SavePatternUseCase(
    private val repository: PatternRepository,
    private val idGenerator: IdGenerator,
    private val clock: Clock,
) {
    /** @param allowSameShape the user chose "Save anyway" (AC-15). */
    suspend operator fun invoke(
        existing: PatternId?,
        rawName: String,
        shape: Set<Int>,
        builtInNames: List<String>,
        allowSameShape: Boolean,
    ): SavePatternResult {
        val custom = when (val result = repository.customPatterns()) {
            is AppResult.Success -> result.value
            is AppResult.Failure -> return SavePatternResult.Failed(result.error)
        }
        val check = PatternCheck.of(existing, rawName, shape, builtInNames, custom)
        if (!check.isValid) return SavePatternResult.Invalid(check)
        if (existing != null && custom.none { it.id == existing }) return SavePatternResult.NotFound
        if (!allowSameShape) {
            val all = BuiltInPattern.entries.map { it.pattern } + custom
            PatternRules.sameShapeAs(shape, all, except = existing)?.let { return SavePatternResult.SameShape(it) }
        }

        val id = existing ?: PatternId(idGenerator.newId())
        // An edit keeps its creation time in storage.
        return when (repository.save(id, rawName.trim(), shape, clock.now())) {
            PatternSaveOutcome.SAVED -> SavePatternResult.Saved(id)
            PatternSaveOutcome.NAME_TAKEN -> SavePatternResult.Invalid(check.copy(nameProblem = PatternNameProblem.TAKEN))
            PatternSaveOutcome.DELETED -> SavePatternResult.NotFound
            PatternSaveOutcome.FAILED -> SavePatternResult.Failed(AppError.Storage)
        }
    }

}
