package com.beam.bingle.core.database

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFails
import kotlin.test.assertNull

class CardDaoTest : DatabaseTest() {
    private val cells = "14,16,31,46,61,3,17,32,47,62,11,18,F,48,63,1,19,33,49,64,7,20,34,50,65"

    private fun card(id: String, gameId: String = "g1", createdAt: Long, label: String? = null) =
        CardEntity(id = id, gameId = gameId, label = label, cells = cells, createdAtEpochMs = createdAt)

    private fun withDatabase(block: suspend (BingleDatabase) -> Unit) = runTest {
        val db = inMemoryDatabaseBuilder().build(Dispatchers.Default)
        try {
            listOf("g1", "g2").forEach {
                db.gameDao().insert(GameEntity(id = it, nickname = it, date = "2026-12-13", createdAtEpochMs = 0))
            }
            block(db)
        } finally {
            db.close()
        }
    }

    @Test
    fun `lists a game's cards oldest first and no other game's`() = withDatabase { db ->
        val dao = db.cardDao()
        dao.upsert(card("second", createdAt = 200))
        dao.upsert(card("other-game", gameId = "g2", createdAt = 50))
        dao.upsert(card("first", createdAt = 100))
        dao.upsert(card("tie-b", createdAt = 300))
        dao.upsert(card("tie-a", createdAt = 300))

        assertEquals(listOf("first", "second", "tie-a", "tie-b"), dao.observeByGame("g1").first().map { it.id })
    }

    @Test
    fun `lists 36 cards`() = withDatabase { db ->
        repeat(36) { db.cardDao().upsert(card("c$it", createdAt = it.toLong())) }

        assertEquals(36, db.cardDao().observeByGame("g1").first().size)
    }

    @Test
    fun `upsert replaces the card with the same id`() = withDatabase { db ->
        val dao = db.cardDao()
        dao.upsert(card("a", createdAt = 1))
        val edited = card("a", createdAt = 1, label = "Sheet 2").copy(cells = cells.replace("14,", "15,"))

        dao.upsert(edited)

        assertEquals(listOf(edited), dao.observeByGame("g1").first())
    }

    @Test
    fun `gets a card by id and null when missing`() = withDatabase { db ->
        db.cardDao().upsert(card("a", createdAt = 1))

        assertEquals("a", db.cardDao().getById("a")?.id)
        assertNull(db.cardDao().getById("missing"))
    }

    @Test
    fun `delete removes only that card`() = withDatabase { db ->
        val dao = db.cardDao()
        dao.upsert(card("a", createdAt = 1))
        dao.upsert(card("b", createdAt = 2))

        dao.delete("a")

        assertEquals(listOf("b"), dao.observeByGame("g1").first().map { it.id })
    }

    @Test
    fun `a card needs an existing game`() = withDatabase { db ->
        assertFails { db.cardDao().upsert(card("orphan", gameId = "missing", createdAt = 1)) }
    }

    @Test
    fun `cards survive closing and reopening the database file`() = runTest {
        val name = "card-dao-reopen-test.db"
        val saved = card("kept", createdAt = 1, label = "Lucky")
        val first = fileDatabaseBuilder(name, deleteFirst = true).build(Dispatchers.Default)
        try {
            first.gameDao().insert(GameEntity(id = "g1", nickname = "g1", date = "2026-12-13", createdAtEpochMs = 0))
            first.cardDao().upsert(saved)
        } finally {
            first.close()
        }

        val second = fileDatabaseBuilder(name, deleteFirst = false).build(Dispatchers.Default)
        try {
            assertEquals(listOf(saved), second.cardDao().observeByGame("g1").first())
        } finally {
            second.close()
        }
    }
}
