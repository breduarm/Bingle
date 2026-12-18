package com.beam.bingle.feature.play.domain

import com.beam.bingle.core.model.WinPattern
import kotlinx.coroutines.flow.Flow

/** Every Pattern: the regular built-ins and custom ones (spec 005), then the lucky ones (spec 014). */
internal interface PatternCatalog {
    /** Regular built-ins first, in their fixed order, then custom regular, lucky built-ins and custom lucky. */
    fun observePatterns(): Flow<List<WinPattern>>
}
