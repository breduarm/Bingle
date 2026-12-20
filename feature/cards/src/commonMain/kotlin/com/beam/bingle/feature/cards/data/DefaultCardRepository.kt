package com.beam.bingle.feature.cards.data

import com.beam.bingle.core.common.NameOrder

import com.beam.bingle.core.database.CustomPatternEntity

import com.beam.bingle.core.common.AppError
import com.beam.bingle.core.common.AppResult
import com.beam.bingle.core.database.CardDao
import com.beam.bingle.core.database.LuckyShapeTakenException
import com.beam.bingle.core.database.PatternDao
import com.beam.bingle.core.database.PatternNameTakenException
import com.beam.bingle.core.database.PlayDao
import com.beam.bingle.core.database.customPatternEntity
import com.beam.bingle.core.database.toCard
import com.beam.bingle.core.database.toEntity
import com.beam.bingle.core.database.toWinPattern
import com.beam.bingle.core.model.BingoCard
import com.beam.bingle.core.model.CardId
import com.beam.bingle.core.model.GameId
import com.beam.bingle.core.model.LuckyBuiltInPattern
import com.beam.bingle.core.model.PatternId
import com.beam.bingle.core.model.PatternKind
import com.beam.bingle.core.model.PatternName
import com.beam.bingle.core.model.WinPattern
import com.beam.bingle.feature.cards.domain.CardRepository
import com.beam.bingle.feature.cards.domain.LuckySaveOutcome
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import kotlin.time.Clock

internal class DefaultCardRepository(
    private val dao: CardDao,
    private val patternDao: PatternDao,
    private val playDao: PlayDao,
    private val clock: Clock,
) : CardRepository {
    override fun observeCards(gameId: GameId): Flow<List<BingoCard>> =
        dao.observeByGame(gameId.value).map { rows -> rows.map { it.toCard() } }

    override suspend fun getCards(gameId: GameId): AppResult<List<BingoCard>> = storage { observeCards(gameId).first() }

    override suspend fun getCard(id: CardId): AppResult<BingoCard?> = storage { dao.getById(id.value)?.toCard() }

    override suspend fun save(card: BingoCard): AppResult<Unit> = storage { dao.upsert(card.toEntity()) }

    override suspend fun delete(id: CardId): AppResult<Unit> = storage { dao.delete(id.value) }

    // Sorted as the library and Play's catalog sort them (spec 005 AC-3).
    override fun observeLuckyPatterns(): Flow<List<WinPattern>> = patternDao.observeLive().map { rows ->
        val custom = rows.filter { it.isLucky }
            .sortedWith(compareBy<CustomPatternEntity, String>(NameOrder) { it.name }.thenBy { it.id })
            .mapNotNull { it.readable() }
        LuckyBuiltInPattern.entries.map { it.pattern } + custom
    }

    override suspend fun customPatterns(): AppResult<List<WinPattern>> =
        storage { patternDao.observeLive().first().mapNotNull { it.readable() } }

    override suspend fun activePatternIds(gameId: GameId): AppResult<Set<PatternId>> =
        storage { playDao.observeActivePatternIds(gameId.value).first().map(::PatternId).toSet() }

    override suspend fun saveLucky(card: BingoCard, newPattern: WinPattern?, activate: PatternId?): AppResult<LuckySaveOutcome> =
        storage {
            val pattern = newPattern?.let {
                val name = (it.name as? PatternName.Custom)?.text.orEmpty()
                customPatternEntity(it.id, name, it.shapes.single(), clock.now().toEpochMilliseconds(), PatternKind.LUCKY)
            }
            try {
                patternDao.saveLuckyCard(card.toEntity(), pattern, activate?.value)
                LuckySaveOutcome.SAVED
            } catch (e: PatternNameTakenException) {
                LuckySaveOutcome.NAME_TAKEN
            } catch (e: LuckyShapeTakenException) {
                LuckySaveOutcome.SHAPE_TAKEN
            }
        }

    override suspend fun saveImport(
        gameId: GameId,
        cards: List<BingoCard>,
        newPatterns: List<WinPattern>,
        activate: List<PatternId>,
    ): AppResult<LuckySaveOutcome> = storage {
        val now = clock.now().toEpochMilliseconds()
        val patterns = newPatterns.map {
            customPatternEntity(it.id, (it.name as? PatternName.Custom)?.text.orEmpty(), it.shapes.single(), now, PatternKind.LUCKY)
        }
        try {
            patternDao.saveImport(gameId.value, cards.map { it.toEntity() }, patterns, activate.map { it.value })
            LuckySaveOutcome.SAVED
        } catch (e: PatternNameTakenException) {
            LuckySaveOutcome.NAME_TAKEN
        } catch (e: LuckyShapeTakenException) {
            LuckySaveOutcome.SHAPE_TAKEN
        }
    }

    // A row the app didn't write can't be used; leaving it out keeps every other Pattern usable, as Play's catalog and
    // the library do. Not logged: there is no logger yet (tech debt #7).
    private fun CustomPatternEntity.readable(): WinPattern? = try {
        toWinPattern()
    } catch (e: IllegalArgumentException) {
        null
    }

    private suspend fun <T> storage(block: suspend () -> T): AppResult<T> =
        try {
            AppResult.Success(block())
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            // Not logged: there is no logger yet, and the message may contain a label (tech-debt #7).
            AppResult.Failure(AppError.Storage)
        }
}
