package com.beam.bingle.feature.cards.presentation

import com.beam.bingle.feature.cards.domain.CardLabel

/**
 * @property isNew title "New card" rather than "Edit card"; Delete is hidden (AC-42).
 * @property cells the 25 Cells, row-major (index = row * 5 + column).
 * @property focusedIndex the Cell the keypad types into, or null: then the keypad's keys do nothing.
 * @property keypad what the FREE/Number key offers, or null when no Cell has focus.
 * @property isLuckyNumbers a lucky Card's editor: "New lucky card" or "Edit lucky card", and the lucky Pattern choice
 *   (spec 014 AC-6, AC-7a). Its kind comes from where it is added, never from its layout (AC-8).
 * @property luckyPatterns the lucky Patterns to choose from, built-in first (AC-7a); empty in a regular Card's editor.
 * @property chosenPatternId the chosen lucky Pattern, or null (AC-7a to AC-7c).
 * @property luckyShape the numbered Cells: the shape this lucky Card will have, for the live preview (AC-7).
 * @property luckyShapeName the name of the library's lucky Pattern of [luckyShape], or null: a new one will be made
 *   (AC-7). Meaningless while [luckyShape] is empty.
 * @property emptyCount empty Cells, which Save stores as FREE: show "N empty cells will be saved as FREE" when above
 *   zero (spec 008 AC-14).
 * @property missingCount Missing Cells (spec 006 AC-29): show "N missing cells: fill them or make them FREE" when above
 *   zero. They are never saved as FREE.
 * @property isImport the editor of a Card of an import (spec 006 AC-28): title "Review card", "Done" for Save, "Remove
 *   from import" for Delete, no prompt. Save changes the import only. On a regular Card, empty Cells will be kept as
 *   Missing (AC-29): show that note in place of the FREE one.
 * @property isSaving a save or delete is running, or has succeeded and the editor is closing: input is ignored.
 */
data class CardEditorUiState(
    val isNew: Boolean,
    val isLoading: Boolean = false,
    val cells: List<CellUi> = emptyList(),
    val focusedIndex: Int? = null,
    val keypad: KeypadMode? = null,
    val label: String = "",
    val labelLength: Int = 0,
    val maxLabelLength: Int = CardLabel.MAX_LENGTH,
    val isLuckyNumbers: Boolean = false,
    val luckyPatterns: List<LuckyPatternUi> = emptyList(),
    val chosenPatternId: String? = null,
    val luckyShape: Set<Int> = emptySet(),
    val luckyShapeName: String? = null,
    val emptyCount: Int = 0,
    val missingCount: Int = 0,
    val dialog: EditorDialog? = null,
    val error: EditorError? = null,
    val isImport: Boolean = false,
    val isSaving: Boolean = false,
) {
    val canDelete: Boolean get() = !isNew && !isLoading && error != EditorError.LoadFailed

    /** The chosen lucky Pattern, named on the choice button (AC-7a); null when none is chosen. */
    val chosenPattern: LuckyPatternUi? get() = luckyPatterns.firstOrNull { it.id == chosenPatternId }
}
