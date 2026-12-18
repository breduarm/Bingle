package com.beam.bingle.core.database

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.Query
import kotlinx.coroutines.flow.Flow

@Dao
public interface GameDao {
    @Query("SELECT * FROM games WHERE finishedAtEpochMs IS NULL ORDER BY date DESC, createdAtEpochMs DESC")
    public fun observeActive(): Flow<List<GameEntity>>

    /**
     * Active Games in [observeActive]'s order, each with its Card counts (Drafts included; all, and lucky ones) and its
     * active-Pattern count (spec 012, spec 014 AC-33).
     */
    @Query(
        "SELECT g.*, (SELECT COUNT(*) FROM cards c WHERE c.gameId = g.id) AS cardCount, " +
            "(SELECT COUNT(*) FROM cards c WHERE c.gameId = g.id AND c.isLucky = 1) AS luckyCardCount, " +
            "(SELECT COUNT(*) FROM active_patterns p WHERE p.gameId = g.id) AS activePatternCount FROM games g " +
            "WHERE g.finishedAtEpochMs IS NULL ORDER BY g.date DESC, g.createdAtEpochMs DESC",
    )
    public fun observeActiveWithSetup(): Flow<List<ActiveGameSetupRow>>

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

    /** What the Game [id] holds (spec 009 AC-5). Zero counts for a Game with nothing, or no such Game. */
    @Query(
        "SELECT (SELECT COUNT(*) FROM cards WHERE gameId = :id) AS cardCount, " +
            "(SELECT COUNT(*) FROM calls WHERE gameId = :id) AS callCount",
    )
    public fun observeContents(id: String): Flow<GameContentsRow>

    /**
     * Deletes a Game, active or finished (spec 009). Every table under a Game cascades on it, so its Cards, Calls,
     * active Patterns, wins and finished Pattern copies go in the same statement, or nothing does.
     * Custom Patterns are not under a Game and stay. @return rows deleted: 0 when there is no such Game.
     */
    @Query("DELETE FROM games WHERE id = :id")
    public suspend fun delete(id: String): Int

    /** How many Games are active and how many finished (spec 009 AC-11). */
    @Query(
        "SELECT COUNT(CASE WHEN finishedAtEpochMs IS NULL THEN 1 END) AS active, " +
            "COUNT(finishedAtEpochMs) AS finished FROM games",
    )
    public fun observeCounts(): Flow<GameCountsRow>

    /**
     * Deletes every Game, active and finished, with everything in each (spec 009 AC-15): one statement, so all go or
     * none do (AC-17). Custom Patterns are not under a Game and stay. @return Games deleted.
     */
    @Query("DELETE FROM games")
    public suspend fun deleteAll(): Int
}
