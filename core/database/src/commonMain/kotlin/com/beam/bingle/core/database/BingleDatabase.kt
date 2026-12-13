package com.beam.bingle.core.database

import androidx.room.AutoMigration
import androidx.room.ConstructedBy
import androidx.room.Database
import androidx.room.RoomDatabase
import androidx.room.RoomDatabaseConstructor
import kotlin.coroutines.CoroutineContext

/**
 * Version history (schemas in `core/database/schemas/`):
 * - 1: `games` (spec 001)
 * - 2: adds `cards` (spec 002). Auto-migration: `games` is untouched.
 */
@Database(
    entities = [GameEntity::class, CardEntity::class],
    version = 2,
    autoMigrations = [AutoMigration(from = 1, to = 2)],
)
@ConstructedBy(BingleDatabaseConstructor::class)
public abstract class BingleDatabase : RoomDatabase() {
    public abstract fun gameDao(): GameDao

    public abstract fun cardDao(): CardDao

    public companion object {
        public const val FILE_NAME: String = "bingle.db"
    }
}

// Room's compiler generates the actual implementations.
@Suppress("KotlinNoActualForExpect")
public expect object BingleDatabaseConstructor : RoomDatabaseConstructor<BingleDatabase> {
    override fun initialize(): BingleDatabase
}

/** Finishes a platform builder: queries run on [queryContext] (the injected IO dispatcher). */
public fun RoomDatabase.Builder<BingleDatabase>.build(queryContext: CoroutineContext): BingleDatabase =
    setQueryCoroutineContext(queryContext).build()
