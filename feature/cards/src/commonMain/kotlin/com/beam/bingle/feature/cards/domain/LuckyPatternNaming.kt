package com.beam.bingle.feature.cards.domain

import com.beam.bingle.core.common.PatternNameRules
import com.beam.bingle.core.model.BuiltInPattern
import com.beam.bingle.core.model.CardLayout
import com.beam.bingle.core.model.LuckyBuiltInPattern
import com.beam.bingle.core.model.PatternKind
import com.beam.bingle.core.model.PatternName
import com.beam.bingle.core.model.WinPattern

/**
 * Where a new lucky Pattern gets its name (spec 014 AC-12), shared by the Card editor's save and by import's "Move to
 * lucky numbers" (spec 006 AC-31). Pure.
 */
internal object LuckyPatternNaming {
    /** Every lucky Pattern a Card can use: the built-ins in their fixed order, then the custom lucky ones of [custom]. */
    fun luckyLibrary(custom: List<WinPattern>): List<WinPattern> =
        LuckyBuiltInPattern.entries.map { it.pattern } + custom.filter { it.kind == PatternKind.LUCKY }

    /**
     * The name a new lucky Pattern of [shape] takes on its own: the regular Pattern's of that shape, unless a lucky Pattern
     * already has that name. Null: the player must name it.
     *
     * @param builtInNames the regular built-ins' names as the app shows them, in [BuiltInPattern] order.
     */
    fun automaticName(shape: Set<Int>, custom: List<WinPattern>, luckyLibrary: List<WinPattern>, builtInNames: List<String>): String? {
        val luckyNames = luckyLibrary.map { textOf(it) }
        return regularNameOf(shape, custom, builtInNames)?.takeIf { PatternNameRules.problem(it, luckyNames) == null }
    }

    /**
     * The name of the regular Pattern, built-in or custom, with [shape] among its shapes (AC-12). A lucky Card's FREE center
     * is not one of its Cells, so a regular shape also matches without the center: 24 numbers and the center FREE is
     * "Blackout".
     */
    fun regularNameOf(shape: Set<Int>, custom: List<WinPattern>, builtInNames: List<String>): String? {
        fun WinPattern.matches() = shapes.any { it == shape || it - CardLayout.CENTER == shape }
        return BuiltInPattern.entries.withIndex().firstOrNull { (_, builtIn) -> builtIn.pattern.matches() }
            ?.let { (index, _) -> builtInNames.getOrNull(index) }
            ?: custom.firstOrNull { it.kind == PatternKind.REGULAR && it.matches() }?.let { textOf(it) }
    }

    fun textOf(pattern: WinPattern): String = (pattern.name as? PatternName.Custom)?.text.orEmpty()
}
