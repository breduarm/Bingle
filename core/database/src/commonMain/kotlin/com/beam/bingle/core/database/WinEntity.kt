package com.beam.bingle.core.database

import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index

/**
 * A Card that won a Pattern, with its winning Call (spec 003 AC-24). Once per Card and Pattern.
 *
 * Both foreign keys cascade, so the database removes a win with its Call (removing a Call, spec 010) or its Card
 * (delete, AC-32), in the same statement.
 *
 * Invariant: [gameId] is the Game of the Card [cardId]. The database can't check it without a schema
 * change, so `feature/play` builds every win from one Game's snapshot and its repository checks it.
 */
@Entity(
    tableName = "wins",
    primaryKeys = ["cardId", "patternId"],
    foreignKeys = [
        ForeignKey(entity = CardEntity::class, parentColumns = ["id"], childColumns = ["cardId"], onDelete = ForeignKey.CASCADE),
        ForeignKey(
            entity = CallEntity::class,
            parentColumns = ["gameId", "number"],
            childColumns = ["gameId", "callNumber"],
            onDelete = ForeignKey.CASCADE,
        ),
    ],
    indices = [Index(value = ["gameId", "callNumber"])],
)
public data class WinEntity(
    val gameId: String,
    val cardId: String,
    val patternId: String,
    val callNumber: Int,
)
