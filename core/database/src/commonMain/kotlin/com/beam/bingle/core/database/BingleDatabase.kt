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
 * - 3: adds `calls`, `active_patterns` and `wins` (spec 003). Auto-migration: `games` and `cards` are untouched.
 * - 4: adds `custom_patterns` and `finished_game_patterns` (spec 005). Auto-migration: no existing table changes.
 * - 5: adds `isLucky` to `cards`, `custom_patterns` and `finished_game_patterns` (spec 014). Manual: [MIGRATION_4_5]
 *   also removes the Cards the old layout rule made lucky numbers.
 */
@Database(
    entities = [
        GameEntity::class, CardEntity::class, CallEntity::class, ActivePatternEntity::class, WinEntity::class,
        CustomPatternEntity::class, FinishedGamePatternEntity::class,
    ],
    version = 5,
    autoMigrations = [AutoMigration(from = 1, to = 2), AutoMigration(from = 2, to = 3), AutoMigration(from = 3, to = 4)],
)
@ConstructedBy(BingleDatabaseConstructor::class)
public abstract class BingleDatabase : RoomDatabase() {
    public abstract fun gameDao(): GameDao

    public abstract fun cardDao(): CardDao

    public abstract fun playDao(): PlayDao

    public abstract fun patternDao(): PatternDao

    public companion object {
        public const val FILE_NAME: String = "bingle.db"
    }
}

// Room's compiler generates the actual implementations.
@Suppress("KotlinNoActualForExpect")
public expect object BingleDatabaseConstructor : RoomDatabaseConstructor<BingleDatabase> {
    override fun initialize(): BingleDatabase
}

/** Finishes a platform builder: adds the manual migrations, and queries run on [queryContext] (the injected IO dispatcher). */
public fun RoomDatabase.Builder<BingleDatabase>.build(queryContext: CoroutineContext): BingleDatabase =
    addMigrations(*MANUAL_MIGRATIONS).setQueryCoroutineContext(queryContext).build()
