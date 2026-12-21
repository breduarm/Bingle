package com.beam.bingle.core.database

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertFalse
import kotlin.test.assertNotNull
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

    // Spec 014: lucky Patterns.

    private fun lucky(id: String, name: String, cells: String = "0,1") = pattern(id, name, cells).copy(isLucky = true)

    @Test
    fun `a lucky and a regular pattern may share a name`() = withDatabase { db ->
        val dao = db.patternDao()
        dao.save(pattern("r", "X"))
        dao.save(lucky("l", "x"))

        assertEquals(setOf("r", "l"), dao.observeLive().first().map { it.id }.toSet())
    }

    @Test
    fun `two lucky patterns can't share a name or a shape`() = withDatabase { db ->
        val dao = db.patternDao()
        dao.save(lucky("a", "Pair"))

        assertFailsWith<PatternNameTakenException> { dao.save(lucky("b", "PAIR", cells = "2,3")) }
        assertFailsWith<LuckyShapeTakenException> { dao.save(lucky("c", "Other")) }
        dao.save(pattern("r", "Regular", cells = "0,1"))
        assertEquals(setOf("a", "r"), dao.observeLive().first().map { it.id }.toSet())
    }

    @Test
    fun `an edit keeps the kind`() = withDatabase { db ->
        val dao = db.patternDao()
        dao.save(lucky("a", "Pair"))
        dao.save(pattern("a", "Renamed", cells = "0,1"))

        assertTrue(dao.getLive("a")!!.isLucky)
    }

    @Test
    fun `save lucky card stores the card the new pattern and the activation together`() = withDatabase { db ->
        game(db, "g", patterns = listOf("blackout"))
        val card = CardEntity("lc", "g", null, cells = "14,16,F,F,F,F,F,F,F,F,F,F,F,F,F,F,F,F,F,F,F,F,F,F,F", 2, isLucky = true)

        db.patternDao().saveLuckyCard(card, newPattern = lucky("p", "Pair"), activate = "p")

        assertEquals(card, db.cardDao().getById("lc"))
        assertTrue(db.patternDao().getLive("p")!!.isLucky)
        assertEquals(setOf("blackout", "p"), db.playDao().observeActivePatternIds("g").first().toSet())
    }

    @Test
    fun `save lucky card stores nothing when its new pattern is refused`() = withDatabase { db ->
        game(db, "g", patterns = emptyList())
        db.patternDao().save(lucky("taken", "Pair"))
        val card = CardEntity("lc", "g", null, cells = "14,16,F,F,F,F,F,F,F,F,F,F,F,F,F,F,F,F,F,F,F,F,F,F,F", 2, isLucky = true)

        assertFailsWith<PatternNameTakenException> {
            db.patternDao().saveLuckyCard(card, newPattern = lucky("p", "pair", cells = "0,2"), activate = "p")
        }

        assertNull(db.cardDao().getById("lc"))
        assertNull(db.patternDao().getLive("p"))
        assertEquals(emptyList(), db.playDao().observeActivePatternIds("g").first())
    }

    @Test
    fun `save lucky card without a new pattern or activation stores only the card`() = withDatabase { db ->
        game(db, "g", patterns = listOf("blackout"))
        val card = CardEntity("lc", "g", null, cells = "14,16,F,F,F,F,F,F,F,F,F,F,F,F,F,F,F,F,F,F,F,F,F,F,F", 2, isLucky = true)

        db.patternDao().saveLuckyCard(card, newPattern = null, activate = null)

        assertEquals(card, db.cardDao().getById("lc"))
        assertEquals(listOf("blackout"), db.playDao().observeActivePatternIds("g").first())
    }

    // Spec 006 AC-35, AC-40: Save all stores every Card, new lucky Pattern and activation together, or nothing.
    @Test
    fun `save import stores every card new lucky pattern and activation together`() = withDatabase { db ->
        game(db, "g", patterns = listOf("blackout"))
        val regular = CardEntity("r1", "g", "0158077", cells = "?,16,31,46,61,3,17,32,47,62,11,18,F,48,63,1,19,33,49,64,7,20,34,50,65", 2)
        val luckyCard = CardEntity("l1", "g", null, cells = "14,16,F,F,F,F,F,F,F,F,F,F,F,F,F,F,F,F,F,F,F,F,F,F,F", 3, isLucky = true)

        db.patternDao().saveImport("g", listOf(regular, luckyCard), newPatterns = listOf(lucky("p", "Pair")), activate = listOf("p"))

        assertEquals(regular, db.cardDao().getById("r1"))
        assertEquals(luckyCard, db.cardDao().getById("l1"))
        assertTrue(assertNotNull(db.patternDao().getLive("p")).isLucky)
        assertEquals(setOf("blackout", "p"), db.playDao().observeActivePatternIds("g").first().toSet())
    }

    @Test
    fun `save import stores nothing when a new pattern is refused`() = withDatabase { db ->
        game(db, "g", patterns = emptyList())
        db.patternDao().save(lucky("taken", "Pair"))
        val regular = CardEntity("r1", "g", null, cells = "14,16,31,46,61,3,17,32,47,62,11,18,F,48,63,1,19,33,49,64,7,20,34,50,65", 2)

        assertFailsWith<PatternNameTakenException> {
            db.patternDao().saveImport("g", listOf(regular), newPatterns = listOf(lucky("p", "pair", cells = "0,2")), activate = listOf("p"))
        }

        assertNull(db.cardDao().getById("r1"))
        assertNull(db.patternDao().getLive("p"))
        assertEquals(emptyList(), db.playDao().observeActivePatternIds("g").first())
    }

    @Test
    fun `save import refuses a card of another game`() = withDatabase { db ->
        game(db, "g", patterns = emptyList())
        val other = CardEntity("r1", "h", null, cells = "14,16,31,46,61,3,17,32,47,62,11,18,F,48,63,1,19,33,49,64,7,20,34,50,65", 2)

        assertFailsWith<IllegalArgumentException> { db.patternDao().saveImport("g", listOf(other), emptyList(), emptyList()) }
    }

    @Test
    fun `finishing a game copies a lucky pattern as lucky`() = withDatabase { db ->
        db.patternDao().save(lucky("p", "Pair"))
        game(db, "g", patterns = listOf("p"), finished = true)

        assertEquals(listOf(true), db.playDao().loadFinishedPatterns("g").map { it.isLucky })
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
