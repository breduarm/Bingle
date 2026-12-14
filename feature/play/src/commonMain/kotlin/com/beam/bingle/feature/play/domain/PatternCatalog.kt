package com.beam.bingle.feature.play.domain

import com.beam.bingle.core.model.WinPattern
import kotlinx.coroutines.flow.Flow

/** The Patterns a round can use: the built-ins now, plus custom ones once spec 005 ships. */
internal interface PatternCatalog {
    /** Built-ins first, in their fixed order. */
    fun observePatterns(): Flow<List<WinPattern>>
}
