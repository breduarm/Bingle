package com.beam.bingle.feature.patterns.presentation

import com.beam.bingle.core.model.PatternName

/** The Pattern library (spec 005 AC-3 to AC-7). */
sealed interface PatternLibraryUiState {
    data object Loading : PatternLibraryUiState

    data object Error : PatternLibraryUiState

    /** @property custom empty: show the empty state below the built-ins (AC-4). */
    data class Content(val builtIns: List<PatternRowUi>, val custom: List<PatternRowUi>) : PatternLibraryUiState
}

/**
 * @property cells the first shape's cell indices, row-major, for the preview.
 * @property isBuiltIn tagged "Built-in"; not tappable, editable or deletable (AC-6).
 */
data class PatternRowUi(val id: String, val name: PatternName, val cells: List<Int>, val cellCount: Int, val isBuiltIn: Boolean)
