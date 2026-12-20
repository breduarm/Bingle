package com.beam.bingle.core.database

import androidx.room.ColumnInfo
import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index
import androidx.room.PrimaryKey

/**
 * One Card of a Game. A Card is always read and written whole, so its Cells share one column.
 *
 * @property cells 25 comma-separated tokens, row-major: "" empty, "F" FREE, "?" missing (spec 006, no schema change),
 *   digits for a number
 *   (any 0–99, so a Draft keeps out-of-range values exactly as typed). `CardMapper.kt` owns the encoding.
 * @property createdAtEpochMs when the Card was first saved; orders the list and is kept on edit.
 * @property isLucky a lucky numbers Card (spec 014 AC-8), set by where it was added; never changes. Since schema 5.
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
    @ColumnInfo(defaultValue = "0") val isLucky: Boolean = false,
)
