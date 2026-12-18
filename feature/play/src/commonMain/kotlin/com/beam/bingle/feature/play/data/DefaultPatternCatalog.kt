package com.beam.bingle.feature.play.data

import com.beam.bingle.core.common.NameOrder
import com.beam.bingle.core.database.CustomPatternEntity
import com.beam.bingle.core.database.PatternDao
import com.beam.bingle.core.database.toWinPattern
import com.beam.bingle.core.model.BuiltInPattern
import com.beam.bingle.core.model.LuckyBuiltInPattern
import com.beam.bingle.core.model.PatternKind
import com.beam.bingle.core.model.WinPattern
import com.beam.bingle.feature.play.domain.PatternCatalog
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

/**
 * The built-ins in their fixed order, then the live custom Patterns by name (spec 005 AC-3, AC-27); then the lucky
 * built-ins and the custom lucky Patterns by name (spec 014 AC-15, AC-29a). It emits on
 * every edit or delete, so Play re-checks its wins at once (AC-23). Deleted Patterns are left out: their wins
 * stay, since [com.beam.bingle.feature.play.domain.PlayRules.reconcile] keeps wins of a Pattern it doesn't know.
 */
internal class DefaultPatternCatalog(private val patternDao: PatternDao) : PatternCatalog {
    private val builtIns = BuiltInPattern.entries.map { it.pattern }

    private val luckyBuiltIns = LuckyBuiltInPattern.entries.map { it.pattern }

    override fun observePatterns(): Flow<List<WinPattern>> = patternDao.observeLive().map { rows ->
        val custom = rows
            .sortedWith(compareBy<CustomPatternEntity, String>(NameOrder) { it.name }.thenBy { it.id })
            .mapNotNull { it.readable() }
        val (lucky, regular) = custom.partition { it.kind == PatternKind.LUCKY }
        builtIns + regular + luckyBuiltIns + lucky
    }

    // A row the app didn't write can't be played; leaving it out keeps every other Pattern playable.
    // Not logged: there is no logger yet (tech debt #7).
    private fun CustomPatternEntity.readable(): WinPattern? = try {
        toWinPattern()
    } catch (e: IllegalArgumentException) {
        null
    }
}
