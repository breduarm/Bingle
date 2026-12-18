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

/**
 * A version-3 database (spec 003's schema, exactly as in `schemas/…/3.json`) holding `game-1` with `card-1`,
 * a Call of 14, Blackout active and one win. Frozen: never edit it to match a later schema.
 */
internal val VERSION_3_SQL: List<String> = listOf(
    "CREATE TABLE IF NOT EXISTS `games` (`id` TEXT NOT NULL, `nickname` TEXT NOT NULL, `date` TEXT NOT NULL, " +
        "`createdAtEpochMs` INTEGER NOT NULL, `finishedAtEpochMs` INTEGER, PRIMARY KEY(`id`))",
    "CREATE TABLE IF NOT EXISTS `cards` (`id` TEXT NOT NULL, `gameId` TEXT NOT NULL, `label` TEXT, `cells` TEXT NOT NULL, " +
        "`createdAtEpochMs` INTEGER NOT NULL, PRIMARY KEY(`id`), " +
        "FOREIGN KEY(`gameId`) REFERENCES `games`(`id`) ON UPDATE NO ACTION ON DELETE CASCADE )",
    "CREATE INDEX IF NOT EXISTS `index_cards_gameId` ON `cards` (`gameId`)",
    "CREATE TABLE IF NOT EXISTS `calls` (`gameId` TEXT NOT NULL, `number` INTEGER NOT NULL, `seq` INTEGER NOT NULL, " +
        "PRIMARY KEY(`gameId`, `number`), FOREIGN KEY(`gameId`) REFERENCES `games`(`id`) ON UPDATE NO ACTION ON DELETE CASCADE )",
    "CREATE UNIQUE INDEX IF NOT EXISTS `index_calls_gameId_seq` ON `calls` (`gameId`, `seq`)",
    "CREATE TABLE IF NOT EXISTS `active_patterns` (`gameId` TEXT NOT NULL, `patternId` TEXT NOT NULL, " +
        "PRIMARY KEY(`gameId`, `patternId`), FOREIGN KEY(`gameId`) REFERENCES `games`(`id`) ON UPDATE NO ACTION ON DELETE CASCADE )",
    "CREATE TABLE IF NOT EXISTS `wins` (`gameId` TEXT NOT NULL, `cardId` TEXT NOT NULL, `patternId` TEXT NOT NULL, " +
        "`callNumber` INTEGER NOT NULL, PRIMARY KEY(`cardId`, `patternId`), " +
        "FOREIGN KEY(`cardId`) REFERENCES `cards`(`id`) ON UPDATE NO ACTION ON DELETE CASCADE , " +
        "FOREIGN KEY(`gameId`, `callNumber`) REFERENCES `calls`(`gameId`, `number`) ON UPDATE NO ACTION ON DELETE CASCADE )",
    "CREATE INDEX IF NOT EXISTS `index_wins_gameId_callNumber` ON `wins` (`gameId`, `callNumber`)",
    "CREATE TABLE IF NOT EXISTS room_master_table (id INTEGER PRIMARY KEY,identity_hash TEXT)",
    "INSERT OR REPLACE INTO room_master_table (id,identity_hash) VALUES(42, 'e5168f74c007e3b086a783af0f0a78a8')",
    "INSERT INTO games (id, nickname, date, createdAtEpochMs, finishedAtEpochMs) VALUES ('game-1', 'Friday', '2026-12-12', 1, NULL)",
    "INSERT INTO cards (id, gameId, label, cells, createdAtEpochMs) " +
        "VALUES ('card-1', 'game-1', 'Sheet 2', '14,16,31,46,61,3,17,32,47,62,11,18,F,48,63,1,19,33,49,64,7,20,34,50,65', 2)",
    "INSERT INTO calls (gameId, number, seq) VALUES ('game-1', 14, 1)",
    "INSERT INTO active_patterns (gameId, patternId) VALUES ('game-1', 'blackout')",
    "INSERT INTO wins (gameId, cardId, patternId, callNumber) VALUES ('game-1', 'card-1', 'blackout', 14)",
    "PRAGMA user_version = 3",
)

/**
 * A version-4 database (spec 005's schema, exactly as in `schemas/…/4.json`) for the 4 → 5 migration (spec 014 AC-34).
 * Active `game-1` holds a standard Card `std`, a full 25-number Card `full`, an old lucky numbers Card `lucky`, a
 * flagged Draft `draft` and a Draft with only empty Cells `blank`; Calls 14 and 70, wins for `std` and `lucky`, and a
 * custom Pattern. Finished `game-2` holds an old lucky Card `lucky-2` with a win. Frozen: never edit it to match a
 * later schema.
 */
