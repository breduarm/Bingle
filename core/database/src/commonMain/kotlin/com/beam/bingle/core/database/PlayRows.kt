package com.beam.bingle.core.database

/**
 * One consistent read of a Game's play state ([PlayDao.loadPlay]). Cards are in list order, Calls in call order.
 *
 * @property isFinished the Game was finished (spec 004): nothing in it can change any more.
 */
public data class PlayRows(
    val cards: List<CardEntity>,
    val calls: List<CallEntity>,
    val activePatternIds: List<String>,
    val wins: List<WinEntity>,
    val isFinished: Boolean = false,
)
