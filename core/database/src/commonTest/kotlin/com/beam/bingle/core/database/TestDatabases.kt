package com.beam.bingle.core.database

import androidx.room.RoomDatabase

/** Base class for database tests; on the Android host it runs under Robolectric. */
expect abstract class DatabaseTest()

expect fun inMemoryDatabaseBuilder(): RoomDatabase.Builder<BingleDatabase>

/** A file-backed database at a test-only path; [deleteFirst] removes any file left from an earlier run. */
expect fun fileDatabaseBuilder(name: String, deleteFirst: Boolean): RoomDatabase.Builder<BingleDatabase>

/**
 * Writes a real database file from [statements] (one of the frozen `VERSION_n_SQL` lists below) at the
 * same path [fileDatabaseBuilder] uses for [name], replacing any earlier file. Opening it with Room then
 * runs the real migration.
 */
expect fun writeDatabase(name: String, statements: List<String>)

/**
 * A version-1 database (spec 001's schema, exactly as in `schemas/…/1.json`) holding one game, `game-1`.
 * Frozen: never edit it to match a later schema.
 */
internal val VERSION_1_SQL: List<String> = listOf(
    "CREATE TABLE IF NOT EXISTS `games` (`id` TEXT NOT NULL, `nickname` TEXT NOT NULL, `date` TEXT NOT NULL, " +
        "`createdAtEpochMs` INTEGER NOT NULL, `finishedAtEpochMs` INTEGER, PRIMARY KEY(`id`))",
    "CREATE TABLE IF NOT EXISTS room_master_table (id INTEGER PRIMARY KEY,identity_hash TEXT)",
    "INSERT OR REPLACE INTO room_master_table (id,identity_hash) VALUES(42, '73f6a220c0cf53bcddb180c829aed0aa')",
    "INSERT INTO games (id, nickname, date, createdAtEpochMs, finishedAtEpochMs) VALUES ('game-1', 'Friday', '2026-12-12', 1, NULL)",
    "PRAGMA user_version = 1",
)

/**
 * A version-2 database (spec 002's schema, exactly as in `schemas/…/2.json`) holding `game-1` with one
 * card, `card-1`. Frozen: never edit it to match a later schema.
 */
internal val VERSION_2_SQL: List<String> = listOf(
    "CREATE TABLE IF NOT EXISTS `games` (`id` TEXT NOT NULL, `nickname` TEXT NOT NULL, `date` TEXT NOT NULL, " +
        "`createdAtEpochMs` INTEGER NOT NULL, `finishedAtEpochMs` INTEGER, PRIMARY KEY(`id`))",
    "CREATE TABLE IF NOT EXISTS `cards` (`id` TEXT NOT NULL, `gameId` TEXT NOT NULL, `label` TEXT, `cells` TEXT NOT NULL, " +
        "`createdAtEpochMs` INTEGER NOT NULL, PRIMARY KEY(`id`), " +
        "FOREIGN KEY(`gameId`) REFERENCES `games`(`id`) ON UPDATE NO ACTION ON DELETE CASCADE )",
    "CREATE INDEX IF NOT EXISTS `index_cards_gameId` ON `cards` (`gameId`)",
    "CREATE TABLE IF NOT EXISTS room_master_table (id INTEGER PRIMARY KEY,identity_hash TEXT)",
    "INSERT OR REPLACE INTO room_master_table (id,identity_hash) VALUES(42, '4173c61a8d6aed76bdf58214f2b8c209')",
    "INSERT INTO games (id, nickname, date, createdAtEpochMs, finishedAtEpochMs) VALUES ('game-1', 'Friday', '2026-12-12', 1, NULL)",
    "INSERT INTO cards (id, gameId, label, cells, createdAtEpochMs) " +
        "VALUES ('card-1', 'game-1', 'Sheet 2', '14,16,31,46,61,3,17,32,47,62,11,18,F,48,63,1,19,33,49,64,7,20,34,50,65', 2)",
    "PRAGMA user_version = 2",
)
