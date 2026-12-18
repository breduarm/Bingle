package com.beam.bingle.core.database

import com.beam.bingle.core.model.PatternId
import com.beam.bingle.core.model.PatternKind
import com.beam.bingle.core.model.PatternName
import com.beam.bingle.core.model.WinPattern

private const val SEPARATOR = ","

/** Sorted cell indices, comma-separated (see [CustomPatternEntity.cells]). */
internal fun encodeShape(shape: Set<Int>): String = shape.sorted().joinToString(SEPARATOR)

/** @throws IllegalArgumentException when the column wasn't written by [encodeShape]. */
internal fun decodeShape(encoded: String): Set<Int> =
    encoded.split(SEPARATOR).map { requireNotNull(it.toIntOrNull()) { "not a cell index" } }.toSet()

/** The row for a custom Pattern with one shape. Used by every module that writes custom Patterns. */
public fun customPatternEntity(
    id: PatternId,
    name: String,
    shape: Set<Int>,
    createdAtEpochMs: Long,
    kind: PatternKind = PatternKind.REGULAR,
): CustomPatternEntity = CustomPatternEntity(
    id = id.value,
    name = name,
    cells = encodeShape(shape),
    createdAtEpochMs = createdAtEpochMs,
    isLucky = kind == PatternKind.LUCKY,
)

/** @throws IllegalArgumentException when the shape was not written by [customPatternEntity]. */
public fun CustomPatternEntity.toWinPattern(): WinPattern = winPattern(id, name, cells, isLucky)

/** @throws IllegalArgumentException when the shape was not written by [PlayDao.finishGame]'s copy. */
public fun FinishedGamePatternEntity.toWinPattern(): WinPattern = winPattern(patternId, name, cells, isLucky)

private fun winPattern(id: String, name: String, cells: String, isLucky: Boolean) = WinPattern(
    id = PatternId(id),
    name = PatternName.Custom(name),
    shapes = listOf(decodeShape(cells)),
    kind = if (isLucky) PatternKind.LUCKY else PatternKind.REGULAR,
)
