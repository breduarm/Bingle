package com.beam.bingle.feature.games.domain

import kotlin.test.Test
import kotlin.test.assertFalse
import kotlin.test.assertTrue

/** Spec 009 AC-5, AC-5a. */
class DeleteRulesTest {
    @Test
    fun `an empty active game is deleted without asking`() {
        assertFalse(DeleteRules.needsConfirm(isFinished = false, GameContents(cardCount = 0, callCount = 0)))
    }

    @Test
    fun `a card or a draft makes it ask`() {
        assertTrue(DeleteRules.needsConfirm(isFinished = false, GameContents(cardCount = 1, callCount = 0)))
    }

    @Test
    fun `a call makes it ask even with every card deleted`() {
        assertTrue(DeleteRules.needsConfirm(isFinished = false, GameContents(cardCount = 0, callCount = 1)))
    }

    @Test
    fun `a finished game always asks`() {
        assertTrue(DeleteRules.needsConfirm(isFinished = true, GameContents(cardCount = 0, callCount = 0)))
    }
}
