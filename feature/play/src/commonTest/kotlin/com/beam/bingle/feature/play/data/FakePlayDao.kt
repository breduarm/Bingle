package com.beam.bingle.feature.play.data

import com.beam.bingle.core.database.ActivePatternEntity
import com.beam.bingle.core.database.CallEntity
import com.beam.bingle.core.database.CardEntity
import com.beam.bingle.core.database.PlayDao
import com.beam.bingle.core.database.PlayRows
import com.beam.bingle.core.database.WinEntity
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.flowOf

/**
 * A PlayDao for repository and wiring tests: [rows] is what [loadPlay] returns, [changes] drives
 * [observePlayChanges], and [failure] makes every call throw. Play storage itself is tested on the real
 * DAO in core/database.
 */
class FakePlayDao : PlayDao() {
    var rows = PlayRows(emptyList(), emptyList(), emptyList(), emptyList())
    val changes = MutableStateFlow(0)
    var failure: Exception? = null
    var recorded = mutableListOf<Pair<Int, List<WinEntity>>>()
    val isFinished = MutableStateFlow(false)
    var finishResult = false
    val finished = mutableListOf<Pair<String, Long>>()

    private fun <T> answer(value: T): T {
        failure?.let { throw it }
        return value
    }

    override fun observePlayChanges(gameId: String): Flow<Int> = changes
    override suspend fun loadPlay(gameId: String): PlayRows = answer(rows)
    override fun observeCalls(gameId: String): Flow<List<CallEntity>> = flowOf(emptyList())
    override fun observeCallCount(gameId: String): Flow<Int> = flowOf(0)
    override fun observeActivePatternIds(gameId: String): Flow<List<String>> = flowOf(emptyList())
    override fun observeWins(gameId: String): Flow<List<WinEntity>> = flowOf(emptyList())
    override suspend fun recordCall(gameId: String, number: Int, wins: List<WinEntity>) {
        answer(recorded.add(number to wins))
    }
    override suspend fun undoLastCall(gameId: String): Int? = answer(null)
    override fun observeIsFinished(gameId: String): Flow<Boolean> = isFinished
    override suspend fun finishGame(gameId: String, atEpochMs: Long): Boolean {
        answer(finished.add(gameId to atEpochMs))
        return finishResult
    }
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
