package com.beam.bingle.feature.history.domain

import com.beam.bingle.core.common.AppResult
import com.beam.bingle.core.model.GameId
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.emitAll
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.map

/** See [HistoryRepository.observeFinishedGames]: collectors must catch failures. */
internal class ObserveFinishedGamesUseCase(private val repository: HistoryRepository) {
    operator fun invoke(): Flow<List<FinishedGameSummary>> = repository.observeFinishedGames()
}

/**
 * Deletes a finished Game with its Cards, Calls, wins and Pattern copies (spec 009 AC-8). All of it goes, or nothing
 * does (AC-17). Success(false) when there is no such Game.
 */
internal class DeleteFinishedGameUseCase(private val repository: HistoryRepository) {
    suspend operator fun invoke(id: GameId): AppResult<Boolean> = repository.delete(id)
}

/**
 * A finished Game: its Cards, Calls and wins read once, since they never change, with its nickname and date kept
 * current, since they can be edited (spec 008 AC-2, AC-3). Null when there is no such finished Game. The flow fails
 * on a storage error while following the Game; collectors must catch it.
 */
internal class ObserveFinishedGameUseCase(private val repository: HistoryRepository) {
    operator fun invoke(id: GameId): Flow<AppResult<FinishedGame?>> = flow {
        val loaded = repository.loadFinishedGame(id)
        val finished = (loaded as? AppResult.Success)?.value
        if (finished == null) {
            emit(loaded)
            return@flow
        }
        emitAll(
            repository.observeGame(id).map { game ->
                AppResult.Success(game?.let { finished.copy(game = finished.game.copy(nickname = it.nickname, date = it.date)) })
            },
        )
    }
}
