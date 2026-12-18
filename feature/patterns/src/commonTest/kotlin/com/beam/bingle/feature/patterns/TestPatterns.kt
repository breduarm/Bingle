package com.beam.bingle.feature.patterns

import com.beam.bingle.core.database.CustomPatternEntity

/** The built-in names as an English UI shows them. */
val BUILT_IN_NAMES: List<String> = listOf("Single line", "Four corners", "X", "Blackout")

/** Letter T: the top row and the N column. */
val LETTER_T: Set<Int> = setOf(0, 1, 2, 3, 4, 7, 12, 17, 22)

fun row(id: String, name: String, shape: Set<Int> = LETTER_T, createdAt: Long = 1, deletedAt: Long? = null, isLucky: Boolean = false) =
    CustomPatternEntity(id, name, shape.sorted().joinToString(","), createdAt, deletedAt, isLucky)
