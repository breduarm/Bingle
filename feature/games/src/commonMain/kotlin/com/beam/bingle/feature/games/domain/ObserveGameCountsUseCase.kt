package com.beam.bingle.feature.games.domain

import kotlinx.coroutines.flow.Flow

/** How many Games are active and how many finished, as they change (spec 009 AC-11, AC-12). */
internal class ObserveGameCountsUseCase(private val repository: GameRepository) {
    operator fun invoke(): Flow<GameCounts> = repository.observeCounts()
}
