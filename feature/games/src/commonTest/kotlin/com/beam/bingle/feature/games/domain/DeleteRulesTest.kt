package com.beam.bingle.feature.games.domain

import kotlin.test.Test
import kotlin.test.assertFalse
import kotlin.test.assertTrue

/** Spec 009 AC-5, AC-5a, AC-11. */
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

    // AC-11
    @Test
    fun `delete all shows from two games in total`() {
        assertFalse(DeleteRules.showsDeleteAll(GameCounts(active = 0, finished = 0)))
        assertFalse(DeleteRules.showsDeleteAll(GameCounts(active = 1, finished = 0)))
        assertFalse(DeleteRules.showsDeleteAll(GameCounts(active = 0, finished = 1)))
        assertTrue(DeleteRules.showsDeleteAll(GameCounts(active = 1, finished = 1)))
        assertTrue(DeleteRules.showsDeleteAll(GameCounts(active = 2, finished = 0)))
        assertTrue(DeleteRules.showsDeleteAll(GameCounts(active = 0, finished = 2)))
    }
}
