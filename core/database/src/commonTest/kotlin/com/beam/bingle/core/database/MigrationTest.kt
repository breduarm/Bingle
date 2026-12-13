package com.beam.bingle.core.database

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import kotlin.test.Test
import kotlin.test.assertEquals

/**
 * On the Android host this runs on Robolectric's framework SQLite; the iOS run uses the bundled driver
 * that production uses on both platforms.
 */
class MigrationTest : DatabaseTest() {
    @Test
    fun `1 to 2 keeps games and adds cards`() = runTest {
        val name = "migration-1-2-test.db"
        writeVersion1Database(name)

        // Room migrates on open and fails if the result doesn't match schema 2 exactly.
        val db = fileDatabaseBuilder(name, deleteFirst = false).build(Dispatchers.Default)
        try {
            assertEquals("Friday", db.gameDao().observeById("game-1").first()?.nickname)

            val card = CardEntity(id = "card-1", gameId = "game-1", label = null, cells = ",".repeat(24), createdAtEpochMs = 2)
            db.cardDao().upsert(card)
            assertEquals(listOf(card), db.cardDao().observeByGame("game-1").first())
        } finally {
            db.close()
        }
    }
}
