package com.beam.bingle.core.database

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertFalse
import kotlin.test.assertNull
import kotlin.test.assertTrue
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest

class PatternDaoTest : DatabaseTest() {
    private val cells = "14,16,31,46,61,3,17,32,47,62,11,18,F,48,63,1,19,33,49,64,7,20,34,50,65"

    private fun withDatabase(block: suspend (BingleDatabase) -> Unit) = runTest {
        val db = inMemoryDatabaseBuilder().build(Dispatchers.Default)
        try {
            block(db)
        } finally {
            db.close()
        }
    }

    private fun pattern(id: String, name: String, cells: String = "0,4,20,24") = CustomPatternEntity(id, name, cells, createdAtEpochMs = 1)

    /** A Game with one Card and one Call, [patterns] active, finished when [finished]. */
    private suspend fun game(db: BingleDatabase, id: String, patterns: List<String>, wins: List<String> = emptyList(), finished: Boolean = false) {
        db.gameDao().insert(GameEntity(id = id, nickname = id, date = "2026-12-14", createdAtEpochMs = 0))
        db.cardDao().upsert(CardEntity(id = "$id-card", gameId = id, label = null, cells = cells, createdAtEpochMs = 0))
        db.playDao().recordCall(id, 14, emptyList())
        db.playDao().setActivePatterns(id, patterns, wins.map { WinEntity(id, "$id-card", it, 14) })
        if (finished) assertTrue(db.playDao().finishGame(id, atEpochMs = 9))
    }

    @Test
    fun `save inserts then updates`() = withDatabase { db ->
        val dao = db.patternDao()
        dao.save(pattern("p1", "Corners"))
        dao.save(pattern("p1", "Big corners", cells = "0,1,3,4,20,21,23,24"))

        assertEquals(listOf(pattern("p1", "Big corners", cells = "0,1,3,4,20,21,23,24")), dao.observeLive().first())
        assertEquals("Big corners", dao.getLive("p1")?.name)
    }

    @Test
    fun `save refuses a live name ignoring case`() = withDatabase { db ->
        val dao = db.patternDao()
        dao.save(pattern("p1", "Letter T"))

        assertFailsWith<PatternNameTakenException> { dao.save(pattern("p2", " letter t ")) }
        assertEquals(listOf("p1"), dao.observeLive().first().map { it.id })
    }

    @Test
    fun `a pattern can keep its own name in another case`() = withDatabase { db ->
        val dao = db.patternDao()
        dao.save(pattern("p1", "letter t"))
        dao.save(pattern("p1", "Letter T"))

        assertEquals("Letter T", dao.getLive("p1")?.name)
    }

    @Test
    fun `a deleted pattern's name can be reused`() = withDatabase { db ->
        val dao = db.patternDao()
        dao.save(pattern("p1", "Letter T"))
        assertTrue(dao.delete("p1", atEpochMs = 2))

        dao.save(pattern("p2", "Letter T"))
        assertEquals(listOf("p2"), dao.observeLive().first().map { it.id })
        assertNull(dao.getLive("p1"))
    }

    @Test
    fun `a deleted pattern can't be saved again`() = withDatabase { db ->
        val dao = db.patternDao()
        dao.save(pattern("p1", "Letter T"))
        dao.delete("p1", atEpochMs = 2)

        assertFailsWith<PatternDeletedException> { dao.save(pattern("p1", "Letter T")) }
        assertNull(dao.getLive("p1"))
    }

    @Test
    fun `a deleted pattern is reported as deleted even when its name is now taken`() = withDatabase { db ->
        val dao = db.patternDao()
        dao.save(pattern("p1", "Letter T"))
        dao.delete("p1", atEpochMs = 2)
        dao.save(pattern("p2", "Letter T"))

        assertFailsWith<PatternDeletedException> { dao.save(pattern("p1", "Letter T")) }
    }

    @Test
    fun `an edit keeps the creation time`() = withDatabase { db ->
        val dao = db.patternDao()
        dao.save(CustomPatternEntity("p1", "Corners", "0,4", createdAtEpochMs = 1))

        dao.save(CustomPatternEntity("p1", "Big corners", "0,1,3,4", createdAtEpochMs = 99))

        assertEquals(1, dao.getLive("p1")?.createdAtEpochMs)
    }

    @Test
    fun `count active games using a pattern ignores finished games`() = withDatabase { db ->
        val dao = db.patternDao()
        dao.save(pattern("p1", "Corners"))
        game(db, "g1", listOf("p1", "x"))
        game(db, "g2", listOf("p1"))
        game(db, "g3", listOf("p1"), finished = true)
        game(db, "g4", listOf("x"))

        assertEquals(2, dao.countActiveGamesUsing("p1"))
    }

    @Test
    fun `delete removes it from unfinished games only and keeps wins`() = withDatabase { db ->
        val dao = db.patternDao()
        dao.save(pattern("p1", "Corners"))
        game(db, "active", listOf("p1", "x"), wins = listOf("p1"))
        game(db, "done", listOf("p1"), wins = listOf("p1"), finished = true)

        assertTrue(dao.delete("p1", atEpochMs = 2))

        val active = db.playDao().loadPlay("active")
        assertEquals(listOf("x"), active.activePatternIds)
        assertEquals(listOf("p1"), active.wins.map { it.patternId })
        val done = db.playDao().loadPlay("done")
        assertEquals(listOf("p1"), done.activePatternIds)
        assertEquals(listOf("p1"), done.wins.map { it.patternId })
        assertTrue(dao.observeLive().first().isEmpty())
    }

    @Test
    fun `delete twice deletes once`() = withDatabase { db ->
        val dao = db.patternDao()
        dao.save(pattern("p1", "Corners"))

        assertTrue(dao.delete("p1", atEpochMs = 2))
        assertFalse(dao.delete("p1", atEpochMs = 3))
        assertFalse(dao.delete("missing", atEpochMs = 3))
    }

    @Test
    fun `patterns read back after reopening the database file`() = runTest {
        val name = "pattern-dao-reopen-test.db"
        val first = fileDatabaseBuilder(name, deleteFirst = true).build(Dispatchers.Default)
        try {
            first.patternDao().save(pattern("p1", "Letter T", cells = "0,1,2,3,4,7,12,17,22"))
            first.patternDao().save(pattern("p2", "Gone"))
            first.patternDao().delete("p2", atEpochMs = 2)
        } finally {
            first.close()
        }

        val second = fileDatabaseBuilder(name, deleteFirst = false).build(Dispatchers.Default)
        try {
            assertEquals(listOf(pattern("p1", "Letter T", cells = "0,1,2,3,4,7,12,17,22")), second.patternDao().observeLive().first())
        } finally {
            second.close()
        }
    }
}
