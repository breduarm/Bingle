package com.beam.bingle.core.database

import com.beam.bingle.core.model.Game
import com.beam.bingle.core.model.GameId
import kotlinx.datetime.LocalDate
import kotlin.time.Instant

/** Shared by every feature that reads Games (games, history). */
public fun Game.toEntity(): GameEntity = GameEntity(
    id = id.value,
    nickname = nickname,
    date = date.toString(),
    createdAtEpochMs = createdAt.toEpochMilliseconds(),
    finishedAtEpochMs = finishedAt?.toEpochMilliseconds(),
)

/** @throws IllegalArgumentException when [GameEntity.date] is not an ISO date. */
public fun GameEntity.toGame(): Game = Game(
    id = GameId(id),
    nickname = nickname,
    date = LocalDate.parse(date),
    createdAt = Instant.fromEpochMilliseconds(createdAtEpochMs),
    finishedAt = finishedAtEpochMs?.let(Instant::fromEpochMilliseconds),
)
