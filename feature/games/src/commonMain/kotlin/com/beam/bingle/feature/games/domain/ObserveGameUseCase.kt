package com.beam.bingle.feature.games.domain

import com.beam.bingle.core.model.Game
import com.beam.bingle.core.model.GameId
import kotlinx.coroutines.flow.Flow

internal class ObserveGameUseCase(private val repository: GameRepository) {
    operator fun invoke(id: GameId): Flow<Game?> = repository.observeGame(id)
}
