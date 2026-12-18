package com.beam.bingle.feature.patterns.domain

import com.beam.bingle.core.common.AppError
import com.beam.bingle.core.common.AppResult
import com.beam.bingle.core.common.IdGenerator
import com.beam.bingle.core.common.PatternNameProblem
import com.beam.bingle.core.model.BuiltInPattern
import com.beam.bingle.core.model.LuckyBuiltInPattern
import com.beam.bingle.core.model.PatternId
import com.beam.bingle.core.model.PatternKind
import com.beam.bingle.core.model.PatternRules
import com.beam.bingle.core.model.WinPattern
import kotlin.time.Clock

internal sealed interface SavePatternResult {
    data class Saved(val id: PatternId) : SavePatternResult

    data class Invalid(val check: PatternCheck) : SavePatternResult

    /** Another Pattern has exactly this shape (AC-15): "Save anyway" or "Keep editing". */
    data class SameShape(val pattern: WinPattern) : SavePatternResult

    /** Another lucky Pattern has exactly this shape: a lucky shape is never shared (spec 014 AC-30a). Nothing was saved. */
    data class ShapeTaken(val pattern: WinPattern) : SavePatternResult

    /** The Pattern being edited was deleted meanwhile. Nothing was saved. */
    data object NotFound : SavePatternResult

    data class Failed(val error: AppError) : SavePatternResult
}

/**
 * Saves a new or edited custom Pattern (spec 005 AC-11 to AC-17, AC-22). A lucky Pattern (spec 014 AC-30a, AC-30b) is
 * checked among lucky Patterns only, never shares its shape, and an edit changes only its name.
 *
 * @param builtInNames the built-ins' names as the app shows them, in its language (AC-14): they're platform
 *   strings, so the screen passes them in.
 */
internal class SavePatternUseCase(
    private val repository: PatternRepository,
    private val idGenerator: IdGenerator,
    private val clock: Clock,
) {
    /**
     * @param allowSameShape the user chose "Save anyway" (AC-15). Never for a lucky Pattern.
     * @param kind the kind of a new Pattern; an edited one keeps its own.
     */
    suspend operator fun invoke(
        existing: PatternId?,
        rawName: String,
        shape: Set<Int>,
        builtInNames: List<String>,
        allowSameShape: Boolean,
        kind: PatternKind = PatternKind.REGULAR,
    ): SavePatternResult {
        val custom = when (val result = repository.customPatterns()) {
            is AppResult.Success -> result.value
            is AppResult.Failure -> return SavePatternResult.Failed(result.error)
        }
        val previous = existing?.let { id -> custom.firstOrNull { it.id == id } }
        val patternKind = previous?.kind ?: kind
        // A lucky Pattern's shape can't change (spec 014 AC-30b).
        val savedShape = previous?.takeIf { it.kind == PatternKind.LUCKY }?.preview ?: shape
        val check = PatternCheck.of(existing, rawName, savedShape, builtInNames, custom, patternKind)
        if (!check.isValid) return SavePatternResult.Invalid(check)
        if (existing != null && previous == null) return SavePatternResult.NotFound
        when (patternKind) {
            PatternKind.REGULAR -> if (!allowSameShape) {
                val all = BuiltInPattern.entries.map { it.pattern } + custom.filter { it.kind == PatternKind.REGULAR }
                PatternRules.sameShapeAs(savedShape, all, except = existing)?.let { return SavePatternResult.SameShape(it) }
            }
            PatternKind.LUCKY -> {
                val all = LuckyBuiltInPattern.entries.map { it.pattern } + custom.filter { it.kind == PatternKind.LUCKY }
                PatternRules.sameShapeAs(savedShape, all, except = existing)?.let { return SavePatternResult.ShapeTaken(it) }
            }
        }

        val id = existing ?: PatternId(idGenerator.newId())
        // An edit keeps its creation time in storage.
        return when (repository.save(id, rawName.trim(), savedShape, clock.now(), patternKind)) {
            PatternSaveOutcome.SAVED -> SavePatternResult.Saved(id)
            PatternSaveOutcome.NAME_TAKEN -> SavePatternResult.Invalid(check.copy(nameProblem = PatternNameProblem.TAKEN))
            // Another lucky Pattern took it meanwhile; it's in the library now, so saving again names it.
            PatternSaveOutcome.SHAPE_TAKEN -> SavePatternResult.Failed(AppError.Storage)
            PatternSaveOutcome.DELETED -> SavePatternResult.NotFound
            PatternSaveOutcome.FAILED -> SavePatternResult.Failed(AppError.Storage)
        }
    }

}
