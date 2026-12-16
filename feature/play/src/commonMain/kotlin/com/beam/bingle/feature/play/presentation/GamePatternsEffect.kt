package com.beam.bingle.feature.play.presentation

sealed interface GamePatternsEffect {
    /** Step 3's selection is saved: it goes on to Game detail (spec 012 AC-11). */
    data object Confirmed : GamePatternsEffect
}
