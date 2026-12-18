package com.beam.bingle.core.database

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull

class GameDaoTest : DatabaseTest() {
    private fun game(id: String, date: String, createdAt: Long, finishedAt: Long? = null) =
        GameEntity(id = id, nickname = "Game $id", date = date, createdAtEpochMs = createdAt, finishedAtEpochMs = finishedAt)

    /** Runs [block] against a fresh in-memory database and always closes it, even when an assertion fails. */
    private fun withDatabase(block: suspend (GameDao) -> Unit) = runTest {
        val db = inMemoryDatabaseBuilder().build(Dispatchers.Default)
        try {
            block(db.gameDao())
        } finally {
            db.close()
        }
    }

    @Test
    fun `orders active games by date desc then createdAt desc`() = withDatabase { dao ->
        dao.insert(game("old", date = "2026-11-30", createdAt = 500))
        dao.insert(game("today-first", date = "2026-12-12", createdAt = 100))
        dao.insert(game("future", date = "2027-01-05", createdAt = 50))
        dao.insert(game("today-second", date = "2026-12-12", createdAt = 200))

        val ids = dao.observeActive().first().map { it.id }

        assertEquals(listOf("future", "today-second", "today-first", "old"), ids)
    }

    @Test
    fun `excludes finished games from active list`() = withDatabase { dao ->
        dao.insert(game("active", date = "2026-12-12", createdAt = 1))
        dao.insert(game("finished", date = "2026-12-12", createdAt = 2, finishedAt = 3))

        assertEquals(listOf("active"), dao.observeActive().first().map { it.id })
    }

    @Test
    fun `observes a game by id and null when missing`() = withDatabase { dao ->
        val saved = game("a", date = "2026-12-12", createdAt = 1)
        dao.insert(saved)

        assertEquals(saved, dao.observeById("a").first())
        assertNull(dao.observeById("missing").first())
    }

    @Test
    fun `finished games are ordered by finish time with win counts`() = runTest {
        val db = inMemoryDatabaseBuilder().build(Dispatchers.Default)
        try {
            val dao = db.gameDao()
            dao.insert(game("active", date = "2026-12-14", createdAt = 1))
            dao.insert(game("early", date = "2026-12-14", createdAt = 2, finishedAt = 100))
            dao.insert(game("late", date = "2026-11-01", createdAt = 3))
            dao.insert(game("tie-old", date = "2026-12-14", createdAt = 4, finishedAt = 200))
            dao.insert(game("tie-new", date = "2026-12-14", createdAt = 5, finishedAt = 200))
            val cells = "14,16,31,46,61,3,17,32,47,62,11,18,F,48,63,1,19,33,49,64,7,20,34,50,65"
            db.cardDao().upsert(CardEntity(id = "c1", gameId = "late", label = null, cells = cells, createdAtEpochMs = 0))
            db.cardDao().upsert(CardEntity(id = "c2", gameId = "late", label = null, cells = cells, createdAtEpochMs = 1))
            db.playDao().recordCall("late", 7, emptyList())
            db.playDao().recordCall(
                "late",
                52,
                listOf(WinEntity("late", "c1", "x", 52), WinEntity("late", "c2", "x", 52)),
            )
            // Played while active, then finished: a finished Game refuses Calls.
            db.playDao().finishGame("late", atEpochMs = 300)

            val rows = dao.observeFinished().first()

            assertEquals(listOf("late", "tie-new", "tie-old", "early"), rows.map { it.game.id })
            assertEquals(listOf(2, 0, 0, 0), rows.map { it.winCount })
            // Finishing moved "late" out of the active list (AC-4).
            assertEquals(listOf("active"), dao.observeActive().first().map { it.id })
        } finally {
            db.close()
        }
    }

    @Test
    fun `games without a finish time stay active`() = withDatabase { dao ->
        dao.insert(game("a", date = "2026-12-12", createdAt = 1))

        assertEquals(listOf("a"), dao.observeActive().first().map { it.id })
        assertEquals(emptyList(), dao.observeFinished().first())
    }

    @Test
    fun `gets a game by id and null when missing`() = withDatabase { dao ->
        val saved = game("a", date = "2026-12-12", createdAt = 1, finishedAt = 9)
        dao.insert(saved)

        assertEquals(saved, dao.getById("a"))
        assertNull(dao.getById("missing"))
    }

    @Test
    fun `games survive closing and reopening the database file`() = runTest {
        val name = "game-dao-reopen-test.db"
        val saved = game("kept", date = "2026-12-12", createdAt = 1)
        val first = fileDatabaseBuilder(name, deleteFirst = true).build(Dispatchers.Default)
        try {
            first.gameDao().insert(saved)
        } finally {
            first.close()
        }

        val reopened = fileDatabaseBuilder(name, deleteFirst = false).build(Dispatchers.Default)
        try {
            assertEquals(listOf(saved), reopened.gameDao().observeActive().first())
        } finally {
            reopened.close()
        }
    }

