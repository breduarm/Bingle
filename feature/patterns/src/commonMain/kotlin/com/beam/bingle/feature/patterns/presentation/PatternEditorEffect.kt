package com.beam.bingle.feature.patterns.presentation

sealed interface PatternEditorEffect {
    /** Saved: return to where the editor was opened from. From the picker, Play selects it (AC-28). */
    data class Saved(val patternId: String) : PatternEditorEffect

    /** Discarded, deleted, or nothing to save: return without a new Pattern. */
    data object Closed : PatternEditorEffect
}
