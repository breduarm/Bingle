package com.beam.bingle.feature.games.domain

import com.beam.bingle.core.model.Game
import kotlinx.coroutines.flow.Flow

internal class ObserveActiveGamesUseCase(private val repository: GameRepository) {
    operator fun invoke(): Flow<List<Game>> = repository.observeActiveGames()
}
