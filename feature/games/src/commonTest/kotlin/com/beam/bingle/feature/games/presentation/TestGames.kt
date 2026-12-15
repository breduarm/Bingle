package com.beam.bingle.feature.games.presentation

import com.beam.bingle.core.model.Game
import com.beam.bingle.core.model.GameId
import kotlinx.datetime.LocalDate
import kotlin.time.Instant

fun testGame(
    id: String,
    nickname: String = "Game $id",
    date: LocalDate = LocalDate(2026, 12, 12),
    createdAtMs: Long = 0,
    finishedAtMs: Long? = null,
) = Game(GameId(id), nickname, date, Instant.fromEpochMilliseconds(createdAtMs), finishedAtMs?.let(Instant::fromEpochMilliseconds))
