package com.beam.bingle.feature.cards.domain

import com.beam.bingle.core.common.AppError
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
}
