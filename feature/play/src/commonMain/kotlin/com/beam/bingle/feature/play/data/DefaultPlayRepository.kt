package com.beam.bingle.feature.play.data

import com.beam.bingle.core.common.AppError
import com.beam.bingle.core.common.AppResult
import com.beam.bingle.core.database.CardDao
import com.beam.bingle.core.database.PlayDao
import com.beam.bingle.core.database.toCard
import com.beam.bingle.core.model.CardId
import com.beam.bingle.core.model.GameId
import com.beam.bingle.core.model.PatternId
import com.beam.bingle.core.model.Win
import com.beam.bingle.feature.play.domain.PlayEntry
import com.beam.bingle.feature.play.domain.PlayRepository
import com.beam.bingle.feature.play.domain.PlaySnapshot
import com.beam.bingle.feature.play.domain.WinChanges
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.map
import kotlin.time.Instant

internal class DefaultPlayRepository(private val cardDao: CardDao, private val playDao: PlayDao) : PlayRepository {
    override fun observeSnapshot(gameId: GameId): Flow<PlaySnapshot> =
        playDao.observePlayChanges(gameId.value).map { playDao.loadPlay(gameId.value).toSnapshot() }

    override fun observeEntry(gameId: GameId): Flow<PlayEntry> = combine(
        cardDao.observeByGame(gameId.value).map { rows -> rows.count { !it.toCard().isDraft } },
        playDao.observeCallCount(gameId.value),
        playDao.observeIsFinished(gameId.value),
        ::PlayEntry,
    )

    override suspend fun recordCall(gameId: GameId, number: Int, wins: List<Win>): AppResult<Unit> =
        storage { playDao.recordCall(gameId.value, number, wins.map { it.toEntity(gameId) }) }

    override suspend fun removeCall(gameId: GameId, number: Int, changes: WinChanges): AppResult<Boolean> = storage {
        playDao.removeCall(gameId.value, number, add = changes.add.map { it.toEntity(gameId) }, remove = changes.remove.map { it.toEntity(gameId) })
    }

    override suspend fun setActivePatterns(gameId: GameId, ids: Set<PatternId>, newWins: List<Win>): AppResult<Unit> =
        storage { playDao.setActivePatterns(gameId.value, ids.map { it.value }.sorted(), newWins.map { it.toEntity(gameId) }) }

    override suspend fun applyWinChanges(gameId: GameId, changes: WinChanges): AppResult<Unit> = storage {
        playDao.applyWinChanges(add = changes.add.map { it.toEntity(gameId) }, remove = changes.remove.map { it.toEntity(gameId) })
    }

    // Wins go with the Card through WinEntity's cascade; the next snapshot reconciles the rest (spec 003 AC-32).
    override suspend fun deleteCard(gameId: GameId, cardId: CardId): AppResult<Boolean> = storage {
        val card = cardDao.getById(cardId.value)
        if (card == null || card.gameId != gameId.value) return@storage false
        cardDao.delete(cardId.value)
        true
    }

    override suspend fun finishGame(gameId: GameId, at: Instant): AppResult<Boolean> =
        storage { playDao.finishGame(gameId.value, at.toEpochMilliseconds()) }

    private suspend fun <T> storage(block: suspend () -> T): AppResult<T> =
        try {
            AppResult.Success(block())
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            // Not logged: there is no logger yet, and the message may contain user data (tech-debt #7).
            AppResult.Failure(AppError.Storage)
        }
}
