package com.beam.bingle.core.database

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFails
import kotlin.test.assertFailsWith
import kotlin.test.assertFalse
import kotlin.test.assertNull
import kotlin.test.assertTrue
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.async
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.onEach
import kotlinx.coroutines.flow.take
import kotlinx.coroutines.flow.toList
import kotlinx.coroutines.test.runTest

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

    // Spec 010 AC-5, AC-20
    @Test
    fun `removeCall deletes a middle call and keeps the order`() = withDatabase { db ->
        val dao = db.playDao()
        listOf(7, 52, 18).forEach { dao.recordCall("g1", it, emptyList()) }

        assertTrue(dao.removeCall("g1", 52, add = emptyList(), remove = emptyList()))

        assertEquals(listOf(7, 18), dao.observeCalls("g1").first().map { it.number })
        assertEquals(2, dao.observeCallCount("g1").first())
    }

    @Test
    fun `a call after a removal is the newest and its number can come back`() = withDatabase { db ->
        val dao = db.playDao()
        listOf(7, 52, 18).forEach { dao.recordCall("g1", it, emptyList()) }
        dao.removeCall("g1", 52, add = emptyList(), remove = emptyList())

        dao.recordCall("g1", 33, emptyList())
        dao.recordCall("g1", 52, emptyList())

        assertEquals(listOf(7, 18, 33, 52), dao.observeCalls("g1").first().map { it.number })
    }

    @Test
    fun `removeCall deletes the wins the call won`() = withDatabase { db ->
        val dao = db.playDao()
        dao.recordCall("g1", 7, listOf(win("a", "single_line", 7)))
        dao.recordCall("g1", 52, listOf(win("a", "x", 52)))

        dao.removeCall("g1", 7, add = emptyList(), remove = emptyList())

        assertEquals(listOf(win("a", "x", 52)), dao.observeWins("g1").first())
    }

    // Spec 010 AC-6, AC-7
    @Test
    fun `removeCall applies win changes with the call in one transaction`() = withDatabase { db ->
        val dao = db.playDao()
        dao.recordCall("g1", 7, listOf(win("a", "single_line", 7)))
        dao.recordCall("g1", 52, listOf(win("a", "x", 52)))
        dao.recordCall("g1", 18, emptyList())

        dao.removeCall("g1", 7, add = listOf(win("b", "single_line", 18)), remove = listOf(win("a", "x", 52)))

        assertEquals(listOf(win("b", "single_line", 18)), dao.observeWins("g1").first())
    }

    @Test
    fun `removeCall can re-add a win with the key of one the call cascades away`() = withDatabase { db ->
        val dao = db.playDao()
        dao.recordCall("g1", 7, listOf(win("a", "single_line", 7)))
        dao.recordCall("g1", 52, emptyList())

        dao.removeCall("g1", 7, add = listOf(win("a", "single_line", 52)), remove = listOf(win("a", "single_line", 7)))

        assertEquals(listOf(win("a", "single_line", 52)), dao.observeWins("g1").first())
    }

    @Test
    fun `removeCall can replace a win with one of the same card and pattern at another call`() = withDatabase { db ->
        val dao = db.playDao()
        dao.recordCall("g1", 7, emptyList())
        dao.recordCall("g1", 52, listOf(win("a", "single_line", 52)))
        dao.recordCall("g1", 18, emptyList())

        dao.removeCall("g1", 7, add = listOf(win("a", "single_line", 18)), remove = listOf(win("a", "single_line", 52)))

        assertEquals(listOf(win("a", "single_line", 18)), dao.observeWins("g1").first())
    }

    @Test
    fun `removeCall stores nothing on failure`() = withDatabase { db ->
        val dao = db.playDao()
        dao.recordCall("g1", 7, listOf(win("a", "single_line", 7)))
        dao.recordCall("g1", 52, emptyList())
        val before = dao.loadPlay("g1")

        // A win for a Card that doesn't exist breaks a foreign key, so the whole transaction rolls back.
        assertFails { dao.removeCall("g1", 7, add = listOf(win("missing", "x", 52)), remove = emptyList()) }

        assertEquals(before, dao.loadPlay("g1"))
    }

    @Test
    fun `removeCall of a number not called changes nothing`() = withDatabase { db ->
        val dao = db.playDao()
        dao.recordCall("g1", 7, emptyList())

        assertFalse(dao.removeCall("g1", 52, add = emptyList(), remove = emptyList()))
        assertFalse(dao.removeCall("g2", 7, add = emptyList(), remove = emptyList()))

        assertEquals(listOf(7), dao.observeCalls("g1").first().map { it.number })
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

    // Spec 004 AC-19
    // Spec 010 AC-20
    @Test
    fun `a removed call stays removed after reopening the database file`() = runTest {
        val name = "play-remove-reopen-test.db"
        val first = fileDatabaseBuilder(name, deleteFirst = true).build(Dispatchers.Default)
        try {
            seed(first)
            listOf(7, 52, 18).forEach { first.playDao().recordCall("g1", it, emptyList()) }
            first.playDao().removeCall("g1", 52, add = emptyList(), remove = emptyList())
        } finally {
            first.close()
        }

        val second = fileDatabaseBuilder(name, deleteFirst = false).build(Dispatchers.Default)
        try {
            assertEquals(listOf(7, 18), second.playDao().observeCalls("g1").first().map { it.number })
        } finally {
            second.close()
        }
    }

    @Test
    fun `a finished game reads back the same after reopening the database file`() = runTest {
        val name = "finished-reopen-test.db"
        val first = fileDatabaseBuilder(name, deleteFirst = true).build(Dispatchers.Default)
        val before = try {
            seed(first)
            first.playDao().setActivePatterns("g1", listOf("x"), emptyList())
            first.playDao().recordCall("g1", 7, listOf(win("a", "x", 7)))
            first.playDao().finishGame("g1", atEpochMs = 1_000)
            first.playDao().loadPlay("g1")
        } finally {
            first.close()
        }

        val second = fileDatabaseBuilder(name, deleteFirst = false).build(Dispatchers.Default)
        try {
            assertEquals(before, second.playDao().loadPlay("g1"))
            val finished = second.gameDao().observeFinished().first()
            assertEquals(listOf("g1" to 1), finished.map { it.game.id to it.winCount })
            assertEquals(1_000, finished.single().game.finishedAtEpochMs)
        } finally {
            second.close()
        }
    }

    @Test
    fun `load play reads cards calls patterns and wins together`() = withDatabase { db ->
        val dao = db.playDao()
        dao.setActivePatterns("g1", listOf("x"), emptyList())
        dao.recordCall("g1", 7, listOf(win("a", "x", 7)))
        dao.recordCall("g2", 9, emptyList())

        val rows = dao.loadPlay("g1")

        assertEquals(listOf("a", "b"), rows.cards.map { it.id })
        assertEquals(listOf(CallEntity("g1", 7, seq = 1)), rows.calls)
        assertEquals(listOf("x"), rows.activePatternIds)
        assertEquals(listOf(win("a", "x", 7)), rows.wins)
        assertFalse(rows.isFinished)
    }

    @Test
    fun `finish game stores the finish time`() = withDatabase { db ->
        val dao = db.playDao()
        dao.recordCall("g1", 7, emptyList())

        assertTrue(dao.finishGame("g1", atEpochMs = 1_000))

        assertEquals(1_000, db.gameDao().getById("g1")?.finishedAtEpochMs)
        assertTrue(dao.loadPlay("g1").isFinished)
        assertTrue(dao.observeIsFinished("g1").first())
        assertFalse(dao.observeIsFinished("g2").first())
        assertNull(db.gameDao().getById("g2")?.finishedAtEpochMs)
    }

    @Test
    fun `finish game twice finishes once`() = withDatabase { db ->
        val dao = db.playDao()
        dao.recordCall("g1", 7, emptyList())

        assertTrue(dao.finishGame("g1", atEpochMs = 1_000))
        assertFalse(dao.finishGame("g1", atEpochMs = 2_000))

        assertEquals(1_000, db.gameDao().getById("g1")?.finishedAtEpochMs)
    }

    @Test
    fun `finish game needs a call`() = withDatabase { db ->
        assertFalse(db.playDao().finishGame("g1", atEpochMs = 1_000))
        assertFalse(db.playDao().finishGame("missing", atEpochMs = 1_000))

        assertNull(db.gameDao().getById("g1")?.finishedAtEpochMs)
    }

    @Test
    fun `finish keeps cards calls patterns and wins`() = withDatabase { db ->
        val dao = db.playDao()
        dao.setActivePatterns("g1", listOf("x"), emptyList())
        dao.recordCall("g1", 7, listOf(win("a", "x", 7)))
        val before = dao.loadPlay("g1")

        dao.finishGame("g1", atEpochMs = 1_000)

        assertEquals(before.copy(isFinished = true), dao.loadPlay("g1"))
    }

    @Test
    fun `play writes are refused once finished`() = withDatabase { db ->
        val dao = db.playDao()
        dao.setActivePatterns("g1", listOf("x"), emptyList())
        dao.recordCall("g1", 7, emptyList())
        dao.finishGame("g1", atEpochMs = 1_000)
        val finished = dao.loadPlay("g1")

        assertFailsWith<GameFinishedException> { dao.recordCall("g1", 52, emptyList()) }
        assertFailsWith<GameFinishedException> { dao.undoLastCall("g1") }
        assertFailsWith<GameFinishedException> { dao.removeCall("g1", 7, add = emptyList(), remove = emptyList()) }
        assertFailsWith<GameFinishedException> { dao.setActivePatterns("g1", listOf("blackout"), emptyList()) }
        assertFailsWith<GameFinishedException> { dao.applyWinChanges(add = listOf(win("a", "x", 7)), remove = emptyList()) }

        assertEquals(finished, dao.loadPlay("g1"))
        dao.recordCall("g2", 52, emptyList())
    }

    @Test
    fun `play changes emit when the game is finished`() = withDatabase { db ->
        db.playDao().recordCall("g1", 7, emptyList())
        coroutineScope {
            val dao = db.playDao()
            val first = CompletableDeferred<Unit>()
            val emissions = async(Dispatchers.Default) {
                dao.observePlayChanges("g1").onEach { first.complete(Unit) }.take(2).toList()
            }
            first.await()

            dao.finishGame("g1", atEpochMs = 1_000)

            assertEquals(2, emissions.await().size)
        }
    }

    @Test
    fun `play changes emit for a card edit that keeps every count`() = withDatabase { db ->
        coroutineScope { assertEmitsOnCardEdit(db) }
    }

    private suspend fun CoroutineScope.assertEmitsOnCardEdit(db: BingleDatabase) {
        val dao = db.playDao()
        val first = CompletableDeferred<Unit>()
        val emissions = async(Dispatchers.Default) {
            dao.observePlayChanges("g1").onEach { first.complete(Unit) }.take(2).toList()
        }
        first.await()

        db.cardDao().upsert(CardEntity(id = "a", gameId = "g1", label = "edited", cells = cells, createdAtEpochMs = 0))

        assertEquals(2, emissions.await().size)
    }

    @Test
    fun `finish copies the custom patterns the game refers to`() = withDatabase { db ->
        val patterns = db.patternDao()
        patterns.save(CustomPatternEntity("active", "Active one", "0,4", createdAtEpochMs = 1))
        patterns.save(CustomPatternEntity("won", "Won one", "0,1", createdAtEpochMs = 1))
        patterns.save(CustomPatternEntity("unused", "Unused", "2,3", createdAtEpochMs = 1))
        val dao = db.playDao()
        dao.recordCall("g1", 14, emptyList())
        dao.setActivePatterns("g1", listOf("won", "x"), listOf(win("a", "won", 14)))
        dao.setActivePatterns("g1", listOf("active", "x"), emptyList())

        assertTrue(dao.finishGame("g1", atEpochMs = 9))

        assertEquals(
            listOf(
                FinishedGamePatternEntity("g1", "active", "Active one", "0,4"),
                FinishedGamePatternEntity("g1", "won", "Won one", "0,1"),
            ),
            dao.loadFinishedPatterns("g1"),
        )
        assertTrue(dao.loadFinishedPatterns("g2").isEmpty())
    }

    @Test
    fun `a later edit or delete leaves the copy`() = withDatabase { db ->
        val patterns = db.patternDao()
        patterns.save(CustomPatternEntity("p", "Stamp", "0,1,5,6", createdAtEpochMs = 1))
        val dao = db.playDao()
        dao.recordCall("g1", 14, emptyList())
        dao.setActivePatterns("g1", listOf("p"), emptyList())
        dao.finishGame("g1", atEpochMs = 9)

        patterns.save(CustomPatternEntity("p", "Big stamp", "0,1,2,5,6,7", createdAtEpochMs = 1))
        patterns.delete("p", atEpochMs = 10)

        assertEquals(listOf(FinishedGamePatternEntity("g1", "p", "Stamp", "0,1,5,6")), dao.loadFinishedPatterns("g1"))
    }

    @Test
    fun `finish copies a pattern deleted while the game was played`() = withDatabase { db ->
        val patterns = db.patternDao()
        patterns.save(CustomPatternEntity("p", "Stamp", "0,1,5,6", createdAtEpochMs = 1))
        val dao = db.playDao()
        dao.recordCall("g1", 14, emptyList())
        dao.setActivePatterns("g1", listOf("p"), listOf(win("a", "p", 14)))
        patterns.delete("p", atEpochMs = 5)

        dao.finishGame("g1", atEpochMs = 9)

        assertEquals(listOf(FinishedGamePatternEntity("g1", "p", "Stamp", "0,1,5,6")), dao.loadFinishedPatterns("g1"))
    }
}
