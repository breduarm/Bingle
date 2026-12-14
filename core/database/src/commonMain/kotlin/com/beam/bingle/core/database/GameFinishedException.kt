package com.beam.bingle.core.database

/** A Play write was refused because the Game is finished (spec 004 AC-7). The transaction stores nothing. */
public class GameFinishedException(gameId: String) : IllegalStateException("Game $gameId is finished")
