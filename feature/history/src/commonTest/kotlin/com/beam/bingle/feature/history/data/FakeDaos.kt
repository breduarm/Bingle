package com.beam.bingle.feature.history.data

import com.beam.bingle.core.database.ActivePatternEntity
import com.beam.bingle.core.database.CallEntity
import com.beam.bingle.core.database.CardEntity
import com.beam.bingle.core.database.FinishedGameRow
import com.beam.bingle.core.database.GameDao
import com.beam.bingle.core.database.GameEntity
import com.beam.bingle.core.database.PlayDao
import com.beam.bingle.core.database.PlayRows
import com.beam.bingle.core.database.WinEntity
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.map

/** Games in memory; ordering and win counts are the real DAO's job, tested in `GameDaoTest`. */
class FakeGameDao : GameDao {
    val rows = MutableStateFlow<List<FinishedGameRow>>(emptyList())
    var failure: Exception? = null

    override fun observeActive(): Flow<List<GameEntity>> = flowOf(emptyList())
    override fun observeById(id: String): Flow<GameEntity?> = rows.map { list -> list.firstOrNull { it.game.id == id }?.game }
    override suspend fun getById(id: String): GameEntity? {
        failure?.let { throw it }
        return rows.value.firstOrNull { it.game.id == id }?.game
    }
    override fun observeFinished(): Flow<List<FinishedGameRow>> = rows.map { list ->
        failure?.let { throw it }
        list.filter { it.game.finishedAtEpochMs != null }
    }
    override suspend fun insert(game: GameEntity) {
        rows.value = rows.value + FinishedGameRow(game, 0)
    }
}

/**
 * [rows] is what [loadPlay] returns. Play storage itself is tested on the real DAO in core/database.
 * A copy of `feature/play`'s test fake (tech debt #9).
 */
class FakePlayDao : PlayDao() {
    var rows = PlayRows(emptyList(), emptyList(), emptyList(), emptyList())

    override fun observePlayChanges(gameId: String): Flow<Int> = flowOf(0)
    override suspend fun loadPlay(gameId: String): PlayRows = rows
    override fun observeIsFinished(gameId: String): Flow<Boolean> = flowOf(rows.isFinished)
    override fun observeCalls(gameId: String): Flow<List<CallEntity>> = flowOf(emptyList())
    override fun observeCallCount(gameId: String): Flow<Int> = flowOf(0)
    override fun observeActivePatternIds(gameId: String): Flow<List<String>> = flowOf(emptyList())
    override fun observeWins(gameId: String): Flow<List<WinEntity>> = flowOf(emptyList())
    override suspend fun finishedAt(gameId: String): Long? = null
    override suspend fun markFinished(gameId: String, atEpochMs: Long): Int = 0
    override suspend fun cards(gameId: String): List<CardEntity> = emptyList()
    override suspend fun calls(gameId: String): List<CallEntity> = emptyList()
    override suspend fun activePatternIds(gameId: String): List<String> = emptyList()
    override suspend fun wins(gameId: String): List<WinEntity> = emptyList()
    override suspend fun lastSeq(gameId: String): Int? = null
    override suspend fun lastCall(gameId: String): CallEntity? = null
    override suspend fun insertCall(call: CallEntity) = Unit
    override suspend fun deleteCall(call: CallEntity) = Unit
    override suspend fun clearActivePatterns(gameId: String) = Unit
    override suspend fun insertActivePatterns(patterns: List<ActivePatternEntity>) = Unit
    override suspend fun insertWins(wins: List<WinEntity>) = Unit
    override suspend fun deleteWins(wins: List<WinEntity>) = Unit
}
