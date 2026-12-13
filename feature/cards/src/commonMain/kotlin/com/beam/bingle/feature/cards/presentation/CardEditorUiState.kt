package com.beam.bingle.feature.cards.presentation

import com.beam.bingle.feature.cards.domain.CardLabel

/**
 * @property isNew title "New card" rather than "Edit card"; Delete is hidden (AC-42).
 * @property cells the 25 Cells, row-major (index = row * 5 + column).
 * @property focusedIndex the Cell the keypad types into, or null: then the keypad's keys do nothing.
 * @property keypad what the FREE/Number key offers, or null when no Cell has focus.
 * @property isLuckyNumbers show the live "Lucky numbers" tag (AC-26).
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
    val dialog: EditorDialog? = null,
    val error: EditorError? = null,
    val isSaving: Boolean = false,
) {
    val canDelete: Boolean get() = !isNew && !isLoading && error != EditorError.LoadFailed
}
