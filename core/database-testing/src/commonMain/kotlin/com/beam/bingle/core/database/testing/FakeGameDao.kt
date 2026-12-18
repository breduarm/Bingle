package com.beam.bingle.core.database.testing

import com.beam.bingle.core.database.ActiveGameSetupRow
import com.beam.bingle.core.database.FinishedGameRow
import com.beam.bingle.core.database.GameContentsRow
import com.beam.bingle.core.database.GameCountsRow
import com.beam.bingle.core.database.GameDao
import com.beam.bingle.core.database.GameEntity
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.map

/**
 * A [GameDao] in memory, for repository, ViewModel and wiring tests. [rows] holds the Games as inserted: ordering,
 * win counts and the cascade are the real DAO's job, tested in `GameDaoTest`. [winCounts], [contents] and
 * [activePatternCounts] are what the finished list, [observeContents] and [observeActiveWithSetup] report. Each
 * `…Failure` makes those calls throw.
 */
public class FakeGameDao : GameDao {
    public val rows: MutableStateFlow<List<GameEntity>> = MutableStateFlow(emptyList())

    /** Wins per Game id, for [observeFinished]; a Game not listed has none. */
    public val winCounts: MutableStateFlow<Map<String, Int>> = MutableStateFlow(emptyMap())

    /** Cards and Calls per Game id, for [observeContents]; a Game not listed has none. */
    public val contents: MutableStateFlow<Map<String, GameContentsRow>> = MutableStateFlow(emptyMap())

    /** Active Patterns per Game id, for [observeActiveWithSetup]; a Game not listed has none. */
    public val activePatternCounts: MutableStateFlow<Map<String, Int>> = MutableStateFlow(emptyMap())

    /** Lucky Cards per Game id (spec 014), for [observeActiveWithSetup]; a Game not listed has none. */
    public val luckyCardCounts: MutableStateFlow<Map<String, Int>> = MutableStateFlow(emptyMap())

    /** Makes [getById], [observeFinished], [observeActiveWithSetup] and [observeCounts] throw, like a broken read. */
    public var readFailure: Exception? = null
    public var insertFailure: Exception? = null
    public var updateFailure: Exception? = null
    public var deleteFailure: Exception? = null

    /** When set, [delete] and [deleteAll] suspend until the test completes it, so a delete can be "in progress". */
    public var deleteGate: CompletableDeferred<Unit>? = null

    /** When true, [delete] removes the row before waiting on [deleteGate], as Room's observer can see it go first. */
    public var removeBeforeDeleteGate: Boolean = false

    /** Every call to [delete] and [deleteAll], including failed ones. */
    public var deleteCalls: Int = 0
        private set

    /**
     * Sets [rows] and [winCounts] from finished-list rows. The counts go first, so observers see each new Game once,
     * already with its count.
     */
    public fun setRows(vararg finished: FinishedGameRow) {
        winCounts.value = finished.associate { it.game.id to it.winCount }
        rows.value = finished.map { it.game }
    }

    override fun observeActive(): Flow<List<GameEntity>> = rows.map { list -> list.filter { it.finishedAtEpochMs == null } }

    /** Cards come from [contents]; like [observeActive], in insertion order. Throws on [readFailure]. */
    override fun observeActiveWithSetup(): Flow<List<ActiveGameSetupRow>> =
        combine(rows, contents, activePatternCounts, luckyCardCounts) { list, cards, patterns, lucky ->
            readFailure?.let { throw it }
            list.filter { it.finishedAtEpochMs == null }.map {
                ActiveGameSetupRow(
                    game = it,
                    cardCount = cards[it.id]?.cardCount ?: 0,
                    luckyCardCount = lucky[it.id] ?: 0,
                    activePatternCount = patterns[it.id] ?: 0,
                )
            }
        }

    override fun observeById(id: String): Flow<GameEntity?> = rows.map { list -> list.firstOrNull { it.id == id } }

    override suspend fun getById(id: String): GameEntity? {
        readFailure?.let { throw it }
        return rows.value.firstOrNull { it.id == id }
    }

    override fun observeFinished(): Flow<List<FinishedGameRow>> = combine(rows, winCounts) { list, wins ->
        readFailure?.let { throw it }
        list.filter { it.finishedAtEpochMs != null }.map { FinishedGameRow(it, wins[it.id] ?: 0) }
    }

    override suspend fun insert(game: GameEntity) {
        insertFailure?.let { throw it }
        rows.value = rows.value + game
    }

    override suspend fun update(id: String, nickname: String, date: String): Int {
        updateFailure?.let { throw it }
        if (rows.value.none { it.id == id }) return 0
        rows.value = rows.value.map { if (it.id == id) it.copy(nickname = nickname, date = date) else it }
        return 1
    }

    override fun observeContents(id: String): Flow<GameContentsRow> = contents.map { it[id] ?: GameContentsRow(0, 0) }

    override suspend fun delete(id: String): Int {
        deleteCalls++
        if (removeBeforeDeleteGate) rows.value = rows.value.filterNot { it.id == id }
        deleteGate?.await()
        deleteFailure?.let { throw it }
        if (rows.value.none { it.id == id }) return 0
        rows.value = rows.value.filterNot { it.id == id }
        return 1
    }

    override fun observeCounts(): Flow<GameCountsRow> = rows.map { list ->
        readFailure?.let { throw it }
        GameCountsRow(active = list.count { it.finishedAtEpochMs == null }, finished = list.count { it.finishedAtEpochMs != null })
    }

    override suspend fun deleteAll(): Int {
        deleteCalls++
        deleteGate?.await()
        deleteFailure?.let { throw it }
        val count = rows.value.size
        rows.value = emptyList()
        winCounts.value = emptyMap()
        contents.value = emptyMap()
        activePatternCounts.value = emptyMap()
        return count
    }
}
