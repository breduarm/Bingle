package com.beam.bingle.feature.games.presentation

sealed interface HomeEffect {
    /**
     * The app opened with no active Games: show Create game over Home (spec 008 AC-7). Sent at most once per
     * [HomeViewModel], so Cancel lands on the empty Home and Create game doesn't open again (AC-8). A restored Home
     * (process death, a destroyed activity) gets a new ViewModel that sends it again: the app layer remembers that the
     * launch was handled, in state saved with Home.
     */
    data object OpenCreateGame : HomeEffect

    /** A swipe delete failed and nothing was deleted (spec 009 AC-17): say so; the row stays. */
    data object DeleteFailed : HomeEffect
}
