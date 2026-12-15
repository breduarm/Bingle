package com.beam.bingle.feature.games.domain

/** How many Games there are, active and finished (spec 009 AC-11, AC-13). */
internal data class GameCounts(
    val active: Int,
    val finished: Int,
)
