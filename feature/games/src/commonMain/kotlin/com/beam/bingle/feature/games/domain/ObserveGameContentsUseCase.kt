package com.beam.bingle.feature.games.domain

import com.beam.bingle.core.model.GameId
import kotlinx.coroutines.flow.Flow

/** What a Game holds, kept current (spec 009 AC-5). Fails on a storage error; collectors must catch it. */
internal class ObserveGameContentsUseCase(private val repository: GameRepository) {
    operator fun invoke(id: GameId): Flow<GameContents> = repository.observeContents(id)
}
