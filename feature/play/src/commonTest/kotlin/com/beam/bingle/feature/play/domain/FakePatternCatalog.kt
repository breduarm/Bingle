package com.beam.bingle.feature.play.domain

import com.beam.bingle.core.model.BuiltInPattern
import com.beam.bingle.core.model.WinPattern
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.map

/** The built-ins, then [custom] in the order given. Changing [custom] emits, like an edit or delete. */
class FakePatternCatalog : PatternCatalog {
    val custom = MutableStateFlow<List<WinPattern>>(emptyList())

    override fun observePatterns(): Flow<List<WinPattern>> = custom.map { BuiltInPattern.entries.map { it.pattern } + it }
}
