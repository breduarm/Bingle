package com.beam.bingle.core.database

import androidx.room.ColumnInfo
import androidx.room.Entity
import androidx.room.ForeignKey

/**
 * A copy of a custom Pattern as it was when its Game was finished (spec 005 AC-26), written by
 * [PlayDao.finishGame]. Later edits and deletes never reach it. Built-ins never change, so they need none.
 */
@Entity(
    tableName = "finished_game_patterns",
    primaryKeys = ["gameId", "patternId"],
    foreignKeys = [
        ForeignKey(entity = GameEntity::class, parentColumns = ["id"], childColumns = ["gameId"], onDelete = ForeignKey.CASCADE),
    ],
)
public data class FinishedGamePatternEntity(
    val gameId: String,
    val patternId: String,
    val name: String,
    val cells: String,
    @ColumnInfo(defaultValue = "0") val isLucky: Boolean = false,
)
