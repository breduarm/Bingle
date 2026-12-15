package com.beam.bingle.feature.games.domain

import kotlin.test.Test
import kotlin.test.assertEquals

/** Spec 012 AC-15, AC-16: where a Game opens from Home. */
class SetupRulesTest {
    @Test
    fun `no card and no pattern resumes at the cards step`() {
        assertEquals(SetupStep.Cards, SetupRules.resumeStep(cardCount = 0, activePatternCount = 0))
    }

    @Test
    fun `a card or a draft with no pattern resumes at the patterns step`() {
        assertEquals(SetupStep.Patterns, SetupRules.resumeStep(cardCount = 1, activePatternCount = 0))
        assertEquals(SetupStep.Patterns, SetupRules.resumeStep(cardCount = 6, activePatternCount = 0))
    }

    @Test
    fun `any active pattern means setup is done`() {
        assertEquals(SetupStep.Done, SetupRules.resumeStep(cardCount = 3, activePatternCount = 1))
    }

    // Edge case: every Card deleted after setup still opens Game detail.
    @Test
    fun `a game with patterns and no cards is done`() {
        assertEquals(SetupStep.Done, SetupRules.resumeStep(cardCount = 0, activePatternCount = 2))
    }
}
