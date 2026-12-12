package com.beam.bingle.feature.games.data

import com.beam.bingle.core.database.GameEntity
import com.beam.bingle.core.model.Game
import com.beam.bingle.core.model.GameId
import kotlinx.datetime.LocalDate
import kotlin.time.Instant

internal fun Game.toEntity(): GameEntity = GameEntity(
    id = id.value,
    nickname = nickname,
    date = date.toString(),
    createdAtEpochMs = createdAt.toEpochMilliseconds(),
)

internal fun GameEntity.toGame(): Game = Game(
    id = GameId(id),
    nickname = nickname,
    date = LocalDate.parse(date),
    createdAt = Instant.fromEpochMilliseconds(createdAtEpochMs),
)
