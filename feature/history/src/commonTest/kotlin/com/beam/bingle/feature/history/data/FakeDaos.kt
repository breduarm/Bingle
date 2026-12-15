package com.beam.bingle.feature.history.data

import com.beam.bingle.core.database.FinishedGameRow
import com.beam.bingle.core.database.GameContentsRow
import com.beam.bingle.core.database.GameDao
import com.beam.bingle.core.database.GameEntity
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.map

/** Games in memory; ordering and win counts are the real DAO's job, tested in `GameDaoTest`. */
class FakeGameDao : GameDao {
    val rows = MutableStateFlow<List<FinishedGameRow>>(emptyList())
    var failure: Exception? = null
    var deleteFailure: Exception? = null

    /** When set, [delete] suspends until the test completes it, so a delete can be "in progress". */
    var deleteGate: CompletableDeferred<Unit>? = null

    /** When true, [delete] removes the row before waiting on [deleteGate], as Room's observer can see it go first. */
    var removeBeforeDeleteGate = false

    /** Every call to [delete], including failed ones. */
    var deleteCalls = 0
        private set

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
    override suspend fun update(id: String, nickname: String, date: String): Int {
        if (rows.value.none { it.game.id == id }) return 0
        rows.value = rows.value.map { if (it.game.id == id) it.copy(game = it.game.copy(nickname = nickname, date = date)) else it }
        return 1
    }
    override fun observeContents(id: String): Flow<GameContentsRow> = flowOf(GameContentsRow(0, 0))
    override suspend fun delete(id: String): Int {
        deleteCalls++
        if (removeBeforeDeleteGate) rows.value = rows.value.filterNot { it.game.id == id }
        deleteGate?.await()
        deleteFailure?.let { throw it }
        if (rows.value.none { it.game.id == id }) return 0
        rows.value = rows.value.filterNot { it.game.id == id }
        return 1
    }
}
