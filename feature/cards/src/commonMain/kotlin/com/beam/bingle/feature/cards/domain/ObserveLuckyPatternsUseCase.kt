package com.beam.bingle.feature.cards.domain

import com.beam.bingle.core.model.WinPattern
import kotlinx.coroutines.flow.Flow

/** See [CardRepository.observeLuckyPatterns]: collectors must catch failures. */
internal class ObserveLuckyPatternsUseCase(private val repository: CardRepository) {
    operator fun invoke(): Flow<List<WinPattern>> = repository.observeLuckyPatterns()
}
