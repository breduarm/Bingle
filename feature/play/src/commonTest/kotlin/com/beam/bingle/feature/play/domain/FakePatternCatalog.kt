package com.beam.bingle.feature.play.domain

import com.beam.bingle.core.model.BuiltInPattern
import com.beam.bingle.core.model.LuckyBuiltInPattern
import com.beam.bingle.core.model.PatternKind
import com.beam.bingle.core.model.WinPattern
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.map

/**
 * The regular built-ins, then [custom] regular ones in the order given, then the lucky built-ins and [custom] lucky ones.
 * Changing [custom] emits, like an edit or delete.
 */
class FakePatternCatalog : PatternCatalog {
    val custom = MutableStateFlow<List<WinPattern>>(emptyList())

    override fun observePatterns(): Flow<List<WinPattern>> = custom.map { all ->
        val (lucky, regular) = all.partition { it.kind == PatternKind.LUCKY }
        BuiltInPattern.entries.map { it.pattern } + regular + LuckyBuiltInPattern.entries.map { it.pattern } + lucky
    }
}
