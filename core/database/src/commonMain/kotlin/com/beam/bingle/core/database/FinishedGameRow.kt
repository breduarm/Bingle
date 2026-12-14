package com.beam.bingle.core.database

import androidx.room.Embedded

/** A finished Game and how many wins it has ([GameDao.observeFinished]). */
public data class FinishedGameRow(
    @Embedded val game: GameEntity,
    val winCount: Int,
)
