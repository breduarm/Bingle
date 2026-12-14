package com.beam.bingle.core.model

/** The US 75-ball validation rules (docs/references/bingo-rules-us-75.md). Pure. */
public object CardRules {
    /** @param ignoring Cells still being typed, which are not judged yet (spec 002 AC-21, AC-22). */
    public fun validate(layout: CardLayout, ignoring: Set<Int> = emptySet()): CardValidation {
        val cells = layout.cells
        val shownFlags = flagsFor(cells, ignoring)
        val allFlags = if (ignoring.isEmpty()) shownFlags else flagsFor(cells, ignoring = emptySet())
        return CardValidation(
            flags = shownFlags,
            emptyCells = cells.indices.filter { cells[it] == Cell.Empty }.toSet(),
            numberCount = cells.count { it is Cell.Number },
            fullyJudgedFlagCount = allFlags.size,
            centerIsFree = cells[CardLayout.CENTER] == Cell.Free,
        )
    }

    /**
     * Every empty Cell made FREE; numbers and FREE Cells are untouched (spec 008 AC-11). A Card that is saved,
     * not kept as a Draft, is judged and stored this way, so a lucky-numbers card needs only its numbers typed.
     */
    public fun withEmptyAsFree(layout: CardLayout): CardLayout =
        if (layout.cells.none { it == Cell.Empty }) layout else CardLayout(layout.cells.map { if (it == Cell.Empty) Cell.Free else it })

    /**
     * The kind the layout makes once every non-FREE Cell holds a number, judged by its FREE Cells
     * alone. It lets the Card editor's tag follow the layout live (spec 002 AC-26). Null when every
     * Cell is FREE. On a valid Card it equals [CardValidation.kind].
     */
    public fun prospectiveKind(layout: CardLayout): CardKind? =
        kindFor(
            nonFreeCount = layout.cells.count { it != Cell.Free },
            centerIsFree = layout.cells[CardLayout.CENTER] == Cell.Free,
        )

    /** 25 number Cells, or 24 with the center FREE, is standard; anything else with a number is lucky numbers. */
    internal fun kindFor(nonFreeCount: Int, centerIsFree: Boolean): CardKind? = when {
        nonFreeCount == 0 -> null
        nonFreeCount == CardLayout.CELL_COUNT -> CardKind.STANDARD
        nonFreeCount == CardLayout.CELL_COUNT - 1 && centerIsFree -> CardKind.STANDARD
        else -> CardKind.LUCKY_NUMBERS
    }

    private fun flagsFor(cells: List<Cell>, ignoring: Set<Int>): Map<Int, Set<CellFlag>> {
        val judged = cells.indices.filter { it !in ignoring && cells[it] is Cell.Number }
        val flags = mutableMapOf<Int, MutableSet<CellFlag>>()
        for (i in judged) {
            if ((cells[i] as Cell.Number).value !in Column.of(i).range) flags.getOrPut(i) { mutableSetOf() } += CellFlag.OUT_OF_RANGE
        }
        judged.groupBy { (cells[it] as Cell.Number).value }.values
            .filter { it.size > 1 }
            .flatten()
            .forEach { flags.getOrPut(it) { mutableSetOf() } += CellFlag.DUPLICATE }
        return flags
    }
}
