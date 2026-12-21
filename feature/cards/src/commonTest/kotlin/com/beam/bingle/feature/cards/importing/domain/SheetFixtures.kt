package com.beam.bingle.feature.cards.importing.domain

import com.beam.bingle.core.model.Cell

/**
 * A synthetic sheet, laid out like the reference samples: cells 110 px apart, numbers 58 px tall, "FECHA" and a date
 * printed small in each center, "TABLA # serial" above each Card.
 */
internal class Sheet {
    val pieces = mutableListOf<TextPiece>()

    /** A Card whose top-left cell's center is at ([x], [y]). Tokens as in [parsed]: Int-like text, "." blank, "F" center. */
    fun card(x: Float, y: Float, vararg rows: String, serial: String? = null, fecha: Boolean = true) {
        val tokens = rows.flatMap { it.trim().split(Regex("\\s+")) }
        tokens.forEachIndexed { index, token ->
            val cx = x + (index % 5) * PITCH
            val cy = y + (index / 5) * PITCH
            when {
                token == "." || token == "F" -> Unit
                token.startsWith("c") -> number(token.drop(1), cx, cy, confidence = 0.3f)
                else -> number(token, cx, cy)
            }
        }
        if (fecha) {
            val cx = x + 2 * PITCH
            val cy = y + 2 * PITCH
            add("FECHA", cx, cy - 25, height = 18f)
            add("03/12/2026", cx, cy + 25, height = 15f)
        }
        if (serial != null) {
            add("TABLA", x - 20, y - 150, height = 35f)
            add("#", x + 60, y - 150, height = 35f)
            add(serial, x + 160, y - 150, height = 35f)
        }
    }

    fun number(text: String, cx: Float, cy: Float, confidence: Float = 1f) = add(text, cx, cy, height = 58f, confidence = confidence)

    fun add(text: String, cx: Float, cy: Float, height: Float, confidence: Float = 1f) {
        val width = text.length * 40f
        pieces += TextPiece(text, Box(cx - width / 2, cy - height / 2, cx + width / 2, cy + height / 2), confidence)
    }

    companion object {
        const val PITCH = 110f
    }
}

internal fun numbersOf(vararg rows: String): List<Int?> =
    rows.flatMap { it.trim().split(Regex("\\s+")) }.map { it.removePrefix("c").toIntOrNull() }

/** Sample pdfs/001, the four Cards of page 1. */
internal val CARD_A = arrayOf("4 22 41 56 75", "7 27 45 46 70", "8 19 F 60 68", "6 24 33 54 62", "12 23 42 50 69")
internal val CARD_B = arrayOf("9 28 34 60 68", "5 17 45 55 69", "1 26 F 58 66", "7 19 36 48 65", "10 21 42 56 64")
internal val CARD_C = arrayOf("3 20 36 46 62", "2 30 39 57 69", "6 27 F 58 72", "10 23 41 54 65", "12 21 37 53 66")
internal val CARD_D = arrayOf("13 17 39 46 66", "5 22 33 55 71", "1 25 F 50 72", "12 16 38 49 73", "11 20 44 52 62")


/** The four Cards of sample pdfs/001 page 1, as a sheet: 2 across, 2 down, with serials on three. */
internal fun fourCards() = Sheet().apply {
    card(150f, 500f, *CARD_A, serial = "0158077")
    card(800f, 500f, *CARD_B, serial = "0158078")
    card(150f, 1160f, *CARD_C, serial = "0158079")
    card(800f, 1160f, *CARD_D)
}

internal fun ParsedCard.numbers(): List<Int?> = cells.map { (it.cell as? Cell.Number)?.value }
