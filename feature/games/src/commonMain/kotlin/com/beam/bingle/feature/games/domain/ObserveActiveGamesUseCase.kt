package com.beam.bingle.feature.games.domain

import kotlinx.coroutines.flow.Flow

internal class ObserveActiveGamesUseCase(private val repository: GameRepository) {
    operator fun invoke(): Flow<List<GameWithSetup>> = repository.observeActiveGames()
}