    // Spec 008 AC-3, AC-4a
    @Test
    fun `update changes only the nickname and date`() = withDatabase { dao ->
        dao.insert(game("a", date = "2026-12-12", createdAt = 1, finishedAt = 9))
        dao.insert(game("b", date = "2026-12-12", createdAt = 2))

        val changed = dao.update("a", nickname = "Renamed", date = "2026-11-30")

        assertEquals(1, changed)
        assertEquals(
            GameEntity(id = "a", nickname = "Renamed", date = "2026-11-30", createdAtEpochMs = 1, finishedAtEpochMs = 9),
            dao.getById("a"),
        )
        assertEquals("Game b", dao.getById("b")?.nickname)
    }

    @Test
    fun `update of a missing game changes nothing`() = withDatabase { dao ->
        assertEquals(0, dao.update("missing", nickname = "X", date = "2026-12-12"))
    }

    @Test
    fun `active games follow an edited date`() = withDatabase { dao ->
        dao.insert(game("a", date = "2026-12-01", createdAt = 1))
        dao.insert(game("b", date = "2026-12-10", createdAt = 2))

        dao.update("a", nickname = "Game a", date = "2026-12-20")

        assertEquals(listOf("a", "b"), dao.observeActive().first().map { it.id })
    }

    // Spec 009 AC-7, AC-8, AC-10
    @Test
    fun `delete removes the game and everything in it and nothing else`() = runTest {
        val db = inMemoryDatabaseBuilder().build(Dispatchers.Default)
        try {
            val dao = db.gameDao()
            val play = db.playDao()
            val cells = "14,16,31,46,61,3,17,32,47,62,11,18,F,48,63,1,19,33,49,64,7,20,34,50,65"
            dao.insert(game("gone", date = "2026-12-14", createdAt = 1))
            dao.insert(game("kept", date = "2026-12-14", createdAt = 2))
            db.patternDao().save(CustomPatternEntity(id = "p", name = "Corners", cells = "0,4,20,24", createdAtEpochMs = 0))
            listOf("c1" to "gone", "draft" to "gone", "k1" to "kept").forEach { (id, gameId) ->
                db.cardDao().upsert(CardEntity(id = id, gameId = gameId, label = null, cells = cells, createdAtEpochMs = 0))
            }
            listOf("gone", "kept").forEach { gameId ->
                play.setActivePatterns(gameId, listOf("p"), emptyList())
                play.recordCall(gameId, 7, emptyList())
            }
            play.recordCall("gone", 52, listOf(WinEntity("gone", "c1", "p", 52)))
            play.recordCall("kept", 52, listOf(WinEntity("kept", "k1", "p", 52)))
            play.finishGame("gone", atEpochMs = 100) // so it has finished Pattern copies too

            assertEquals(1, dao.delete("gone"))

            assertNull(dao.getById("gone"))
            val goneRows = play.loadPlay("gone")
            assertEquals(emptyList(), goneRows.cards)
            assertEquals(emptyList(), goneRows.calls)
            assertEquals(emptyList(), goneRows.activePatternIds)
            assertEquals(emptyList(), goneRows.wins)
            assertEquals(emptyList(), play.loadFinishedPatterns("gone"))
            val keptRows = play.loadPlay("kept")
            assertEquals(listOf("k1"), keptRows.cards.map { it.id })
            assertEquals(listOf(7, 52), keptRows.calls.map { it.number })
            assertEquals(listOf("p"), keptRows.activePatternIds)
            assertEquals(1, keptRows.wins.size)
            assertEquals(listOf("p"), db.patternDao().observeLive().first().map { it.id })
        } finally {
            db.close()
        }
    }

    @Test
    fun `delete of a missing game changes nothing`() = withDatabase { dao ->
        dao.insert(game("a", date = "2026-12-14", createdAt = 1))

        assertEquals(0, dao.delete("missing"))
        assertEquals(listOf("a"), dao.observeActive().first().map { it.id })
    }

    // Spec 009 AC-5
    @Test
    fun `contents count cards with drafts and calls`() = runTest {
        val db = inMemoryDatabaseBuilder().build(Dispatchers.Default)
        try {
            val dao = db.gameDao()
            dao.insert(game("a", date = "2026-12-14", createdAt = 1))
            dao.insert(game("b", date = "2026-12-14", createdAt = 2))
            assertEquals(GameContentsRow(cardCount = 0, callCount = 0), dao.observeContents("a").first())

            val cells = "14,16,31,46,61,3,17,32,47,62,11,18,F,48,63,1,19,33,49,64,7,20,34,50,65"
            val draft = cells.replace("14,", ",") // an empty Cell: stored, but a Draft
            db.cardDao().upsert(CardEntity(id = "c", gameId = "a", label = null, cells = cells, createdAtEpochMs = 0))
            db.cardDao().upsert(CardEntity(id = "d", gameId = "a", label = null, cells = draft, createdAtEpochMs = 1))
            db.cardDao().upsert(CardEntity(id = "other", gameId = "b", label = null, cells = cells, createdAtEpochMs = 2))
            db.playDao().recordCall("a", 7, emptyList())

            assertEquals(GameContentsRow(cardCount = 2, callCount = 1), dao.observeContents("a").first())
            assertEquals(GameContentsRow(cardCount = 0, callCount = 0), dao.observeContents("missing").first())
        } finally {
            db.close()
        }
    }

