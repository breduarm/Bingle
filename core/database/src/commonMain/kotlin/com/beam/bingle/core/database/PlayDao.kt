package com.beam.bingle.core.database

import androidx.room.Dao
import androidx.room.Delete
import androidx.room.Insert
import androidx.room.Query
import androidx.room.Transaction
import kotlinx.coroutines.flow.Flow

/**
 * Calls, active Patterns and wins of a Game (spec 003). Every write that changes more than one row is one
 * transaction. The single-row helpers are `internal`, so other modules can only write through the
 * transactions and can't break their invariants (e.g. a Call's `seq`).
 */
@Dao
public abstract class PlayDao {
    /** In the order called. */
    @Query("SELECT * FROM calls WHERE gameId = :gameId ORDER BY seq ASC")
    public abstract fun observeCalls(gameId: String): Flow<List<CallEntity>>

    @Query("SELECT COUNT(*) FROM calls WHERE gameId = :gameId")
    public abstract fun observeCallCount(gameId: String): Flow<Int>

    @Query("SELECT patternId FROM active_patterns WHERE gameId = :gameId ORDER BY patternId ASC")
    public abstract fun observeActivePatternIds(gameId: String): Flow<List<String>>

    @Query("SELECT * FROM wins WHERE gameId = :gameId ORDER BY cardId ASC, patternId ASC")
    public abstract fun observeWins(gameId: String): Flow<List<WinEntity>>

    /**
     * Records [number] as the next Call, with the wins it produced. Fails, storing nothing, if it was
     * already called or a win already exists: the caller only emits wins for a (Card, Pattern) not yet won.
     */
    @Transaction
    public open suspend fun recordCall(gameId: String, number: Int, wins: List<WinEntity>) {
        insertCall(CallEntity(gameId = gameId, number = number, seq = (lastSeq(gameId) ?: 0) + 1))
        insertWins(wins)
    }

    /** Deletes the last Call, and with it (cascade) the wins it produced. Returns its number, or null if none. */
    @Transaction
    public open suspend fun undoLastCall(gameId: String): Int? {
        val last = lastCall(gameId) ?: return null
        deleteCall(last)
        return last.number
    }

    /** Replaces the active Patterns, and stores the wins that activating them produced (AC-29). [newWins] must not exist yet. */
    @Transaction
    public open suspend fun setActivePatterns(gameId: String, patternIds: List<String>, newWins: List<WinEntity>) {
        clearActivePatterns(gameId)
        insertActivePatterns(patternIds.map { ActivePatternEntity(gameId, it) })
        insertWins(newWins)
    }

    /** Adds and removes wins after a Card or Pattern change (AC-31, AC-32). */
    @Transaction
    public open suspend fun applyWinChanges(add: List<WinEntity>, remove: List<WinEntity>) {
        deleteWins(remove)
        insertWins(add)
    }

    @Query("SELECT MAX(seq) FROM calls WHERE gameId = :gameId")
    internal abstract suspend fun lastSeq(gameId: String): Int?

    @Query("SELECT * FROM calls WHERE gameId = :gameId ORDER BY seq DESC LIMIT 1")
    internal abstract suspend fun lastCall(gameId: String): CallEntity?

    @Insert
    internal abstract suspend fun insertCall(call: CallEntity)

    @Delete
    internal abstract suspend fun deleteCall(call: CallEntity)

    @Query("DELETE FROM active_patterns WHERE gameId = :gameId")
    internal abstract suspend fun clearActivePatterns(gameId: String)

    @Insert
    internal abstract suspend fun insertActivePatterns(patterns: List<ActivePatternEntity>)

    @Insert
    internal abstract suspend fun insertWins(wins: List<WinEntity>)

    @Delete
    internal abstract suspend fun deleteWins(wins: List<WinEntity>)
}
