package com.beam.bingle.core.database

import androidx.room.Entity
import androidx.room.ForeignKey

/**
 * A Pattern being played in a Game's round (spec 003 AC-4 to AC-9).
 *
 * @property patternId a built-in's stable id, or a custom Pattern's id (spec 005). No foreign key:
 *   built-in Patterns are code, not rows.
 */
@Entity(
    tableName = "active_patterns",
    primaryKeys = ["gameId", "patternId"],
    foreignKeys = [
        ForeignKey(entity = GameEntity::class, parentColumns = ["id"], childColumns = ["gameId"], onDelete = ForeignKey.CASCADE),
    ],
)
public data class ActivePatternEntity(
    val gameId: String,
    val patternId: String,
)
