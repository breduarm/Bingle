package com.beam.bingle.feature.cards.importing

import com.beam.bingle.core.model.CardKind
import com.beam.bingle.core.model.CardLayout
import com.beam.bingle.core.model.Cell
import com.beam.bingle.core.model.Column
import com.beam.bingle.core.model.PatternName
import com.beam.bingle.feature.cards.domain.LuckyPatternNaming
import com.beam.bingle.feature.cards.importing.domain.Box
import com.beam.bingle.feature.cards.importing.domain.ImportKind
import com.beam.bingle.feature.cards.importing.domain.ImportedCard
import com.beam.bingle.feature.cards.importing.domain.PageRead
import com.beam.bingle.feature.cards.importing.domain.ParsedCard
import com.beam.bingle.feature.cards.importing.domain.TextPiece
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.buildJsonArray
import kotlinx.serialization.json.buildJsonObject
import kotlinx.serialization.json.float
import kotlinx.serialization.json.floatOrNull
import kotlinx.serialization.json.int
import kotlinx.serialization.json.intOrNull
import kotlinx.serialization.json.jsonArray
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive
import kotlinx.serialization.json.put
import kotlin.math.roundToInt
import kotlin.test.fail

/**
 * The reference samples (docs/references/bingo-cards/README.md) and how a read of them is scored against their
 * `expected.json` for spec 006 AC-44.
 */
internal object Samples {
    const val DOCS = "docs/references/bingo-cards"
    const val FIXTURES = "feature/cards/src/commonTest/resources/ocr"

    /**
     * Where the iOS sample test writes each read of every sample page, as the app gives it to the recognizer;
     * `feature/cards/tools/record-vision-fixtures.swift` reads them into [FIXTURES].
     */
    const val PAGES = "feature/cards/build/ocr-pages"

    val all = listOf(
        "pdfs/001-scan-4-per-sheet-3-pages",
        "pdfs/002-scan-4-per-sheet-with-lucky-8-pages",
        "photos/001-screen-photo-regular",
        "photos/002-screen-photo-lucky",
    )

    /** At least this share of Cells right (AC-44). */
    private const val MIN_CELL_RATE = 0.98

    /** The fixture of one read of one page: `<engine>/page-N-<read>.json`. */
    fun fixturePath(sample: String, engine: String, page: Int, read: PageRead) = "$sample/$engine/${pageName(page, read)}.json"

    /** `page-N-<read>`, as in fixtures and recorded page images. */
    fun pageName(page: Int, read: PageRead) = "page-$page-${read.name.lowercase()}"

    /** How many pages each sample has. */
    val pageCounts = mapOf(all[0] to 3, all[1] to 8, all[2] to 1, all[3] to 1)

    /** The Cards as import shows them, with the built-in lucky Patterns only. */
    fun classify(cards: List<ParsedCard>): List<ImportedCard> {
        val library = LuckyPatternNaming.luckyLibrary(emptyList())
        return cards.mapIndexed { key, parsed -> ImportKind.classify(parsed, key, library) }
    }

    fun expectedOf(sample: String): List<ExpectedCard> {
        val text = readRepoFile("$DOCS/$sample/expected.json") ?: fail("$sample has no expected.json")
        return Json.parseToJsonElement(text).jsonObject.getValue("cards").jsonArray.map { element ->
            val card = element.jsonObject
            val columns = card.getValue("columns").jsonObject
            val byColumn = Column.entries.map { c -> columns.getValue(c.name).jsonArray.map { (it as? JsonPrimitive)?.intOrNull } }
            ExpectedCard(
                serial = (card["serial"] as? JsonPrimitive)?.takeIf { it.isString }?.content,
                page = (card["page"] as? JsonPrimitive)?.int ?: 1,
                kind = if ((card["kind"] as? JsonPrimitive)?.content == "lucky") CardKind.LUCKY_NUMBERS else CardKind.REGULAR,
                luckyPattern = (card["luckyPattern"] as? JsonPrimitive)?.takeIf { it.isString }?.content,
                cells = (0 until CardLayout.CELL_COUNT).map { byColumn[it % CardLayout.SIZE_PER_SIDE][it / CardLayout.SIZE_PER_SIDE]?.takeIf { n -> n != 0 } },
            )
        }
    }

    fun piecesOf(json: String): List<TextPiece> =
        Json.parseToJsonElement(json).jsonObject.getValue("pieces").jsonArray.map { element ->
            val piece = element.jsonObject
            val box = piece.getValue("box").jsonArray.map { it.jsonPrimitive.float }
            TextPiece(piece.getValue("text").jsonPrimitive.content, Box(box[0], box[1], box[2], box[3]), piece["confidence"]?.jsonPrimitive?.floatOrNull)
        }

