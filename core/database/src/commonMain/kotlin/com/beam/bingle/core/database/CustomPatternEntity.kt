package com.beam.bingle.core.database

import androidx.room.ColumnInfo
import androidx.room.Entity
import androidx.room.PrimaryKey

/**
 * A custom Pattern (spec 005): a name and one shape. Built-in Patterns are code, not rows.
 *
 * @property cells the shape: sorted cell indices, row-major, comma-separated (see `PatternMapper.kt`).
 * @property deletedAtEpochMs set when the user deleted it. The row stays, so the wins it already has keep
 *   their name and shape (AC-25); it leaves the library, the picker and every unfinished Game.
 * @property isLucky a lucky Pattern (spec 014): won only by lucky Cards of its shape. Names are unique within a kind,
 *   and no two live lucky rows share a shape. The built-in lucky Patterns are code, so checking a name or shape
 *   against them is the use cases' job, not [PatternDao]'s. Since schema 5.
 */
@Entity(tableName = "custom_patterns")
public data class CustomPatternEntity(
    @PrimaryKey val id: String,
    val name: String,
    val cells: String,
    val createdAtEpochMs: Long,
    val deletedAtEpochMs: Long? = null,
    @ColumnInfo(defaultValue = "0") val isLucky: Boolean = false,
)
