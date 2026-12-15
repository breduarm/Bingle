package com.beam.bingle.feature.play.presentation

sealed interface GamePatternsEffect {
    /** The selection is saved: step 3 goes on to Game detail (spec 012 AC-11); Game detail just closes its sheet. */
    data object Confirmed : GamePatternsEffect
}
