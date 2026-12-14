package com.beam.bingle.feature.games.data

import com.beam.bingle.core.database.GameDao
import com.beam.bingle.core.database.FinishedGameRow
import com.beam.bingle.core.database.GameEntity
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.map

/** Stores rows as inserted; ordering is the real DAO's job and is tested in `GameDaoTest`. */
class FakeGameDao : GameDao {
    val rows = MutableStateFlow<List<GameEntity>>(emptyList())
    var insertFailure: Exception? = null
    var updateFailure: Exception? = null

    override fun observeActive(): Flow<List<GameEntity>> = rows.map { list -> list.filter { it.finishedAtEpochMs == null } }

    override fun observeById(id: String): Flow<GameEntity?> = rows.map { list -> list.firstOrNull { it.id == id } }

    override suspend fun getById(id: String): GameEntity? = rows.value.firstOrNull { it.id == id }

    override fun observeFinished(): Flow<List<FinishedGameRow>> =
        rows.map { list -> list.filter { it.finishedAtEpochMs != null }.map { FinishedGameRow(it, winCount = 0) } }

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
}
