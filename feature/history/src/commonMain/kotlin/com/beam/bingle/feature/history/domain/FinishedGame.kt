package com.beam.bingle.feature.history.domain

import com.beam.bingle.core.model.BingoCard
import com.beam.bingle.core.model.Game
import com.beam.bingle.core.model.PatternId
import com.beam.bingle.core.model.Win

/** A History row (spec 004 AC-11). */
internal data class FinishedGameSummary(val game: Game, val winCount: Int)

/**
 * Everything kept of a finished Game (spec 004 AC-6). It never changes, so it is read once.
 *
 * @property cards every Card, Drafts included, in list order (so "Card N" matches Game detail).
 * @property calls in the order called.
 */
internal data class FinishedGame(
    val game: Game,
    val cards: List<BingoCard>,
    val calls: List<Int>,
    val activePatterns: Set<PatternId>,
    val wins: List<Win>,
)
