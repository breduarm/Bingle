package com.beam.bingle.feature.cards.importing.domain

import com.beam.bingle.core.common.IdGenerator
import com.beam.bingle.core.common.PatternNameProblem
import com.beam.bingle.core.common.PatternNameRules
import com.beam.bingle.core.model.BingoCard
import com.beam.bingle.core.model.CardKind
import com.beam.bingle.core.model.CardLayout
import com.beam.bingle.core.model.CardRules
import com.beam.bingle.core.model.Cell
import com.beam.bingle.core.model.LuckyPatterns
import com.beam.bingle.core.model.PatternId
import com.beam.bingle.core.model.PatternKind
import com.beam.bingle.core.model.PatternName
import com.beam.bingle.core.model.WinPattern
import com.beam.bingle.feature.cards.domain.LuckyPatternNaming

/** What "Move to lucky numbers" did (AC-31). */
internal sealed interface LuckyMove {
    /** [card] is lucky now. [newPattern] is a lucky Pattern this import will make, or null when it uses one that exists. */
    data class Moved(val card: ImportedCard, val newPattern: WinPattern?) : LuckyMove

    /** No lucky or regular Pattern has its shape: ask for a name (spec 014 AC-12). The Card stays as it was. */
    data class NeedsName(val shape: Set<Int>) : LuckyMove

    /** The name given can't be used among lucky Patterns (spec 005 AC-12 to AC-14). The Card stays as it was. */
    data class InvalidName(val problem: PatternNameProblem) : LuckyMove

    /** [cells] couldn't be read: fix them first, so no lucky Pattern comes from a misread Card (AC-31). The Card stays. */
    data class Unreadable(val cells: Set<Int>) : LuckyMove
}

/** The review screen's rules (spec 006 AC-25 to AC-34). Pure: the session holds the state. */
internal object ImportReview {
    /** AC-26, AC-27: by key. Only Cards of the same kind are compared (spec 014 AC-10). */
    fun duplicates(cards: List<ImportedCard>, gameCards: List<BingoCard>): Map<Int, Set<Duplicate>> {
        val result = mutableMapOf<Int, MutableSet<Duplicate>>()
        for (card in cards) {
            if (gameCards.any { it.kind == card.kind && it.layout == card.stored() }) result.getOrPut(card.key) { mutableSetOf() } += Duplicate.IN_GAME
        }
        cards.groupBy { it.kind to it.stored() }.values.filter { it.size > 1 }.flatten()
            .forEach { result.getOrPut(it.key) { mutableSetOf() } += Duplicate.IN_IMPORT }
        return result
    }

    /**
     * AC-31, and a lucky Card whose shape changed in the editor (AC-30): the Card becomes lucky, its Missing and empty Cells
     * FREE, and it uses the lucky Pattern of its numbered Cells' shape, from the library ([custom], the built-ins) or from
     * [pending], else a new one named after the regular Pattern of that shape, else [name]. A Card with no number has no
     * shape, so it brings no Pattern. Refused while a Cell is flagged "Couldn't read".
     *
     * @param custom the library's custom Patterns, both kinds.
     * @param pending lucky Patterns this import will make.
     */
    @Suppress("LongParameterList") // Each is one input of the naming rule (spec 014 AC-12).
    fun asLucky(
        card: ImportedCard,
        custom: List<WinPattern>,
        pending: List<WinPattern>,
        builtInNames: List<String>,
        name: String?,
        ids: IdGenerator,
    ): LuckyMove {
        val unreadable = card.flags.filterValues { it == ReadFlag.UNREADABLE }.keys
        if (unreadable.isNotEmpty()) return LuckyMove.Unreadable(unreadable)
        val layout = CardLayout(card.layout.cells.map { if (it == Cell.Missing || it == Cell.Empty) Cell.Free else it })
        val flags = card.flags.filterValues { it == ReadFlag.CHECK }
        val moved = card.copy(layout = layout, flags = flags, kind = CardKind.LUCKY_NUMBERS)
        val shape = LuckyPatterns.shapeOf(layout)
        if (shape.isEmpty()) return LuckyMove.Moved(moved.copy(luckyPattern = null), newPattern = null)
        val library = LuckyPatternNaming.luckyLibrary(custom) + pending
        LuckyPatterns.findByShape(shape, library)?.let { return LuckyMove.Moved(moved.copy(luckyPattern = it), newPattern = null) }
        val chosen = name ?: LuckyPatternNaming.automaticName(shape, custom, library, builtInNames) ?: return LuckyMove.NeedsName(shape)
        PatternNameRules.problem(chosen, library.map { LuckyPatternNaming.textOf(it) })?.let { return LuckyMove.InvalidName(it) }
        val pattern = WinPattern(PatternId(ids.newId()), PatternName.Custom(chosen.trim()), listOf(shape), PatternKind.LUCKY)
        return LuckyMove.Moved(moved.copy(luckyPattern = pattern), newPattern = pattern)
    }

