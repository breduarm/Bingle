package com.beam.bingle.feature.play.domain

import com.beam.bingle.core.model.BingoCard
import com.beam.bingle.core.model.PatternId
import com.beam.bingle.core.model.Win

/**
 * Everything Play reads for one Game.
 *
 * @property cards every Card of the Game, Drafts included, in list order (so "Card N" matches Game detail).
 * @property calls in the order called.
 * @property isFinished the Game was finished (spec 004): Play writes nothing to it any more.
 */
internal data class PlaySnapshot(
    val cards: List<BingoCard>,
    val calls: List<Int>,
    val activePatterns: Set<PatternId>,
    val wins: List<Win>,
    val isFinished: Boolean = false,
)
