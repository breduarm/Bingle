package com.beam.bingle.core.database

import com.beam.bingle.core.model.CardLayout
import com.beam.bingle.core.model.CardRules
import com.beam.bingle.core.model.Cell

/**
 * The rule that made a Card lucky numbers before spec 014 (spec 008 AC-12, AC-13): a valid Card that is neither 25
 * numbers nor 24 with the center FREE. Kept only for [MIGRATION_4_5], which removes those Cards (spec 014 AC-34).
 * The kind part is frozen: never change it to follow later rules. Validity uses the live [CardRules], so a change to
 * the validation rules would reach the migration too; `LegacyLuckyRuleTest` pins the cases that matter.
 */
internal object LegacyLuckyRule {
    /** False for a Draft, a standard Card, or Cells this app didn't write. */
    fun wasLucky(encodedCells: String): Boolean {
        val layout = try {
            decodeCells(encodedCells)
        } catch (e: IllegalArgumentException) {
            return false
        }
        return wasLucky(layout)
    }

    fun wasLucky(layout: CardLayout): Boolean {
        if (!CardRules.validate(layout).isValid) return false
        val numbers = layout.cells.count { it is Cell.Number }
        val centerIsFree = layout.cells[CardLayout.CENTER] == Cell.Free
        val standard = numbers == CardLayout.CELL_COUNT || (numbers == CardLayout.CELL_COUNT - 1 && centerIsFree)
        return !standard
    }
}
