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
    val missingCells: Set<Int> = emptySet(),
    val numberCount: Int,
    val fullyJudgedFlagCount: Int,
) {
    /** No flags, no empty or missing Cells, and at least one number, judging every Cell. */
    val isValid: Boolean get() = fullyJudgedFlagCount == 0 && emptyCells.isEmpty() && missingCells.isEmpty() && numberCount >= 1
}
