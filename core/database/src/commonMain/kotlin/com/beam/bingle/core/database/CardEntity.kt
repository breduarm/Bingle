package com.beam.bingle.core.database

import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index
import androidx.room.PrimaryKey

/**
 * One Card of a Game. A Card is always read and written whole, so its Cells share one column.
 *
 * @property cells 25 comma-separated tokens, row-major: "" empty, "F" FREE, digits for a number
 *   (any 0–99, so a Draft keeps out-of-range values exactly as typed). `CardMapper.kt` owns the encoding.
 * @property createdAtEpochMs when the Card was first saved; orders the list and is kept on edit.
 */
@Entity(
    tableName = "cards",
    foreignKeys = [
        ForeignKey(entity = GameEntity::class, parentColumns = ["id"], childColumns = ["gameId"], onDelete = ForeignKey.CASCADE),
    ],
    indices = [Index("gameId")],
)
public data class CardEntity(
    @PrimaryKey val id: String,
    val gameId: String,
    val label: String?,
    val cells: String,
    val createdAtEpochMs: Long,
)
