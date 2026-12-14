package com.beam.bingle.feature.play.domain

import com.beam.bingle.core.model.BuiltInPattern
import com.beam.bingle.core.model.WinPattern
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flowOf

/** Spec 003 offers only the built-in Patterns; spec 005 replaces this with built-in plus custom ones. */
internal class BuiltInPatternCatalog : PatternCatalog {
    override fun observePatterns(): Flow<List<WinPattern>> = flowOf(BuiltInPattern.entries.map { it.pattern })
}
