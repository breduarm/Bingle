package com.beam.bingle.feature.games.domain

import kotlin.test.Test
import kotlin.test.assertEquals

/** Spec 012 AC-15, AC-16, and spec 014 AC-33: where a Game opens from Home. */
class SetupRulesTest {
    @Test
    fun `no card and no pattern resumes at the cards step`() {
        assertEquals(SetupStep.Cards, SetupRules.resumeStep(cardCount = 0, luckyCardCount = 0, activePatternCount = 0))
    }

    // Spec 014 AC-33: regular Cards only resume at the Lucky numbers step.
    @Test
    fun `regular cards or drafts only with no pattern resume at the lucky numbers step`() {
        assertEquals(SetupStep.LuckyCards, SetupRules.resumeStep(cardCount = 1, luckyCardCount = 0, activePatternCount = 0))
        assertEquals(SetupStep.LuckyCards, SetupRules.resumeStep(cardCount = 6, luckyCardCount = 0, activePatternCount = 0))
    }

    // Spec 014 AC-33
    @Test
    fun `any lucky card or draft with no pattern resumes at the patterns step`() {
        assertEquals(SetupStep.Patterns, SetupRules.resumeStep(cardCount = 1, luckyCardCount = 1, activePatternCount = 0))
        assertEquals(SetupStep.Patterns, SetupRules.resumeStep(cardCount = 5, luckyCardCount = 2, activePatternCount = 0))
    }

    @Test
    fun `any active pattern means setup is done`() {
        assertEquals(SetupStep.Done, SetupRules.resumeStep(cardCount = 3, luckyCardCount = 1, activePatternCount = 1))
    }

    // Edge case: every Card deleted after setup still opens Game detail.
    @Test
    fun `a game with patterns and no cards is done`() {
        assertEquals(SetupStep.Done, SetupRules.resumeStep(cardCount = 0, luckyCardCount = 0, activePatternCount = 2))
    }
}