    /** AC-31a: the Card becomes regular; its FREE Cells other than the center, and any empty one, become Missing, flagged. */
    fun asRegular(card: ImportedCard): ImportedCard {
        val freed = card.layout.cells.indices.filter {
            val cell = card.layout.cells[it]
            cell == Cell.Empty || (it != CardLayout.CENTER && cell == Cell.Free)
        }
        val layout = CardLayout(card.layout.cells.mapIndexed { index, cell -> if (index in freed) Cell.Missing else cell })
        return card.copy(
            layout = layout,
            flags = card.flags + freed.associateWith { ReadFlag.MISSING },
            kind = CardKind.REGULAR,
            luckyPattern = null,
        )
    }

    /** AC-31a: only the pending lucky Patterns some Card of [cards] still uses are made. */
    fun usedPending(pending: List<WinPattern>, cards: List<ImportedCard>): List<WinPattern> {
        val used = cards.mapNotNull { it.luckyPattern?.id }.toSet()
        return pending.filter { it.id in used }
    }

    /**
     * AC-28: the editor's [layout] replaces the Card's. A read flag stays only where its Cell is unchanged: a number to
     * check that was not retyped, or a Cell still Missing. On a regular Card a Cell left empty becomes Missing, flagged
     * (AC-29): import never makes a Cell FREE that the user did not choose. On a lucky Card it is left to become FREE (AC-23).
     */
    fun withLayout(card: ImportedCard, layout: CardLayout): ImportedCard {
        val kept = card.flags.filterKeys { card.layout.cells[it] == layout.cells[it] }
        if (card.kind != CardKind.REGULAR) return card.copy(layout = layout, flags = kept)
        val emptied = layout.cells.indices.filter { layout.cells[it] == Cell.Empty }
        return card.copy(
            layout = CardLayout(layout.cells.map { if (it == Cell.Empty) Cell.Missing else it }),
            flags = kept + emptied.associateWith { ReadFlag.MISSING },
        )
    }

    /** True when "Save all" would keep it as a Draft (AC-37). */
    fun isIncomplete(card: ImportedCard): Boolean = !CardRules.validate(card.stored()).isValid

    /** AC-25: a Card to check has a read flag, a duplicate flag, or will be saved as a Draft. */
    fun summary(cards: List<ImportedCard>, duplicates: Map<Int, Set<Duplicate>>): ImportSummary = ImportSummary(
        regular = cards.count { it.kind == CardKind.REGULAR },
        lucky = cards.count { it.kind == CardKind.LUCKY_NUMBERS },
        toCheck = cards.count { it.flags.isNotEmpty() || it.key in duplicates || isIncomplete(it) },
        incomplete = cards.count { isIncomplete(it) },
    )

    /**
     * The Cells as "Save all" judges them: on a lucky Card every empty Cell is FREE (AC-23); on a regular Card it is
     * Missing, never FREE (AC-29, AC-37).
     */
    fun ImportedCard.stored(): CardLayout = when (kind) {
        CardKind.LUCKY_NUMBERS -> CardRules.withEmptyAsFree(layout)
        CardKind.REGULAR -> if (Cell.Empty !in layout.cells) layout else CardLayout(layout.cells.map { if (it == Cell.Empty) Cell.Missing else it })
    }
}
