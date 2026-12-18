package com.beam.bingle.core.database.testing

import com.beam.bingle.core.database.CardEntity
import com.beam.bingle.core.database.CustomPatternEntity
import com.beam.bingle.core.database.PatternDao
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.map

/**
 * A [PatternDao] in memory, for repository and wiring tests. [rows] holds every custom Pattern, deleted ones
 * included; [save] and [delete] run the real DAO's rules over it. [activeGameCounts] is what
 * [countActiveGamesUsing] returns, and [failure] makes the calls throw. Storage itself is tested on the real
 * DAO in core/database.
 */
public class FakePatternDao : PatternDao() {
    public val rows: MutableStateFlow<List<CustomPatternEntity>> = MutableStateFlow(emptyList())
    public var activeGameCounts: Map<String, Int> = emptyMap()
    public var failure: Exception? = null

    /** Each Pattern id removed from unfinished Games by [delete]. */
    public val removedFromGames: MutableList<String> = mutableListOf()

    /** Lucky Cards saved by [saveLuckyCard] (spec 014), in order. */
    public val luckyCards: MutableList<CardEntity> = mutableListOf()

    /** (Game id, Pattern id) made active by [saveLuckyCard]. */
    public val activated: MutableList<Pair<String, String>> = mutableListOf()

    private fun <T> answer(value: T): T {
        failure?.let { throw it }
        return value
    }

    override fun observeLive(): Flow<List<CustomPatternEntity>> = rows.map { list ->
        answer(list.filter { it.deletedAtEpochMs == null })
    }
    override suspend fun getLive(id: String): CustomPatternEntity? = answer(rows.value.firstOrNull { it.id == id && it.deletedAtEpochMs == null })
    override suspend fun countActiveGamesUsing(id: String): Int = answer(activeGameCounts[id] ?: 0)
    override suspend fun live(): List<CustomPatternEntity> = answer(rows.value.filter { it.deletedAtEpochMs == null })
    override suspend fun byId(id: String): CustomPatternEntity? = answer(rows.value.firstOrNull { it.id == id })
    override suspend fun upsert(pattern: CustomPatternEntity) {
        answer(Unit)
        val others = rows.value.filterNot { it.id == pattern.id }
        rows.value = others + pattern
    }
    override suspend fun markDeleted(id: String, atEpochMs: Long): Int {
        answer(Unit)
        val row = rows.value.firstOrNull { it.id == id && it.deletedAtEpochMs == null } ?: return 0
        rows.value = rows.value.map { if (it == row) it.copy(deletedAtEpochMs = atEpochMs) else it }
        return 1
    }
    override suspend fun upsertCard(card: CardEntity) {
        answer(luckyCards.add(card))
    }
    override suspend fun activateIn(gameId: String, patternId: String) {
        answer(activated.add(gameId to patternId))
    }
    override suspend fun removeFromUnfinishedGames(id: String) {
        answer(removedFromGames.add(id))
    }
}
