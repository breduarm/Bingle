package com.beam.bingle.feature.games.presentation

import com.beam.bingle.core.model.Game
import com.beam.bingle.feature.games.domain.SetupStep
import kotlinx.datetime.LocalDate

/**
 * One row on Home. [id] is a plain String so Swift can read it (a `GameId` reaches Swift as an opaque value).
 *
 * @property setupStep where a tap opens the Game (spec 012 AC-15, AC-16). Not shown on the row (AC-17).
 */
data class GameRow(val id: String, val nickname: String, val date: LocalDate, val setupStep: SetupStep)

internal fun Game.toRow(setupStep: SetupStep): GameRow = GameRow(id = id.value, nickname = nickname, date = date, setupStep = setupStep)
