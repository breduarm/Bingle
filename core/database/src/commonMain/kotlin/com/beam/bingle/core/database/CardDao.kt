package com.beam.bingle.core.database

import androidx.room.Dao
import androidx.room.Query
import androidx.room.Upsert
import kotlinx.coroutines.flow.Flow

@Dao
public interface CardDao {
    /** Oldest first; `id` breaks a tie between Cards saved in the same millisecond. */
    @Query("SELECT * FROM cards WHERE gameId = :gameId ORDER BY createdAtEpochMs ASC, id ASC")
    public fun observeByGame(gameId: String): Flow<List<CardEntity>>

    @Query("SELECT * FROM cards WHERE id = :id")
    public suspend fun getById(id: String): CardEntity?

    /** Inserts a new Card, or replaces the Card with the same id. */
    @Upsert
    public suspend fun upsert(card: CardEntity)

    @Query("DELETE FROM cards WHERE id = :id")
    public suspend fun delete(id: String)
}
