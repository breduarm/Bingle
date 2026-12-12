package com.beam.bingle.feature.games.presentation

import com.beam.bingle.core.model.Game
import kotlinx.datetime.LocalDate

/** One row on Home. [id] is a plain String so Swift can read it (a `GameId` reaches Swift as an opaque value). */
data class GameRow(val id: String, val nickname: String, val date: LocalDate)

internal fun Game.toRow(): GameRow = GameRow(id = id.value, nickname = nickname, date = date)
