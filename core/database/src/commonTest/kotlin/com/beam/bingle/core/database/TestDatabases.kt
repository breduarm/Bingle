package com.beam.bingle.core.database

import androidx.room.RoomDatabase

/** Base class for database tests; on the Android host it runs under Robolectric. */
expect abstract class DatabaseTest()

expect fun inMemoryDatabaseBuilder(): RoomDatabase.Builder<BingleDatabase>

/** A file-backed database at a test-only path; [deleteFirst] removes any file left from an earlier run. */
expect fun fileDatabaseBuilder(name: String, deleteFirst: Boolean): RoomDatabase.Builder<BingleDatabase>
