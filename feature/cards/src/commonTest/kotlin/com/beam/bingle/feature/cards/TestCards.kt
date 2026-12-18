package com.beam.bingle.feature.cards

import com.beam.bingle.core.model.BingoCard
import com.beam.bingle.core.model.CardId
import com.beam.bingle.core.model.CardKind
import com.beam.bingle.core.model.CardLayout
import com.beam.bingle.core.model.Cell
import com.beam.bingle.core.model.GameId
import kotlin.time.Instant

/** A valid standard card: 24 numbers, FREE center, columns deliberately not sorted. */
fun standardLayout(): CardLayout = layoutOf(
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

fun CardLayout.with(index: Int, cell: Cell): CardLayout = CardLayout(cells.toMutableList().also { it[index] = cell })

fun testCard(
    id: String,
    game: String = "g1",
    layout: CardLayout = standardLayout(),
    label: String? = null,
    createdAt: Long = 0,
    kind: CardKind = CardKind.REGULAR,
) = BingoCard(CardId(id), GameId(game), label, layout, Instant.fromEpochMilliseconds(createdAt), kind)
