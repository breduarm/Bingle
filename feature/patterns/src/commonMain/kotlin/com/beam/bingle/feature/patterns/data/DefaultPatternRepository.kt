package com.beam.bingle.feature.patterns.data

import com.beam.bingle.core.common.AppError
import com.beam.bingle.core.common.AppResult
import com.beam.bingle.core.common.NameOrder
import com.beam.bingle.core.database.CustomPatternEntity
import com.beam.bingle.core.database.LuckyShapeTakenException
import com.beam.bingle.core.database.PatternDao
import com.beam.bingle.core.database.PatternDeletedException
import com.beam.bingle.core.database.PatternNameTakenException
import com.beam.bingle.core.database.customPatternEntity
import com.beam.bingle.core.database.toWinPattern
import com.beam.bingle.core.model.PatternId
import com.beam.bingle.core.model.PatternKind
import com.beam.bingle.core.model.WinPattern
import com.beam.bingle.feature.patterns.domain.PatternRepository
import com.beam.bingle.feature.patterns.domain.PatternSaveOutcome
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import kotlin.time.Instant

internal class DefaultPatternRepository(private val dao: PatternDao) : PatternRepository {
    override fun observeCustom(): Flow<List<WinPattern>> = dao.observeLive().map { rows ->
        rows.sortedWith(compareBy<CustomPatternEntity, String>(NameOrder) { it.name }.thenBy { it.id }).mapNotNull { it.readable() }
    }

    override suspend fun customPatterns(): AppResult<List<WinPattern>> = storage { observeCustom().first() }

    override suspend fun getCustom(id: PatternId): AppResult<WinPattern?> = storage { dao.getLive(id.value)?.readable() }

    override suspend fun save(id: PatternId, name: String, shape: Set<Int>, createdAt: Instant, kind: PatternKind): PatternSaveOutcome =
        try {
            dao.save(customPatternEntity(id, name, shape, createdAt.toEpochMilliseconds(), kind))
            PatternSaveOutcome.SAVED
        } catch (e: CancellationException) {
            throw e
        } catch (e: PatternNameTakenException) {
            PatternSaveOutcome.NAME_TAKEN
        } catch (e: LuckyShapeTakenException) {
            PatternSaveOutcome.SHAPE_TAKEN
        } catch (e: PatternDeletedException) {
            PatternSaveOutcome.DELETED
        } catch (e: Exception) {
            // Not logged: there is no logger yet, and the message may contain the name (tech debt #7).
            PatternSaveOutcome.FAILED
        }

    override suspend fun activeGameCount(id: PatternId): AppResult<Int> = storage { dao.countActiveGamesUsing(id.value) }

    override suspend fun delete(id: PatternId, at: Instant): AppResult<Boolean> = storage { dao.delete(id.value, at.toEpochMilliseconds()) }

    private suspend fun <T> storage(block: suspend () -> T): AppResult<T> =
        try {
            AppResult.Success(block())
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            // Not logged: there is no logger yet, and the message may contain a name (tech debt #7).
            AppResult.Failure(AppError.Storage)
        }
}

// A row the app didn't write can't be shown or edited; leaving it out keeps the rest of the library usable,
// as Play's catalog does. Not logged: there is no logger yet (tech debt #7).
private fun CustomPatternEntity.readable(): WinPattern? = try {
    toWinPattern()
} catch (e: IllegalArgumentException) {
    null
}
