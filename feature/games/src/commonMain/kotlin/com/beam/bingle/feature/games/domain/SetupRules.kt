package com.beam.bingle.feature.games.domain

/**
 * Where a Game opens from Home (spec 012 AC-15, AC-16). Public, so Swift can read it from a Home row.
 *
 * [Cards] and [Patterns] are setup steps 2 and 3; [Done] opens Game detail.
 */
enum class SetupStep { Cards, Patterns, Done }

/** Spec 012: a Game's setup is finished once it has an active Pattern, which only step 3 sets. */
internal object SetupRules {
    /** [cardCount] includes Drafts: a Draft is enough to skip to the Patterns step (AC-15). */
    fun resumeStep(cardCount: Int, activePatternCount: Int): SetupStep = when {
        activePatternCount > 0 -> SetupStep.Done
        cardCount > 0 -> SetupStep.Patterns
        else -> SetupStep.Cards
    }
}
