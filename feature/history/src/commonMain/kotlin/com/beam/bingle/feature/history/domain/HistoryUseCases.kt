package com.beam.bingle.feature.history.domain

import com.beam.bingle.core.common.AppResult
import com.beam.bingle.core.model.GameId
import kotlinx.coroutines.flow.Flow

/** See [HistoryRepository.observeFinishedGames]: collectors must catch failures. */
internal class ObserveFinishedGamesUseCase(private val repository: HistoryRepository) {
    operator fun invoke(): Flow<List<FinishedGameSummary>> = repository.observeFinishedGames()
}

internal class LoadFinishedGameUseCase(private val repository: HistoryRepository) {
    suspend operator fun invoke(id: GameId): AppResult<FinishedGame?> = repository.loadFinishedGame(id)
}
