package com.beam.bingle.feature.games.domain

/**
 * Where a Game opens from Home (spec 012 AC-15, AC-16; spec 014 AC-33). Public, so Swift can read it from a Home row.
 *
 * [Cards], [LuckyCards] and [Patterns] are setup steps 2, 3 and 4; [Done] opens Game detail.
 */
enum class SetupStep { Cards, LuckyCards, Patterns, Done }

/** Spec 012: a Game's setup is finished once it has an active Pattern, which only the Patterns step sets. */
internal object SetupRules {
    /**
     * [cardCount] counts every Card, and [luckyCardCount] the lucky ones; both include Drafts. A regular Card is enough to
     * reach the Lucky numbers step, and a lucky one the Patterns step (spec 014 AC-33, replacing spec 012 AC-15).
     */
    fun resumeStep(cardCount: Int, luckyCardCount: Int, activePatternCount: Int): SetupStep = when {
        activePatternCount > 0 -> SetupStep.Done
        luckyCardCount > 0 -> SetupStep.Patterns
        cardCount > 0 -> SetupStep.LuckyCards
        else -> SetupStep.Cards
    }
}
