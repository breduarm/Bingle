package com.beam.bingle.core.model

import kotlinx.datetime.LocalDate
import kotlin.time.Instant

/**
 * One session of bingo the user plays on a date (see the glossary).
 *
 * @property nickname trimmed, 1 to 40 user-visible characters.
 * @property date a calendar date with no time zone; it never shifts when the device time zone changes.
 * @property createdAt orders Games that share a date (spec 001 AC-3).
 * @property finishedAt when the Game was finished (spec 004), or null while it is active. A finished Game
 *   never changes again.
 */
public data class Game(
    val id: GameId,
    val nickname: String,
    val date: LocalDate,
    val createdAt: Instant,
    val finishedAt: Instant? = null,
)
