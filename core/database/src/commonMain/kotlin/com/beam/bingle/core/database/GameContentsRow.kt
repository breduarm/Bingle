package com.beam.bingle.core.database

/** What a Game holds, for the delete prompt (spec 009 AC-5): its Cards, Drafts included, and its Calls. */
public data class GameContentsRow(
    val cardCount: Int,
    val callCount: Int,
)
