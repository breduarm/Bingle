package com.beam.bingle.core.database

import androidx.room.Entity
import androidx.room.PrimaryKey

/**
 * @property date ISO-8601 calendar date (`yyyy-MM-dd`), so text order is date order for years
 *   0000-9999 (the platform date pickers stay inside that range).
 * @property finishedAtEpochMs null while the Game is active; set by spec 004 (finish game).
 */
@Entity(tableName = "games")
public data class GameEntity(
    @PrimaryKey val id: String,
    val nickname: String,
    val date: String,
    val createdAtEpochMs: Long,
    val finishedAtEpochMs: Long? = null,
)