internal val VERSION_4_SQL: List<String> = listOf(
    "CREATE TABLE IF NOT EXISTS `games` (`id` TEXT NOT NULL, `nickname` TEXT NOT NULL, `date` TEXT NOT NULL, " +
        "`createdAtEpochMs` INTEGER NOT NULL, `finishedAtEpochMs` INTEGER, PRIMARY KEY(`id`))",
    "CREATE TABLE IF NOT EXISTS `cards` (`id` TEXT NOT NULL, `gameId` TEXT NOT NULL, `label` TEXT, `cells` TEXT NOT NULL, " +
        "`createdAtEpochMs` INTEGER NOT NULL, PRIMARY KEY(`id`), " +
        "FOREIGN KEY(`gameId`) REFERENCES `games`(`id`) ON UPDATE NO ACTION ON DELETE CASCADE )",
    "CREATE INDEX IF NOT EXISTS `index_cards_gameId` ON `cards` (`gameId`)",
    "CREATE TABLE IF NOT EXISTS `calls` (`gameId` TEXT NOT NULL, `number` INTEGER NOT NULL, `seq` INTEGER NOT NULL, " +
        "PRIMARY KEY(`gameId`, `number`), FOREIGN KEY(`gameId`) REFERENCES `games`(`id`) ON UPDATE NO ACTION ON DELETE CASCADE )",
    "CREATE UNIQUE INDEX IF NOT EXISTS `index_calls_gameId_seq` ON `calls` (`gameId`, `seq`)",
    "CREATE TABLE IF NOT EXISTS `active_patterns` (`gameId` TEXT NOT NULL, `patternId` TEXT NOT NULL, " +
        "PRIMARY KEY(`gameId`, `patternId`), FOREIGN KEY(`gameId`) REFERENCES `games`(`id`) ON UPDATE NO ACTION ON DELETE CASCADE )",
    "CREATE TABLE IF NOT EXISTS `wins` (`gameId` TEXT NOT NULL, `cardId` TEXT NOT NULL, `patternId` TEXT NOT NULL, " +
        "`callNumber` INTEGER NOT NULL, PRIMARY KEY(`cardId`, `patternId`), " +
        "FOREIGN KEY(`cardId`) REFERENCES `cards`(`id`) ON UPDATE NO ACTION ON DELETE CASCADE , " +
        "FOREIGN KEY(`gameId`, `callNumber`) REFERENCES `calls`(`gameId`, `number`) ON UPDATE NO ACTION ON DELETE CASCADE )",
    "CREATE INDEX IF NOT EXISTS `index_wins_gameId_callNumber` ON `wins` (`gameId`, `callNumber`)",
    "CREATE TABLE IF NOT EXISTS `custom_patterns` (`id` TEXT NOT NULL, `name` TEXT NOT NULL, `cells` TEXT NOT NULL, " +
        "`createdAtEpochMs` INTEGER NOT NULL, `deletedAtEpochMs` INTEGER, PRIMARY KEY(`id`))",
    "CREATE TABLE IF NOT EXISTS `finished_game_patterns` (`gameId` TEXT NOT NULL, `patternId` TEXT NOT NULL, " +
        "`name` TEXT NOT NULL, `cells` TEXT NOT NULL, PRIMARY KEY(`gameId`, `patternId`), " +
        "FOREIGN KEY(`gameId`) REFERENCES `games`(`id`) ON UPDATE NO ACTION ON DELETE CASCADE )",
    "CREATE TABLE IF NOT EXISTS room_master_table (id INTEGER PRIMARY KEY,identity_hash TEXT)",
    "INSERT OR REPLACE INTO room_master_table (id,identity_hash) VALUES(42, '805c11723c8d1a2d23da04c89cba1278')",
    "INSERT INTO games (id, nickname, date, createdAtEpochMs, finishedAtEpochMs) VALUES ('game-1', 'Friday', '2026-12-12', 1, NULL)",
    "INSERT INTO games (id, nickname, date, createdAtEpochMs, finishedAtEpochMs) VALUES ('game-2', 'Old', '2026-12-10', 1, 5)",
    "INSERT INTO cards (id, gameId, label, cells, createdAtEpochMs) " +
        "VALUES ('std', 'game-1', 'Sheet 2', '14,16,31,46,61,3,17,32,47,62,11,18,F,48,63,1,19,33,49,64,7,20,34,50,65', 2)",
    "INSERT INTO cards (id, gameId, label, cells, createdAtEpochMs) " +
        "VALUES ('full', 'game-1', NULL, '14,16,31,46,61,3,17,32,47,62,11,18,35,48,63,1,19,33,49,64,7,20,34,50,65', 3)",
    "INSERT INTO cards (id, gameId, label, cells, createdAtEpochMs) " +
        "VALUES ('lucky', 'game-1', NULL, 'F,F,F,F,F,F,F,F,F,F,F,F,F,F,F,F,F,F,F,F,F,F,F,F,70', 4)",
    "INSERT INTO cards (id, gameId, label, cells, createdAtEpochMs) " +
        "VALUES ('draft', 'game-1', NULL, '99,F,F,F,F,F,F,F,F,F,F,F,F,F,F,F,F,F,F,F,F,F,F,F,70', 5)",
    "INSERT INTO cards (id, gameId, label, cells, createdAtEpochMs) VALUES ('blank', 'game-1', NULL, ',,,,,,,,,,,,F,,,,,,,,,,,,', 6)",
    "INSERT INTO cards (id, gameId, label, cells, createdAtEpochMs) " +
        "VALUES ('lucky-2', 'game-2', NULL, 'F,F,F,F,F,F,F,F,F,F,F,F,F,F,F,F,F,F,F,F,F,F,F,F,70', 7)",
    "INSERT INTO calls (gameId, number, seq) VALUES ('game-1', 14, 1)",
    "INSERT INTO calls (gameId, number, seq) VALUES ('game-1', 70, 2)",
    "INSERT INTO calls (gameId, number, seq) VALUES ('game-2', 70, 1)",
    "INSERT INTO active_patterns (gameId, patternId) VALUES ('game-1', 'p1')",
    "INSERT INTO wins (gameId, cardId, patternId, callNumber) VALUES ('game-1', 'std', 'p1', 14)",
    "INSERT INTO wins (gameId, cardId, patternId, callNumber) VALUES ('game-1', 'lucky', 'single', 70)",
    "INSERT INTO wins (gameId, cardId, patternId, callNumber) VALUES ('game-2', 'lucky-2', 'single', 70)",
    "INSERT INTO custom_patterns (id, name, cells, createdAtEpochMs, deletedAtEpochMs) VALUES ('p1', 'Corner', '0', 1, NULL)",
    "INSERT INTO finished_game_patterns (gameId, patternId, name, cells) VALUES ('game-2', 'p1', 'Corner', '0')",
    "PRAGMA user_version = 4",
)
