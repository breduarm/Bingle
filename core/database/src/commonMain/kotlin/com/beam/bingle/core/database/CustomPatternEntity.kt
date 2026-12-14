package com.beam.bingle.core.database

import androidx.room.Entity
import androidx.room.PrimaryKey

/**
 * A custom Pattern (spec 005): a name and one shape. Built-in Patterns are code, not rows.
 *
 * @property cells the shape: sorted cell indices, row-major, comma-separated (see `PatternMapper.kt`).
 * @property deletedAtEpochMs set when the user deleted it. The row stays, so the wins it already has keep
 *   their name and shape (AC-25); it leaves the library, the picker and every unfinished Game.
 */
@Entity(tableName = "custom_patterns")
public data class CustomPatternEntity(
    @PrimaryKey val id: String,
    val name: String,
    val cells: String,
    val createdAtEpochMs: Long,
    val deletedAtEpochMs: Long? = null,
)
