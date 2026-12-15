package com.beam.bingle.core.database

import androidx.room.Dao
import androidx.room.Delete
import androidx.room.Insert
import androidx.room.Query
import androidx.room.Transaction
import kotlinx.coroutines.flow.Flow

/**
 * Calls, active Patterns and wins of a Game (spec 003), and finishing it (spec 004). Every write that changes more than one row is one
 * transaction. The single-row helpers are `protected`: only the DAO itself (and a test subclass) can
 * call them, so callers write through the transactions and can't break their invariants (e.g. a Call's
 * `seq`). Every write to a finished Game throws [GameFinishedException] and stores nothing.
 */
@Dao
public abstract class PlayDao {
    /**
     * Emits whenever the Game's Cards, Calls, active Patterns or wins change, or it is finished; the value itself means
     * nothing. Pair it with [loadPlay], so every snapshot is read in one transaction and a Call is never
     * seen without its wins.
     */
    @Query(
        "SELECT (SELECT COUNT(*) FROM cards WHERE gameId = :gameId) + (SELECT COUNT(*) FROM calls WHERE gameId = :gameId) + " +
            "(SELECT COUNT(*) FROM active_patterns WHERE gameId = :gameId) + (SELECT COUNT(*) FROM wins WHERE gameId = :gameId) + " +
            "(SELECT COUNT(*) FROM games WHERE id = :gameId AND finishedAtEpochMs IS NOT NULL)",
    )
    public abstract fun observePlayChanges(gameId: String): Flow<Int>

    /** The Game's Cards (list order), Calls, active Patterns and wins, read together. */
    @Transaction
    public open suspend fun loadPlay(gameId: String): PlayRows = PlayRows(
        cards = cards(gameId),
        calls = calls(gameId),
        activePatternIds = activePatternIds(gameId),
        wins = wins(gameId),
        isFinished = finishedAt(gameId) != null,
    )

    /** Whether the Game is finished (spec 004); false for a Game that doesn't exist. */
    @Query("SELECT EXISTS(SELECT 1 FROM games WHERE id = :gameId AND finishedAtEpochMs IS NOT NULL)")
    public abstract fun observeIsFinished(gameId: String): Flow<Boolean>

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
        requireActive(gameId)
        insertCall(CallEntity(gameId = gameId, number = number, seq = (lastSeq(gameId) ?: 0) + 1))
        insertWins(wins)
    }

    /** Deletes the last Call, and with it (cascade) the wins it produced. Returns its number, or null if none. */
    @Transaction
    public open suspend fun undoLastCall(gameId: String): Int? {
        requireActive(gameId)
        val last = lastCall(gameId) ?: return null
        deleteCall(last)
        return last.number
    }

    /**
     * Removes the Call [number] wherever it is in the order (spec 010 AC-5), with the wins it won (cascade), then applies
     * the win changes that follow (AC-6, AC-7), in one transaction. The order of the others is kept; `seq` may then have
     * a gap, which reads and the next [recordCall] (`MAX(seq) + 1`) don't mind. Returns false, changing nothing, when
     * [number] is not a Call of the Game.
     */
    @Transaction
    public open suspend fun removeCall(gameId: String, number: Int, add: List<WinEntity>, remove: List<WinEntity>): Boolean {
        requireActive(gameId)
        val call = callOf(gameId, number) ?: return false
        deleteCall(call)
        deleteWins(remove)
        insertWins(add)
        return true
    }

    /** Replaces the active Patterns, and stores the wins that activating them produced (AC-29). [newWins] must not exist yet. */
    @Transaction
    public open suspend fun setActivePatterns(gameId: String, patternIds: List<String>, newWins: List<WinEntity>) {
        requireActive(gameId)
        clearActivePatterns(gameId)
        insertActivePatterns(patternIds.map { ActivePatternEntity(gameId, it) })
        insertWins(newWins)
    }

    /** Adds and removes wins after a Card or Pattern change (AC-31, AC-32). */
    @Transaction
    public open suspend fun applyWinChanges(add: List<WinEntity>, remove: List<WinEntity>) {
        (add + remove).map { it.gameId }.distinct().forEach { requireActive(it) }
        deleteWins(remove)
        insertWins(add)
    }

    /**
     * Finishes the Game at [atEpochMs] (spec 004 AC-4). Only an active Game with at least one Call can be
     * finished; returns false, changing nothing, otherwise, so a second confirm finishes once (AC-5).
     * Copies the custom Patterns it refers to (active, or won), so it keeps them as they are now (spec 005 AC-26).
     */
    @Transaction
    public open suspend fun finishGame(gameId: String, atEpochMs: Long): Boolean {
        if (lastSeq(gameId) == null) return false
        if (markFinished(gameId, atEpochMs) != 1) return false
        copyCustomPatterns(gameId)
        return true
    }

    /** A finished Game's custom Patterns, as they were when it was finished (spec 005 AC-26). */
    @Query("SELECT * FROM finished_game_patterns WHERE gameId = :gameId ORDER BY patternId ASC")
    public abstract suspend fun loadFinishedPatterns(gameId: String): List<FinishedGamePatternEntity>

    private suspend fun requireActive(gameId: String) {
        if (finishedAt(gameId) != null) throw GameFinishedException(gameId)
    }

    @Query("SELECT finishedAtEpochMs FROM games WHERE id = :gameId")
    protected abstract suspend fun finishedAt(gameId: String): Long?

    @Query("UPDATE games SET finishedAtEpochMs = :atEpochMs WHERE id = :gameId AND finishedAtEpochMs IS NULL")
    protected abstract suspend fun markFinished(gameId: String, atEpochMs: Long): Int

    // Deleted Patterns too: a win on one keeps its name and shape (spec 005 AC-25).
    @Query(
        "INSERT INTO finished_game_patterns (gameId, patternId, name, cells) " +
            "SELECT :gameId, p.id, p.name, p.cells FROM custom_patterns p WHERE p.id IN " +
            "(SELECT patternId FROM active_patterns WHERE gameId = :gameId UNION SELECT patternId FROM wins WHERE gameId = :gameId)",
    )
    protected abstract suspend fun copyCustomPatterns(gameId: String)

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

    @Query("SELECT * FROM calls WHERE gameId = :gameId AND number = :number")
    protected abstract suspend fun callOf(gameId: String, number: Int): CallEntity?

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
