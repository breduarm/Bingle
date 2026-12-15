package com.beam.bingle.core.database

import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index

/**
 * One Call of a Game (spec 003). A number is called at most once per Game, so it is part of the key.
 *
 * @property seq increasing in the order called. Removing a Call (spec 010) may leave a gap; the next Call takes the highest + 1.
 */
@Entity(
    tableName = "calls",
    primaryKeys = ["gameId", "number"],
    foreignKeys = [
        ForeignKey(entity = GameEntity::class, parentColumns = ["id"], childColumns = ["gameId"], onDelete = ForeignKey.CASCADE),
    ],
    indices = [Index(value = ["gameId", "seq"], unique = true)],
)
public data class CallEntity(
    val gameId: String,
    val number: Int,
    val seq: Int,
)
