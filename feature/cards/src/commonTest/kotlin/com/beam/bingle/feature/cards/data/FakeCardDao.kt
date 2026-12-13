package com.beam.bingle.feature.cards.data

import com.beam.bingle.core.database.CardDao
import com.beam.bingle.core.database.CardEntity
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.map

/** Stores rows as written; ordering is the real DAO's job and is tested in `CardDaoTest`. */
class FakeCardDao : CardDao {
    val rows = MutableStateFlow<List<CardEntity>>(emptyList())
    var failure: Exception? = null

    override fun observeByGame(gameId: String): Flow<List<CardEntity>> = rows.map { list ->
        failure?.let { throw it }
        list.filter { it.gameId == gameId }
    }

    override suspend fun getById(id: String): CardEntity? {
        failure?.let { throw it }
        return rows.value.firstOrNull { it.id == id }
    }

    override suspend fun upsert(card: CardEntity) {
        failure?.let { throw it }
        rows.value = rows.value.filterNot { it.id == card.id } + card
    }

    override suspend fun delete(id: String) {
        failure?.let { throw it }
        rows.value = rows.value.filterNot { it.id == id }
    }
}
