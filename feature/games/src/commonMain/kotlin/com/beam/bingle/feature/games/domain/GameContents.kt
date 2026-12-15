package com.beam.bingle.feature.games.domain

/** What a Game holds, for the delete prompt (spec 009 AC-5). [cardCount] includes Drafts. */
internal data class GameContents(val cardCount: Int, val callCount: Int)
