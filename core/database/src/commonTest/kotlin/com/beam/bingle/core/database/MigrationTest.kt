package com.beam.bingle.core.database

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

/**
 * On the Android host this runs on Robolectric's framework SQLite; the iOS run uses the bundled driver
 * that production uses on both platforms.
 */
class MigrationTest : DatabaseTest() {
    @Test
    fun `1 to 2 keeps games and adds cards`() = runTest {
        val name = "migration-1-2-test.db"
        writeDatabase(name, VERSION_1_SQL)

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

    @Test
    fun `2 to 3 keeps games and cards and adds play tables`() = runTest {
        val name = "migration-2-3-test.db"
        writeDatabase(name, VERSION_2_SQL)

        // Room migrates on open and fails if the result doesn't match schema 3 exactly.
        val db = fileDatabaseBuilder(name, deleteFirst = false).build(Dispatchers.Default)
        try {
            assertEquals("Friday", db.gameDao().observeById("game-1").first()?.nickname)
            assertEquals(listOf("card-1"), db.cardDao().observeByGame("game-1").first().map { it.id })
            assertEquals("Sheet 2", db.cardDao().getById("card-1")?.label)

            val dao = db.playDao()
            dao.setActivePatterns("game-1", listOf("blackout"), newWins = emptyList())
            dao.recordCall("game-1", 14, wins = listOf(WinEntity("game-1", "card-1", "blackout", 14)))
            assertEquals(listOf(CallEntity("game-1", 14, seq = 1)), dao.observeCalls("game-1").first())
            assertEquals(listOf("blackout"), dao.observeActivePatternIds("game-1").first())
            assertEquals(1, dao.observeWins("game-1").first().size)
        } finally {
            db.close()
        }
    }

    @Test
    fun `3 to 4 keeps games cards calls and wins and adds pattern tables`() = runTest {
        val name = "migration-3-4-test.db"
        writeDatabase(name, VERSION_3_SQL)

        // Room migrates on open and fails if the result doesn't match schema 4 exactly.
        val db = fileDatabaseBuilder(name, deleteFirst = false).build(Dispatchers.Default)
        try {
            assertEquals("Friday", db.gameDao().observeById("game-1").first()?.nickname)
            assertEquals("Sheet 2", db.cardDao().getById("card-1")?.label)
            val play = db.playDao().loadPlay("game-1")
            assertEquals(listOf(CallEntity("game-1", 14, seq = 1)), play.calls)
            assertEquals(listOf("blackout"), play.activePatternIds)
            assertEquals(listOf(WinEntity("game-1", "card-1", "blackout", 14)), play.wins)

            val pattern = CustomPatternEntity(id = "p1", name = "Letter T", cells = "0,1,2,3,4,7,12,17,22", createdAtEpochMs = 3)
            db.patternDao().save(pattern)
            assertEquals(listOf(pattern), db.patternDao().observeLive().first())
        } finally {
            db.close()
        }
    }

    @Test
    fun `4 to 5 removes the old lucky numbers cards and their wins and keeps everything else`() = runTest {
        val name = "migration-4-5-test.db"
        writeDatabase(name, VERSION_4_SQL)

        // Room migrates on open and fails if the result doesn't match schema 5 exactly.
        val db = fileDatabaseBuilder(name, deleteFirst = false).build(Dispatchers.Default)
        try {
            val game1 = db.cardDao().observeByGame("game-1").first()
            assertEquals(listOf("std", "full", "draft", "blank"), game1.map { it.id })
            assertTrue(game1.none { it.isLucky })
            assertEquals(emptyList(), db.cardDao().observeByGame("game-2").first())

            val play = db.playDao().loadPlay("game-1")
            assertEquals(listOf(WinEntity("game-1", "std", "p1", 14)), play.wins)
            assertEquals(listOf(14, 70), play.calls.map { it.number })
            assertEquals(listOf("p1"), play.activePatternIds)
            assertEquals(emptyList(), db.playDao().loadPlay("game-2").wins)

            assertEquals(false, db.patternDao().getLive("p1")?.isLucky)
            assertEquals(listOf(false), db.playDao().loadFinishedPatterns("game-2").map { it.isLucky })
            assertEquals("Friday", db.gameDao().observeById("game-1").first()?.nickname)
        } finally {
            db.close()
        }
    }
}