    // Spec 009 AC-11, AC-12
    @Test
    fun `counts active and finished games`() = withDatabase { dao ->
        assertEquals(GameCountsRow(active = 0, finished = 0), dao.observeCounts().first())

        dao.insert(game("a", date = "2026-12-14", createdAt = 1))
        dao.insert(game("b", date = "2026-12-14", createdAt = 2))
        dao.insert(game("f", date = "2026-12-14", createdAt = 3, finishedAt = 9))

        assertEquals(GameCountsRow(active = 2, finished = 1), dao.observeCounts().first())
    }

    // Spec 009 AC-15
    @Test
    fun `deleteAll removes every game with everything in it and keeps custom patterns`() = runTest {
        val db = inMemoryDatabaseBuilder().build(Dispatchers.Default)
        try {
            val dao = db.gameDao()
            val play = db.playDao()
            val cells = "14,16,31,46,61,3,17,32,47,62,11,18,F,48,63,1,19,33,49,64,7,20,34,50,65"
            dao.insert(game("active", date = "2026-12-14", createdAt = 1))
            dao.insert(game("done", date = "2026-12-14", createdAt = 2))
            db.patternDao().save(CustomPatternEntity(id = "p", name = "Corners", cells = "0,4,20,24", createdAtEpochMs = 0))
            listOf("c1" to "active", "c2" to "done").forEach { (id, gameId) ->
                db.cardDao().upsert(CardEntity(id = id, gameId = gameId, label = null, cells = cells, createdAtEpochMs = 0))
            }
            listOf("active", "done").forEach { gameId ->
                play.setActivePatterns(gameId, listOf("p"), emptyList())
                play.recordCall(gameId, 7, emptyList())
            }
            play.recordCall("done", 52, listOf(WinEntity("done", "c2", "p", 52)))
            play.finishGame("done", atEpochMs = 100)

            assertEquals(2, dao.deleteAll())

            assertEquals(GameCountsRow(active = 0, finished = 0), dao.observeCounts().first())
            listOf("active", "done").forEach { gameId ->
                val rows = play.loadPlay(gameId)
                assertEquals(emptyList(), rows.cards)
                assertEquals(emptyList(), rows.calls)
                assertEquals(emptyList(), rows.activePatternIds)
                assertEquals(emptyList(), rows.wins)
                assertEquals(emptyList(), play.loadFinishedPatterns(gameId))
            }
            assertEquals(listOf("p"), db.patternDao().observeLive().first().map { it.id })
        } finally {
            db.close()
        }
    }

    // Spec 012 AC-15, AC-16
    @Test
    fun `active games carry their card and active pattern counts in list order`() = runTest {
        val db = inMemoryDatabaseBuilder().build(Dispatchers.Default)
        try {
            val dao = db.gameDao()
            dao.insert(game("empty", date = "2026-12-12", createdAt = 1))
            dao.insert(game("draft", date = "2026-12-13", createdAt = 2))
            dao.insert(game("ready", date = "2026-12-14", createdAt = 3))
            dao.insert(game("finished", date = "2026-12-15", createdAt = 4, finishedAt = 5))

            val cells = "14,16,31,46,61,3,17,32,47,62,11,18,F,48,63,1,19,33,49,64,7,20,34,50,65"
            val draft = cells.replace("14,", ",") // an empty Cell: stored, but a Draft
            db.cardDao().upsert(CardEntity(id = "c1", gameId = "draft", label = null, cells = draft, createdAtEpochMs = 0))
            db.cardDao().upsert(CardEntity(id = "c2", gameId = "ready", label = null, cells = cells, createdAtEpochMs = 1))
            db.cardDao().upsert(CardEntity(id = "c3", gameId = "ready", label = null, cells = cells, createdAtEpochMs = 2, isLucky = true))
            db.playDao().setActivePatterns("ready", listOf("p1", "p2"), emptyList())

            val rows = dao.observeActiveWithSetup().first()

            assertEquals(listOf("ready", "draft", "empty"), rows.map { it.game.id })
            assertEquals(listOf(2 to 2, 1 to 0, 0 to 0), rows.map { it.cardCount to it.activePatternCount })
            assertEquals(listOf(1, 0, 0), rows.map { it.luckyCardCount }) // spec 014 AC-33
        } finally {
            db.close()
        }
    }
}
