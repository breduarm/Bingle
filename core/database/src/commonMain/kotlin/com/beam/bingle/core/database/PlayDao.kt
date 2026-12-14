package com.beam.bingle.core.database

import androidx.room.Dao
import androidx.room.Delete
import androidx.room.Insert
import androidx.room.Query
import androidx.room.Transaction
import kotlinx.coroutines.flow.Flow

/**
 * Calls, active Patterns and wins of a Game (spec 003). Every write that changes more than one row is one
 * transaction. The single-row helpers are `protected`: only the DAO itself (and a test subclass) can
 * call them, so callers write through the transactions and can't break their invariants (e.g. a Call's
 * `seq`).
 */
@Dao
public abstract class PlayDao {
    /**
     * Emits whenever the Game's Cards, Calls, active Patterns or wins change; the value itself means
     * nothing. Pair it with [loadPlay], so every snapshot is read in one transaction and a Call is never
     * seen without its wins.
     */
    @Query(
        "SELECT (SELECT COUNT(*) FROM cards WHERE gameId = :gameId) + (SELECT COUNT(*) FROM calls WHERE gameId = :gameId) + " +
            "(SELECT COUNT(*) FROM active_patterns WHERE gameId = :gameId) + (SELECT COUNT(*) FROM wins WHERE gameId = :gameId)",
    )
    public abstract fun observePlayChanges(gameId: String): Flow<Int>

    /** The Game's Cards (list order), Calls, active Patterns and wins, read together. */
    @Transaction
    public open suspend fun loadPlay(gameId: String): PlayRows = PlayRows(
        cards = cards(gameId),
        calls = calls(gameId),
        activePatternIds = activePatternIds(gameId),
        wins = wins(gameId),
    )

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

    @Query("SELECT * FROM cards WHERE gameId = :gameId ORDER BY createdAtEpochMs ASC, id ASC")
    protected abstract suspend fun cards(gameId: String): List<CardEntity>

    @Query("SELECT * FROM calls WHERE gameId = :gameId ORDER BY seq ASC")
    protected abstract suspend fun calls(gameId: String): List<CallEntity>

    @Query("SELECT patternId FROM active_patterns WHERE gameId = :gameId ORDER BY patternId ASC")
    protected abstract suspend fun activePatternIds(gameId: String): List<String>

    @Query("SELECT * FROM wins WHERE gameId = :gameId ORDER BY cardId ASC, patternId ASC")
    protected abstract suspend fun wins(gameId: String): List<WinEntity>

    @Query("SELECT MAX(seq) FROM calls WHERE gameId = :gameId")
    protected abstract suspend fun lastSeq(gameId: String): Int?

    @Query("SELECT * FROM calls WHERE gameId = :gameId ORDER BY seq DESC LIMIT 1")
    protected abstract suspend fun lastCall(gameId: String): CallEntity?

    @Insert
    protected abstract suspend fun insertCall(call: CallEntity)

    @Delete
    protected abstract suspend fun deleteCall(call: CallEntity)

    @Query("DELETE FROM active_patterns WHERE gameId = :gameId")
    protected abstract suspend fun clearActivePatterns(gameId: String)

    @Insert
    protected abstract suspend fun insertActivePatterns(patterns: List<ActivePatternEntity>)

    @Insert
    protected abstract suspend fun insertWins(wins: List<WinEntity>)

    @Delete
    protected abstract suspend fun deleteWins(wins: List<WinEntity>)
}