    /** One piece per line, so a re-recording shows as a readable diff. */
    fun jsonOf(pieces: List<TextPiece>): String {
        val lines = pieces.sortedWith(compareBy({ it.box.top }, { it.box.left })).map { piece ->
            buildJsonObject {
                put("text", piece.text)
                put("box", buildJsonArray { listOf(piece.box.left, piece.box.top, piece.box.right, piece.box.bottom).forEach { add(JsonPrimitive((it * 10).roundToInt() / 10f)) } })
                piece.confidence?.let { put("confidence", (it * 1000).roundToInt() / 1000f) }
            }.toString()
        }
        return "{\"pieces\": [\n" + lines.joinToString(",\n") { "  $it" } + "\n]}\n"
    }

    fun score(expected: List<ExpectedCard>, actual: List<ImportedCard>): Score {
        val problems = mutableListOf<String>()
        var found = 0
        var kinds = 0
        var serials = 0
        var cells = 0
        var cellsRight = 0
        var unflagged = 0
        var rightButFlagged = 0
        expected.groupBy { it.page }.forEach { (page, onPage) ->
            val read = actual.filter { it.page == page }
            if (read.size != onPage.size) problems += "page $page: read ${read.size} cards, expected ${onPage.size}"
            onPage.zip(read).forEach { (want, got) ->
                found++
                val name = want.serial ?: "page $page card ${onPage.indexOf(want) + 1}"
                val symbol = (got.luckyPattern?.name as? PatternName.Custom)?.text
                if (got.kind == want.kind && symbol == want.luckyPattern) kinds++ else problems += "$name: read ${got.kind} $symbol, expected ${want.kind} ${want.luckyPattern}"
                if (got.label == want.serial) serials++ else problems += "$name: serial ${got.label}"
                want.cells.forEachIndexed { index, number ->
                    cells++
                    val cell = got.layout.cells[index]
                    val right = when {
                        index == CardLayout.CENTER -> cell == Cell.Free
                        number != null -> cell == Cell.Number(number)
                        want.kind == CardKind.LUCKY_NUMBERS -> cell == Cell.Free
                        else -> cell == Cell.Missing
                    }
                    if (right) {
                        cellsRight++
                        if (index in got.flags) rightButFlagged++
                    } else {
                        val at = "$name ${Column.of(index)}${index / CardLayout.SIZE_PER_SIDE + 1}: read $cell, expected ${number ?: "blank"}"
                        if (index in got.flags) problems += "$at (flagged)" else { unflagged++; problems += "$at (NOT flagged)" }
                    }
                }
            }
        }
        return Score(expected.size, found, kinds, serials, cells, cellsRight, unflagged, problems, rightButFlagged)
    }

    /**
     * Where [score] misses AC-44, or its [baseline] of Cells right. [acceptedKinds], for a run the owner accepted under the
     * target, is how many Cards of the right kind it must reach instead of all; its Cells are then held by [baseline] only.
     */
    fun failures(name: String, score: Score, baseline: Int?, acceptedKinds: Int? = null): List<String> = listOfNotNull(
        "$name: found ${score.found} of ${score.expected} cards".takeIf { score.found != score.expected },
        "$name: ${score.expected - score.kindsRight} cards of the wrong kind or lucky pattern"
            .takeIf { score.kindsRight < (acceptedKinds ?: score.expected) },
        "$name: ${score.cellsRight} of ${score.cells} cells right, under 98%".takeIf { acceptedKinds == null && score.cellRate < MIN_CELL_RATE },
        "$name: ${score.wrongUnflagged} wrong cells not flagged".takeIf { score.wrongUnflagged > 0 },
        baseline?.takeIf { score.cellsRight < it }?.let { "$name: ${score.cellsRight} cells right, worse than its baseline $it" },
    )
}

/** One Card of an `expected.json`. Cells row-major: a number, or null for the center and for a blank Cell. */
internal data class ExpectedCard(val serial: String?, val page: Int, val kind: CardKind, val luckyPattern: String?, val cells: List<Int?>)

internal data class Score(
    val expected: Int,
    val found: Int,
    val kindsRight: Int,
    val serialsRight: Int,
    val cells: Int,
    val cellsRight: Int,
    val wrongUnflagged: Int,
    val problems: List<String>,
    /** Right Cells flagged anyway: what the user checks for nothing (reported only). */
    val rightButFlagged: Int = 0,
) {
    val cellRate: Double get() = if (cells == 0) 1.0 else cellsRight.toDouble() / cells

    override fun toString(): String =
        "cards $found/$expected, kinds $kindsRight, serials $serialsRight, cells $cellsRight/$cells, wrong and not flagged $wrongUnflagged, right but flagged $rightButFlagged"
}
