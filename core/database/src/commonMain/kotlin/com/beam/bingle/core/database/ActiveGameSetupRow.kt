package com.beam.bingle.core.database

import androidx.room.Embedded

/**
 * An active Game with what decides its setup step (spec 012 AC-15): its Cards, Drafts included, and its active
 * Patterns ([GameDao.observeActiveWithSetup]).
 */
public data class ActiveGameSetupRow(
    @Embedded val game: GameEntity,
    val cardCount: Int,
    val activePatternCount: Int,
)
