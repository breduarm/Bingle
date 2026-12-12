package com.beam.bingle.core.database

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.Query
import kotlinx.coroutines.flow.Flow

@Dao
public interface GameDao {
    @Query("SELECT * FROM games WHERE finishedAtEpochMs IS NULL ORDER BY date DESC, createdAtEpochMs DESC")
    public fun observeActive(): Flow<List<GameEntity>>

    @Query("SELECT * FROM games WHERE id = :id")
    public fun observeById(id: String): Flow<GameEntity?>

    @Insert
    public suspend fun insert(game: GameEntity)
}
