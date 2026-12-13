package com.beam.bingle.feature.cards.domain

import com.beam.bingle.core.common.graphemeLength

internal sealed interface CardLabelValidation {
    /** [label] is trimmed, or null for no label. */
    data class Valid(val label: String?) : CardLabelValidation

    data object TooLong : CardLabelValidation
}

/** The rules for a Card's optional label (spec 002 AC-15). Counted like a Game nickname (spec 001 AC-19). */
internal object CardLabel {
    /** In user-visible characters: an emoji or an accented letter counts as one. */
    const val MAX_LENGTH: Int = 20

    fun validate(raw: String): CardLabelValidation {
        val trimmed = raw.trim()
        return when {
            trimmed.isEmpty() -> CardLabelValidation.Valid(null)
            trimmed.graphemeLength() > MAX_LENGTH -> CardLabelValidation.TooLong
            else -> CardLabelValidation.Valid(trimmed)
        }
    }

    /** The length the user sees, after trimming, for a live counter. */
    fun length(raw: String): Int = raw.trim().graphemeLength()
}
