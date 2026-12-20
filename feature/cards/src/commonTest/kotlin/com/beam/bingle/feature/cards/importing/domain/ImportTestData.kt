package com.beam.bingle.feature.cards.importing.domain

import com.beam.bingle.core.model.CardKind
import com.beam.bingle.core.model.CardLayout
import com.beam.bingle.core.model.Cell
import com.beam.bingle.core.model.PatternId
import com.beam.bingle.core.model.PatternKind
import com.beam.bingle.core.model.PatternName
import com.beam.bingle.core.model.WinPattern

/** The regular built-ins' names as the app shows them, in BuiltInPattern order. */
internal val BUILT_IN_NAMES = listOf("Single line", "Four corners", "X", "Blackout")

internal val PAGE_BOX = Box(0f, 0f, 100f, 100f)

/**
 * A card as read, from five rows of five tokens: an Int is a number, "c12" a number to check, "F" the FREE center,
 * "." blank, "x" unreadable.
 */
internal fun parsed(vararg rows: String, serial: String? = null, page: Int = 1): ParsedCard {
    val tokens = rows.flatMap { it.trim().split(Regex("\\s+")) }
    require(tokens.size == CardLayout.CELL_COUNT) { "25 tokens" }
    return ParsedCard(
        cells = tokens.map { token ->
            when {
                token == "F" -> ReadCell(Cell.Free)
                token == "." -> ReadCell(Cell.Empty)
                token == "x" -> ReadCell(Cell.Empty, ReadFlag.UNREADABLE)
                token.startsWith("c") -> ReadCell(Cell.Number(token.drop(1).toInt()), ReadFlag.CHECK)
                else -> ReadCell(Cell.Number(token.toInt()))
            }
        },
        serial = serial,
        page = page,
        bounds = PAGE_BOX,
    )
}

/** Sample pdfs/002 card 0125765: a full regular card. */
internal val FULL = arrayOf(
    "5 27 32 58 73",
    "6 23 43 51 68",
    "10 18 F 57 64",
    "7 19 38 47 70",
    "14 17 42 49 71",
)

/** Sample pdfs/002 card 0064902: the built-in lucky "=". */
internal val EQUALS = arrayOf(
    ". . . . .",
    "15 19 44 58 72",
    ". . F . .",
    "5 28 43 53 63",
    ". . . . .",
)

/** Only row 2 numbered: no lucky built-in has it, and the regular "Single line" does. */
internal val ROW_TWO = arrayOf(
    ". . . . .",
    "15 19 44 58 72",
    ". . F . .",
    ". . . . .",
    ". . . . .",
)

/** Only B1, I1 and N1: no Pattern has this shape. */
internal val CORNER = arrayOf(
    "3 20 33 . .",
    ". . . . .",
    ". . F . .",
    ". . . . .",
    ". . . . .",
)

internal fun luckyPattern(id: String, name: String, shape: Set<Int>) =
    WinPattern(PatternId(id), PatternName.Custom(name), listOf(shape), PatternKind.LUCKY)

internal fun regularPattern(id: String, name: String, shape: Set<Int>) =
    WinPattern(PatternId(id), PatternName.Custom(name), listOf(shape), PatternKind.REGULAR)

internal fun ImportedCard.cell(row: Int, column: Int): Cell = layout.cells[(row - 1) * 5 + (column - 1)]

internal fun ImportedCard.flag(row: Int, column: Int): ReadFlag? = flags[(row - 1) * 5 + (column - 1)]

internal val ImportedCard.isLucky: Boolean get() = kind == CardKind.LUCKY_NUMBERS
