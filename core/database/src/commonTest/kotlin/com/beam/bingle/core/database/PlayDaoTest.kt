package com.beam.bingle.core.database

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFails
import kotlin.test.assertNull
import kotlin.test.assertTrue

class PlayDaoTest : DatabaseTest() {
    private val cells = "14,16,31,46,61,3,17,32,47,62,11,18,F,48,63,1,19,33,49,64,7,20,34,50,65"

    private fun withDatabase(block: suspend (BingleDatabase) -> Unit) = runTest {
        val db = inMemoryDatabaseBuilder().build(Dispatchers.Default)
        try {
            seed(db)
            block(db)
        } finally {
            db.close()
        }
    }

    private suspend fun seed(db: BingleDatabase) {
        listOf("g1", "g2").forEach {
            db.gameDao().insert(GameEntity(id = it, nickname = it, date = "2026-12-13", createdAtEpochMs = 0))
        }
        listOf("a" to "g1", "b" to "g1", "c" to "g2").forEach { (id, game) ->
            db.cardDao().upsert(CardEntity(id = id, gameId = game, label = null, cells = cells, createdAtEpochMs = 0))
        }
    }

    private fun win(card: String, pattern: String, call: Int, game: String = "g1") = WinEntity(game, card, pattern, call)

    @Test
    fun `calls are listed in the order called per game`() = withDatabase { db ->
        val dao = db.playDao()
        dao.recordCall("g1", 52, emptyList())
        dao.recordCall("g2", 9, emptyList())
        dao.recordCall("g1", 7, emptyList())

        assertEquals(listOf(52 to 1, 7 to 2), dao.observeCalls("g1").first().map { it.number to it.seq })
        assertEquals(2, dao.observeCallCount("g1").first())
        assertEquals(1, dao.observeCallCount("g2").first())
    }

    @Test
    fun `a number can be called only once per game`() = withDatabase { db ->
        val dao = db.playDao()
        dao.recordCall("g1", 7, emptyList())

        assertFails { dao.recordCall("g1", 7, emptyList()) }
        dao.recordCall("g2", 7, emptyList())
        assertEquals(1, dao.observeCallCount("g1").first())
    }

    @Test
    fun `a failed call stores neither the call nor its wins`() = withDatabase { db ->
        val dao = db.playDao()

        // A win for a Card that doesn't exist breaks a foreign key, so the whole transaction rolls back.
        assertFails { dao.recordCall("g1", 7, listOf(win("missing", "x", 7))) }

        assertEquals(0, dao.observeCallCount("g1").first())
        assertTrue(dao.observeWins("g1").first().isEmpty())
    }

    @Test
    fun `undo deletes the last call and its wins`() = withDatabase { db ->
        val dao = db.playDao()
        dao.recordCall("g1", 7, listOf(win("a", "single_line", 7)))
        dao.recordCall("g1", 52, listOf(win("a", "x", 52), win("b", "x", 52)))

        assertEquals(52, dao.undoLastCall("g1"))

        assertEquals(listOf(7), dao.observeCalls("g1").first().map { it.number })
        assertEquals(listOf(win("a", "single_line", 7)), dao.observeWins("g1").first())
    }

    @Test
    fun `undo repeats back to no calls`() = withDatabase { db ->
        val dao = db.playDao()
        dao.recordCall("g1", 7, emptyList())
        dao.recordCall("g1", 52, emptyList())

        assertEquals(52, dao.undoLastCall("g1"))
        assertEquals(7, dao.undoLastCall("g1"))
        assertNull(dao.undoLastCall("g1"))
        dao.recordCall("g1", 52, emptyList())
        assertEquals(listOf(52 to 1), dao.observeCalls("g1").first().map { it.number to it.seq })
    }

    @Test
    fun `deleting a card deletes its wins`() = withDatabase { db ->
        val dao = db.playDao()
        dao.recordCall("g1", 7, listOf(win("a", "x", 7), win("b", "x", 7)))

        db.cardDao().delete("a")

        assertEquals(listOf(win("b", "x", 7)), dao.observeWins("g1").first())
    }

    @Test
    fun `active patterns are replaced as a set with the wins activation produced`() = withDatabase { db ->
        val dao = db.playDao()
        dao.recordCall("g1", 7, emptyList())
        dao.setActivePatterns("g1", listOf("single_line", "x"), emptyList())

        dao.setActivePatterns("g1", listOf("blackout", "x"), listOf(win("a", "blackout", 7)))

        assertEquals(listOf("blackout", "x"), dao.observeActivePatternIds("g1").first())
        assertEquals(listOf(win("a", "blackout", 7)), dao.observeWins("g1").first())
        assertTrue(dao.observeActivePatternIds("g2").first().isEmpty())
    }

    @Test
    fun `win changes add and remove in one go`() = withDatabase { db ->
        val dao = db.playDao()
        dao.recordCall("g1", 7, listOf(win("a", "x", 7)))

        dao.applyWinChanges(add = listOf(win("b", "x", 7)), remove = listOf(win("a", "x", 7)))

        assertEquals(listOf(win("b", "x", 7)), dao.observeWins("g1").first())
    }

    @Test
    fun `play survives closing and reopening the database file`() = runTest {
        val name = "play-reopen-test.db"
        val first = fileDatabaseBuilder(name, deleteFirst = true).build(Dispatchers.Default)
        try {
            seed(first)
            first.playDao().setActivePatterns("g1", listOf("x"), emptyList())
            first.playDao().recordCall("g1", 7, listOf(win("a", "x", 7)))
            first.playDao().recordCall("g1", 52, emptyList())
        } finally {
            first.close()
        }

        val second = fileDatabaseBuilder(name, deleteFirst = false).build(Dispatchers.Default)
        try {
            val dao = second.playDao()
            assertEquals(listOf(7, 52), dao.observeCalls("g1").first().map { it.number })
            assertEquals(listOf("x"), dao.observeActivePatternIds("g1").first())
            assertEquals(listOf(win("a", "x", 7)), dao.observeWins("g1").first())
        } finally {
            second.close()
        }
    }
}
