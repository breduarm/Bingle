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
}
