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

    @Query("SELECT * FROM games WHERE id = :id")
    public suspend fun getById(id: String): GameEntity?

    /** Finished Games (spec 004), most recently finished first, each with its number of wins. */
    @Query(
        "SELECT g.*, (SELECT COUNT(*) FROM wins w WHERE w.gameId = g.id) AS winCount FROM games g " +
            "WHERE g.finishedAtEpochMs IS NOT NULL ORDER BY g.finishedAtEpochMs DESC, g.createdAtEpochMs DESC",
    )
    public fun observeFinished(): Flow<List<FinishedGameRow>>

    @Insert
    public suspend fun insert(game: GameEntity)

    /** Edits a Game's nickname and ISO [date] (spec 008), finished or not. @return rows changed: 0 when there is no such Game. */
    @Query("UPDATE games SET nickname = :nickname, date = :date WHERE id = :id")
    public suspend fun update(id: String, nickname: String, date: String): Int
}
