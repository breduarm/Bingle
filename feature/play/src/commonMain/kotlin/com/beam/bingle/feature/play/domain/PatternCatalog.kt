package com.beam.bingle.feature.play.domain

import com.beam.bingle.core.model.WinPattern
import kotlinx.coroutines.flow.Flow

/** The Patterns a round can use: the built-ins, then the user's custom ones (spec 005). */
internal interface PatternCatalog {
    /** Built-ins first, in their fixed order. */
    fun observePatterns(): Flow<List<WinPattern>>
}
