package com.beam.bingle.core.database

/** How many Games there are, for "Delete all games" (spec 009 AC-11, AC-13). */
public data class GameCountsRow(
    val active: Int,
    val finished: Int,
)
