package com.beam.bingle.core.database

import androidx.room.Dao
import androidx.room.Query
import androidx.room.Transaction
import androidx.room.Upsert
import com.beam.bingle.core.model.PatternRules
import kotlinx.coroutines.flow.Flow

/**
 * Custom Patterns (spec 005). "Live" means not deleted. Delete is soft ([CustomPatternEntity.deletedAtEpochMs]),
 * so wins on a deleted Pattern keep its name and shape. The single-row helpers are `protected`, as in [PlayDao].
 */
@Dao
public abstract class PatternDao {
    /** Live custom Patterns, in no particular order: names are sorted in Kotlin, in the device locale. */
    @Query("SELECT * FROM custom_patterns WHERE deletedAtEpochMs IS NULL")
    public abstract fun observeLive(): Flow<List<CustomPatternEntity>>

    @Query("SELECT * FROM custom_patterns WHERE id = :id AND deletedAtEpochMs IS NULL")
    public abstract suspend fun getLive(id: String): CustomPatternEntity?

    /**
     * Inserts a new custom Pattern, or updates the live one with the same id (AC-16, AC-22); an update keeps the
     * stored creation time. Throws, storing nothing, when the id belongs to a deleted Pattern
     * ([PatternDeletedException]), or when another live Pattern has the same name ignoring case
     * ([PatternNameTakenException], AC-14). A deleted Pattern's name can be reused.
     */
    @Transaction
    public open suspend fun save(pattern: CustomPatternEntity) {
        val existing = byId(pattern.id)
        if (existing?.deletedAtEpochMs != null) throw PatternDeletedException(pattern.id)
        val key = PatternRules.nameKey(pattern.name)
        if (live().any { it.id != pattern.id && PatternRules.nameKey(it.name) == key }) throw PatternNameTakenException(pattern.name)
        upsert(pattern.copy(createdAtEpochMs = existing?.createdAtEpochMs ?: pattern.createdAtEpochMs, deletedAtEpochMs = null))
    }

    /** How many unfinished Games have it active (the delete prompt, AC-24). */
    @Query(
        "SELECT COUNT(*) FROM active_patterns a JOIN games g ON g.id = a.gameId " +
            "WHERE a.patternId = :id AND g.finishedAtEpochMs IS NULL",
    )
    public abstract suspend fun countActiveGamesUsing(id: String): Int

    /**
     * Deletes it (soft) and removes it from every unfinished Game's active Patterns. Wins are kept (AC-24, AC-25),
     * and finished Games keep it as it was. Returns false, changing nothing, when no live Pattern has [id].
     */
    @Transaction
    public open suspend fun delete(id: String, atEpochMs: Long): Boolean {
        if (markDeleted(id, atEpochMs) != 1) return false
        removeFromUnfinishedGames(id)
        return true
    }

    @Query("SELECT * FROM custom_patterns WHERE deletedAtEpochMs IS NULL")
    protected abstract suspend fun live(): List<CustomPatternEntity>

    @Query("SELECT * FROM custom_patterns WHERE id = :id")
    protected abstract suspend fun byId(id: String): CustomPatternEntity?

    @Upsert
    protected abstract suspend fun upsert(pattern: CustomPatternEntity)

    @Query("UPDATE custom_patterns SET deletedAtEpochMs = :atEpochMs WHERE id = :id AND deletedAtEpochMs IS NULL")
    protected abstract suspend fun markDeleted(id: String, atEpochMs: Long): Int

    @Query(
        "DELETE FROM active_patterns WHERE patternId = :id " +
            "AND gameId IN (SELECT id FROM games WHERE finishedAtEpochMs IS NULL)",
    )
    protected abstract suspend fun removeFromUnfinishedGames(id: String)
}
