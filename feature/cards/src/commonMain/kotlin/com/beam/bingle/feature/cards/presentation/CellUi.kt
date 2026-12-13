package com.beam.bingle.feature.cards.presentation

import com.beam.bingle.core.model.CellFlag
import com.beam.bingle.core.model.Column

/**
 * One Cell as the editor shows it. The UI builds its accessibility label from these fields, e.g.
 * "B, row 2, 22, out of range 1 to 15", so no platform re-implements the column ranges.
 *
 * @property column the Cell's column; its letter is `column.name`.
 * @property row 1 to 5, top to bottom.
 * @property rangeStart the lowest number the column allows, for "out of range 1 to 15".
 * @property rangeEnd the highest number the column allows.
 * @property text the number as typed so far, or "" for FREE and empty Cells.
 * @property flags what to point out; empty while the Cell is still being typed (AC-21, AC-22).
 * @property isMissing an empty Cell pointed out after a Save that could not go through (AC-28).
 */
data class CellUi(
    val column: Column,
    val row: Int,
    val rangeStart: Int,
    val rangeEnd: Int,
    val text: String,
    val isFree: Boolean,
    val isEmpty: Boolean,
    val flags: Set<CellFlag>,
    val isFocused: Boolean,
    val isMissing: Boolean,
)
