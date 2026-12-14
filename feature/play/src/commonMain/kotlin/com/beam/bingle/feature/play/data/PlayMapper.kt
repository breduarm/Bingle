package com.beam.bingle.feature.play.data

import com.beam.bingle.core.database.PlayRows
import com.beam.bingle.core.database.WinEntity
import com.beam.bingle.core.database.toCard
import com.beam.bingle.core.model.CardId
import com.beam.bingle.core.model.GameId
import com.beam.bingle.core.model.PatternId
import com.beam.bingle.core.model.Win
import com.beam.bingle.feature.play.domain.PlaySnapshot

internal fun PlayRows.toSnapshot(): PlaySnapshot = PlaySnapshot(
    cards = cards.map { it.toCard() },
    calls = calls.map { it.number },
    activePatterns = activePatternIds.map(::PatternId).toSet(),
    wins = wins.map { it.toWin() },
    isFinished = isFinished,
)

internal fun WinEntity.toWin(): Win = Win(CardId(cardId), PatternId(patternId), callNumber)

internal fun Win.toEntity(gameId: GameId): WinEntity = WinEntity(gameId.value, cardId.value, patternId.value, callNumber)
