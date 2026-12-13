package com.beam.bingle.core.model

/**
 * The result of [CardRules.validate].
 *
 * @property flags what to show the user, by cell index. Cells passed as `ignoring` are left out,
 *   including as one copy of a duplicate.
 * @property fullyJudgedFlagCount flags with every Cell judged, ignored ones included. Validity uses this.
 */
public data class CardValidation(
    val flags: Map<Int, Set<CellFlag>>,
    val emptyCells: Set<Int>,
    val numberCount: Int,
    val fullyJudgedFlagCount: Int,
    private val centerIsFree: Boolean,
) {
    /** No flags, no empty Cells, and at least one number, judging every Cell. */
    val isValid: Boolean get() = fullyJudgedFlagCount == 0 && emptyCells.isEmpty() && numberCount >= 1

    /** Set only when [isValid]: 25 numbers, or 24 with the center FREE, is standard; anything else is lucky numbers. */
    val kind: CardKind?
        get() = when {
            !isValid -> null
            numberCount == CardLayout.CELL_COUNT -> CardKind.STANDARD
            numberCount == CardLayout.CELL_COUNT - 1 && centerIsFree -> CardKind.STANDARD
            else -> CardKind.LUCKY_NUMBERS
        }
}
