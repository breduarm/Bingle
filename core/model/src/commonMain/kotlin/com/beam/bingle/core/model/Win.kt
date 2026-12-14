package com.beam.bingle.core.model

/** A Card that completed a Pattern (glossary: Bingo), with the Call that won it. Stored once per Card and Pattern. */
public data class Win(val cardId: CardId, val patternId: PatternId, val callNumber: Int)
