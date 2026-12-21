package com.beam.bingle.core.model

/** Builds a layout from five rows of five: an Int is a number, "F" is FREE, "?" is Missing, null is empty. */
internal fun layoutOf(vararg rows: List<Any?>): CardLayout {
    require(rows.size == 5) { "5 rows" }
    return CardLayout(
        rows.flatMap { row ->
            require(row.size == 5) { "5 cells per row" }
            row.map { token ->
                when (token) {
                    null -> Cell.Empty
                    "F" -> Cell.Free
                    "?" -> Cell.Missing
                    is Int -> Cell.Number(token)
                    else -> error("bad token $token")
                }
            }
        },
    )
}

/** A valid standard card: 24 numbers, FREE center. Columns are deliberately not sorted. */
internal fun standardRows(): Array<List<Any?>> = arrayOf(
    listOf(14, 16, 31, 46, 61),
    listOf(3, 17, 32, 47, 62),
    listOf(11, 18, "F", 48, 63),
    listOf(1, 19, 33, 49, 64),
    listOf(7, 20, 34, 50, 65),
)

internal fun index(row: Int, column: Int): Int = row * 5 + column
