package com.beam.bingle.feature.cards.presentation

sealed interface CardEditorEffect {
    /** Return to Game detail: saved, deleted, discarded, or nothing to save. */
    data object Close : CardEditorEffect
}
