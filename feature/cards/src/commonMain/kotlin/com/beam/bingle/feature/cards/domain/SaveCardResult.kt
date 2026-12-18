package com.beam.bingle.feature.cards.domain

import com.beam.bingle.core.common.AppError
import com.beam.bingle.core.common.PatternNameProblem
import com.beam.bingle.core.model.CardId
import com.beam.bingle.core.model.CardValidation

internal sealed interface SaveCardResult {
    data class Saved(val id: CardId) : SaveCardResult

    /** The Card breaks a rule and was not saved as a Draft (spec 002 AC-27, AC-28). */
    data class Invalid(val validation: CardValidation) : SaveCardResult

    /** The Game already has a Card with exactly these 25 Cells (spec 002 AC-29). */
    data object DuplicateCard : SaveCardResult

    data object InvalidLabel : SaveCardResult

    /** The Card being edited no longer exists in this Game. Nothing was saved. */
    data object CardNotFound : SaveCardResult

    data class Failed(val error: AppError) : SaveCardResult

    /** Spec 014 AC-12: a lucky Card of a new shape that no regular Pattern names. Ask for a name, then save again with it. */
    data class NeedsPatternName(val shape: Set<Int>) : SaveCardResult

    /** The name given for a new lucky Pattern can't be used (spec 005 AC-12 to AC-14, among lucky Patterns only). */
    data class InvalidPatternName(val problem: PatternNameProblem) : SaveCardResult
}
