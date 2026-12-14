package com.beam.bingle.feature.play.data

import com.beam.bingle.core.database.CallEntity
import com.beam.bingle.core.database.PlayRows
import com.beam.bingle.core.database.WinEntity
import com.beam.bingle.core.database.toEntity
import com.beam.bingle.core.model.CardId
import com.beam.bingle.core.model.GameId
import com.beam.bingle.core.model.PatternId
import com.beam.bingle.core.model.Win
import com.beam.bingle.feature.play.GAME
import com.beam.bingle.feature.play.testCard
import kotlin.test.Test
import kotlin.test.assertEquals

class PlayMapperTest {
    @Test
    fun `rows become a snapshot keeping card and call order`() {
        val cards = listOf(testCard("a", createdAt = 1), testCard("b", createdAt = 2))
        val rows = PlayRows(
            cards = cards.map { it.toEntity() },
            calls = listOf(CallEntity(GAME, 52, seq = 1), CallEntity(GAME, 7, seq = 2)),
            activePatternIds = listOf("blackout", "x"),
            wins = listOf(WinEntity(GAME, "a", "x", 7)),
        )

        val snapshot = rows.toSnapshot()

        assertEquals(cards, snapshot.cards)
        assertEquals(listOf(52, 7), snapshot.calls)
        assertEquals(setOf(PatternId("blackout"), PatternId("x")), snapshot.activePatterns)
        assertEquals(listOf(Win(CardId("a"), PatternId("x"), 7)), snapshot.wins)
    }

    @Test
    fun `a win maps to its entity and back`() {
        val win = Win(CardId("a"), PatternId("single_line"), 61)

        assertEquals(WinEntity(GAME, "a", "single_line", 61), win.toEntity(GameId(GAME)))
        assertEquals(win, win.toEntity(GameId(GAME)).toWin())
    }
}
