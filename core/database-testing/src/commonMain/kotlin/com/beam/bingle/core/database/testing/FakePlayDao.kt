package com.beam.bingle.core.database.testing

import com.beam.bingle.core.database.ActivePatternEntity
import com.beam.bingle.core.database.CallEntity
import com.beam.bingle.core.database.CardEntity
import com.beam.bingle.core.database.FinishedGamePatternEntity
import com.beam.bingle.core.database.PlayDao
import com.beam.bingle.core.database.PlayRows
import com.beam.bingle.core.database.WinEntity
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.flowOf

/**
 * A [PlayDao] for repository and wiring tests: [rows] is what [loadPlay] returns, [changes] drives
 * [observePlayChanges], [isFinished] drives [observeIsFinished], and [failure] makes the answering calls throw.
 * Play storage itself is tested on the real DAO in core/database.
 *
 * The one shared copy (tech debt #9): add each new abstract [PlayDao] member here.
 */
public class FakePlayDao : PlayDao() {
    public var rows: PlayRows = PlayRows(emptyList(), emptyList(), emptyList(), emptyList())
    public val changes: MutableStateFlow<Int> = MutableStateFlow(0)
    public var failure: Exception? = null

    /** What [observeActivePatternIds] answers, per Game id. */
    public var activeIds: Map<String, List<String>> = emptyMap()

    /** Each [recordCall]: the number and the wins recorded with it. */
    public val recorded: MutableList<Pair<Int, List<WinEntity>>> = mutableListOf()
    public val isFinished: MutableStateFlow<Boolean> = MutableStateFlow(false)

    /** Each [removeCall]: the number and the win changes (add, remove) stored with it. */
    public val removed: MutableList<Triple<Int, List<WinEntity>, List<WinEntity>>> = mutableListOf()

    /** What [removeCall] returns. */
    public var removeResult: Boolean = true

    /** What [finishGame] returns. */
    public var finishResult: Boolean = false

    /** Each [finishGame]: the game id and the time. */
    public val finished: MutableList<Pair<String, Long>> = mutableListOf()

    /** What [loadFinishedPatterns] returns: the copies whose game id matches. */
    public var finishedPatterns: List<FinishedGamePatternEntity> = emptyList()

    private fun <T> answer(value: T): T {
        failure?.let { throw it }
        return value
    }

    override fun observePlayChanges(gameId: String): Flow<Int> = changes
    override suspend fun loadPlay(gameId: String): PlayRows = answer(rows)
    override fun observeCalls(gameId: String): Flow<List<CallEntity>> = flowOf(emptyList())
    override fun observeCallCount(gameId: String): Flow<Int> = flowOf(0)
    override fun observeActivePatternIds(gameId: String): Flow<List<String>> = flowOf(activeIds[gameId].orEmpty())
    override fun observeWins(gameId: String): Flow<List<WinEntity>> = flowOf(emptyList())
    override suspend fun recordCall(gameId: String, number: Int, wins: List<WinEntity>) {
        answer(recorded.add(number to wins))
    }
    override suspend fun removeCall(gameId: String, number: Int, add: List<WinEntity>, remove: List<WinEntity>): Boolean {
        answer(removed.add(Triple(number, add, remove)))
        return removeResult
    }
    override fun observeIsFinished(gameId: String): Flow<Boolean> = isFinished
    override suspend fun finishGame(gameId: String, atEpochMs: Long): Boolean {
        answer(finished.add(gameId to atEpochMs))
        return finishResult
    }
    override suspend fun loadFinishedPatterns(gameId: String): List<FinishedGamePatternEntity> =
        answer(finishedPatterns.filter { it.gameId == gameId })
    override suspend fun copyCustomPatterns(gameId: String): Unit = Unit
    override suspend fun finishedAt(gameId: String): Long? = null
    override suspend fun markFinished(gameId: String, atEpochMs: Long): Int = 0
    override suspend fun cards(gameId: String): List<CardEntity> = emptyList()
    override suspend fun calls(gameId: String): List<CallEntity> = emptyList()
    override suspend fun activePatternIds(gameId: String): List<String> = emptyList()
    override suspend fun wins(gameId: String): List<WinEntity> = emptyList()
    override suspend fun lastSeq(gameId: String): Int? = null
    override suspend fun callOf(gameId: String, number: Int): CallEntity? = null
    override suspend fun insertCall(call: CallEntity): Unit = Unit
    override suspend fun deleteCall(call: CallEntity): Unit = Unit
    override suspend fun clearActivePatterns(gameId: String): Unit = Unit
    override suspend fun insertActivePatterns(patterns: List<ActivePatternEntity>): Unit = Unit
    override suspend fun insertWins(wins: List<WinEntity>): Unit = Unit
    override suspend fun deleteWins(wins: List<WinEntity>): Unit = Unit
}
