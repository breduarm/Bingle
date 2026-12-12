package com.beam.bingle.core.database

import androidx.room.ConstructedBy
import androidx.room.Database
import androidx.room.RoomDatabase
import androidx.room.RoomDatabaseConstructor
import kotlin.coroutines.CoroutineContext

@Database(entities = [GameEntity::class], version = 1)
@ConstructedBy(BingleDatabaseConstructor::class)
public abstract class BingleDatabase : RoomDatabase() {
    public abstract fun gameDao(): GameDao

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
