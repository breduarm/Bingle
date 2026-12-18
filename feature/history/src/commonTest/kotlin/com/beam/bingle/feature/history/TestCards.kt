package com.beam.bingle.feature.history

import com.beam.bingle.core.model.BingoCard
import com.beam.bingle.core.model.CardId
import com.beam.bingle.core.model.CardKind
import com.beam.bingle.core.model.CardLayout
import com.beam.bingle.core.model.Cell
import com.beam.bingle.core.model.GameId
import kotlin.time.Instant

const val GAME = "g1"

/**
 * A valid standard card, columns deliberately not sorted:
 * ```
 *  B   I   N   G   O
 * 14  16  31  46  61
 *  3  17  32  47  62
 * 11  18   F  48  63
 *  1  19  33  49  64
 *  7  20  34  50  65
 * ```
 */
fun standardRows(): Array<List<Any?>> = arrayOf(
    listOf(14, 16, 31, 46, 61),
    listOf(3, 17, 32, 47, 62),
    listOf(11, 18, "F", 48, 63),
    listOf(1, 19, 33, 49, 64),
    listOf(7, 20, 34, 50, 65),
)

/** Five rows of five: an Int is a number, "F" is FREE, null is empty. */
fun layoutOf(vararg rows: List<Any?>): CardLayout = CardLayout(
    rows.flatMap { row ->
        row.map {
            when (it) {
                null -> Cell.Empty
                "F" -> Cell.Free
                is Int -> Cell.Number(it)
                else -> error("bad token $it")
            }
        }
    },
)

fun testCard(
    id: String,
    vararg rows: List<Any?> = standardRows(),
    label: String? = null,
    createdAt: Long = 0,
    game: String = GAME,
    kind: CardKind = CardKind.REGULAR,
) = BingoCard(CardId(id), GameId(game), label, layoutOf(*rows), Instant.fromEpochMilliseconds(createdAt), kind)

/** The numbers of a card's row (0-based), FREE left out. */
fun BingoCard.row(row: Int): Set<Int> =
    (0 until 5).mapNotNull { (layout.cells[row * 5 + it] as? Cell.Number)?.value }.toSet()

fun BingoCard.numbers(): Set<Int> = layout.cells.filterIsInstance<Cell.Number>().map { it.value }.toSet()
