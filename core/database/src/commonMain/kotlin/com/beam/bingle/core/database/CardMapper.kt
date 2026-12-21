package com.beam.bingle.core.database

import com.beam.bingle.core.model.BingoCard
import com.beam.bingle.core.model.CardId
import com.beam.bingle.core.model.CardKind
import com.beam.bingle.core.model.CardLayout
import com.beam.bingle.core.model.Cell
import com.beam.bingle.core.model.GameId
import kotlin.time.Instant

private const val FREE_TOKEN = "F"
private const val MISSING_TOKEN = "?"
private const val SEPARATOR = ","

/** 25 tokens, row-major: "" empty, "F" FREE, "?" missing, digits for a number (see [CardEntity.cells]). */
internal fun encodeCells(layout: CardLayout): String = layout.cells.joinToString(SEPARATOR) { cell ->
    when (cell) {
        Cell.Empty -> ""
        Cell.Free -> FREE_TOKEN
        Cell.Missing -> MISSING_TOKEN
        is Cell.Number -> cell.value.toString()
    }
}

/** @throws IllegalArgumentException when the column wasn't written by [encodeCells]. */
internal fun decodeCells(encoded: String): CardLayout = CardLayout(
    encoded.split(SEPARATOR).map { token ->
        when {
            token.isEmpty() -> Cell.Empty
            token == FREE_TOKEN -> Cell.Free
            token == MISSING_TOKEN -> Cell.Missing
            else -> Cell.Number(requireNotNull(token.toIntOrNull()) { "not a cell token" })
        }
    },
)

/** Used by every feature that stores or reads Cards, so the Cells encoding exists once. */
public fun BingoCard.toEntity(): CardEntity = CardEntity(
    id = id.value,
    gameId = gameId.value,
    label = label,
    cells = encodeCells(layout),
    createdAtEpochMs = createdAt.toEpochMilliseconds(),
    isLucky = kind == CardKind.LUCKY_NUMBERS,
)

/** @throws IllegalArgumentException when the row's Cells were not written by [toEntity]. */
public fun CardEntity.toCard(): BingoCard = BingoCard(
    id = CardId(id),
    gameId = GameId(gameId),
    label = label,
    layout = decodeCells(cells),
    createdAt = Instant.fromEpochMilliseconds(createdAtEpochMs),
    kind = if (isLucky) CardKind.LUCKY_NUMBERS else CardKind.REGULAR,
)
