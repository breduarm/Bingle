package com.beam.bingle.core.database

/** One consistent read of a Game's play state ([PlayDao.loadPlay]). Cards are in list order, Calls in call order. */
public data class PlayRows(
    val cards: List<CardEntity>,
    val calls: List<CallEntity>,
    val activePatternIds: List<String>,
    val wins: List<WinEntity>,
)
