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
     * stored creation time and kind. Throws, storing nothing, when the id belongs to a deleted Pattern
     * ([PatternDeletedException]), when another live Pattern of the same kind has the same name ignoring case
     * ([PatternNameTakenException], AC-14, spec 014 AC-30a), or when another live lucky Pattern has the same shape
     * ([LuckyShapeTakenException], spec 014 AC-11). A deleted Pattern's name and shape can be reused.
     */
    @Transaction
    public open suspend fun save(pattern: CustomPatternEntity) {
        val existing = byId(pattern.id)
        if (existing?.deletedAtEpochMs != null) throw PatternDeletedException(pattern.id)
        val stored = pattern.copy(
            createdAtEpochMs = existing?.createdAtEpochMs ?: pattern.createdAtEpochMs,
            deletedAtEpochMs = null,
            isLucky = existing?.isLucky ?: pattern.isLucky,
        )
        checkUnique(stored)
        upsert(stored)
    }

    /**
     * Saves a lucky Card (spec 014), in one transaction:
     * - [newPattern], a new lucky Pattern of the Card's shape, when the library had none (AC-11, AC-29). Checked as
     *   in [save]; if it is refused, nothing is stored.
     * - the Card itself.
     * - [activate], a lucky Pattern to make active in the Card's Game (AC-16), when not null.
     */
    @Transaction
    public open suspend fun saveLuckyCard(card: CardEntity, newPattern: CustomPatternEntity?, activate: String?) {
        require(card.isLucky) { "not a lucky card" }
        if (newPattern != null) {
            require(newPattern.isLucky && byId(newPattern.id) == null) { "a new lucky pattern" }
            checkUnique(newPattern)
            upsert(newPattern)
        }
        upsertCard(card)
        if (activate != null) activateIn(card.gameId, activate)
    }

    /**
     * Saves an import's Cards (spec 006 "Save all", AC-35, AC-40), in one transaction: [newPatterns], new lucky Patterns
     * of the imported lucky Cards' shapes, checked as in [save]; then every Card of [cards], all of Game [gameId]; then
     * the activation in that Game of each Pattern of [activate] (spec 014 AC-16). If anything is refused, nothing is stored.
     */
    @Transaction
    public open suspend fun saveImport(
        gameId: String,
        cards: List<CardEntity>,
        newPatterns: List<CustomPatternEntity>,
        activate: List<String>,
    ) {
        require(cards.all { it.gameId == gameId }) { "every card of one game" }
        for (pattern in newPatterns) {
            require(pattern.isLucky && byId(pattern.id) == null) { "a new lucky pattern" }
            checkUnique(pattern)
            upsert(pattern)
        }
        cards.forEach { upsertCard(it) }
        activate.forEach { activateIn(gameId, it) }
    }

    private suspend fun checkUnique(pattern: CustomPatternEntity) {
        val others = live().filter { it.id != pattern.id && it.isLucky == pattern.isLucky }
        val key = PatternRules.nameKey(pattern.name)
        if (others.any { PatternRules.nameKey(it.name) == key }) throw PatternNameTakenException(pattern.name)
        if (pattern.isLucky && others.any { it.cells == pattern.cells }) throw LuckyShapeTakenException(pattern.cells)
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

    @Upsert
    protected abstract suspend fun upsertCard(card: CardEntity)

    @Query("INSERT OR IGNORE INTO active_patterns (gameId, patternId) VALUES (:gameId, :patternId)")
    protected abstract suspend fun activateIn(gameId: String, patternId: String)

    @Query("UPDATE custom_patterns SET deletedAtEpochMs = :atEpochMs WHERE id = :id AND deletedAtEpochMs IS NULL")
    protected abstract suspend fun markDeleted(id: String, atEpochMs: Long): Int

    @Query(
        "DELETE FROM active_patterns WHERE patternId = :id " +
            "AND gameId IN (SELECT id FROM games WHERE finishedAtEpochMs IS NULL)",
    )
    protected abstract suspend fun removeFromUnfinishedGames(id: String)
}
