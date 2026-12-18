package com.beam.bingle.core.database

import androidx.room.Embedded

/**
 * An active Game with what decides its setup step (spec 012 AC-15, spec 014 AC-33): its Cards, Drafts included (all
 * of them, and the lucky ones), and its active Patterns ([GameDao.observeActiveWithSetup]).
 */
public data class ActiveGameSetupRow(
    @Embedded val game: GameEntity,
    val cardCount: Int,
    val luckyCardCount: Int,
    val activePatternCount: Int,
)
