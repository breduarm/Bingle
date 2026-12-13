package com.beam.bingle.core.database

import androidx.room.RoomDatabase

/** Base class for database tests; on the Android host it runs under Robolectric. */
expect abstract class DatabaseTest()

expect fun inMemoryDatabaseBuilder(): RoomDatabase.Builder<BingleDatabase>

/** A file-backed database at a test-only path; [deleteFirst] removes any file left from an earlier run. */
expect fun fileDatabaseBuilder(name: String, deleteFirst: Boolean): RoomDatabase.Builder<BingleDatabase>

/**
 * Writes a real version-1 database file (spec 001's schema, exactly as in `schemas/…/1.json`) holding one
 * game, `game-1`, at the same path [fileDatabaseBuilder] uses for [name]. Opening it with Room then runs
 * the real migration.
 */
expect fun writeVersion1Database(name: String)

/** The statements that make a version-1 database. Frozen: never edit them to match a later schema. */
internal val VERSION_1_SQL: List<String> = listOf(
    "CREATE TABLE IF NOT EXISTS `games` (`id` TEXT NOT NULL, `nickname` TEXT NOT NULL, `date` TEXT NOT NULL, " +
        "`createdAtEpochMs` INTEGER NOT NULL, `finishedAtEpochMs` INTEGER, PRIMARY KEY(`id`))",
    "CREATE TABLE IF NOT EXISTS room_master_table (id INTEGER PRIMARY KEY,identity_hash TEXT)",
    "INSERT OR REPLACE INTO room_master_table (id,identity_hash) VALUES(42, '73f6a220c0cf53bcddb180c829aed0aa')",
    "INSERT INTO games (id, nickname, date, createdAtEpochMs, finishedAtEpochMs) VALUES ('game-1', 'Friday', '2026-12-12', 1, NULL)",
    "PRAGMA user_version = 1",
)
