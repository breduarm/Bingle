package com.beam.bingle.feature.cards.importing

import com.beam.bingle.feature.cards.importing.domain.PageRead
import com.beam.bingle.feature.cards.importing.domain.PageReading
import com.beam.bingle.feature.cards.importing.domain.TextPiece
import kotlin.test.Test
import kotlin.test.assertTrue
import kotlin.test.fail

/** Recognizers with recorded fixtures: Vision from the iOS sample test, ML Kit recorded on a device (plan 006). */
private val engines = listOf("vision", "mlkit")

/**
 * Cells right per sample and engine now. A sample's result never gets worse without the owner's approval (spec 006
 * AC-44): raise these as the reading improves, never lower them.
 */
private val baseline = mapOf(
    "pdfs/001-scan-4-per-sheet-3-pages/vision" to 298,
    "pdfs/002-scan-4-per-sheet-with-lucky-8-pages/vision" to 796,
    "photos/001-screen-photo-regular/vision" to 98,
    "photos/002-screen-photo-lucky/vision" to 100,
    "pdfs/001-scan-4-per-sheet-3-pages/mlkit" to 300,
    "pdfs/002-scan-4-per-sheet-with-lucky-8-pages/mlkit" to 791,
    "photos/001-screen-photo-regular/mlkit" to 98,
    "photos/002-screen-photo-lucky/mlkit" to 85,
)

/**
 * Runs the owner accepted under the AC-44 target (spec 006 Q9), with the Cards of the right kind they must still reach.
 * ML Kit can't read a "15" crossed by a watermark letter on the lucky photo, so that lucky Card comes in regular, its
 * blanks flagged: its Cells then fall under 98%, and its [baseline] is their floor.
 */
private val accepted = mapOf("photos/002-screen-photo-lucky/mlkit" to 3)

/**
 * AC-44 on every platform: the recorded reads of every sample page go through the shared parser, merge and kind
 * inference, and must meet the targets.
 */
class SampleAccuracyTest {
    @Test
    fun `every sample reads to its expected cards`() {
        val runs = Samples.all.flatMap { sample -> engines.mapNotNull { engine -> pagesOf(sample, engine)?.let { Triple(sample, engine, it) } } }
        // Every run with a baseline is recorded, every page of it: a lost fixture can't hide a worse result.
        val recorded = runs.associate { (sample, engine, pages) -> "$sample/$engine" to pages.size }
        val missing = baseline.keys.filter { name -> recorded[name] != Samples.pageCounts[name.substringBeforeLast('/')] }
        assertTrue(missing.isEmpty(), "pages not recorded under ${Samples.FIXTURES}: $missing")
        val failures = runs.flatMap { (sample, engine, pages) ->
            val cards = pages.flatMapIndexed { index, reads -> PageReading.cards(reads, page = index + 1) }
            val score = Samples.score(Samples.expectedOf(sample), Samples.classify(cards))
            val name = "$sample/$engine"
            println("$name: $score")
            score.problems.forEach { println("  $it") }
            Samples.failures(name, score, baseline[name], accepted[name])
        }
        if (failures.isNotEmpty()) fail(failures.joinToString("\n"))
    }

    /** Each page's reads in [PageRead] order, or null when the engine has no recording of [sample]. */
    private fun pagesOf(sample: String, engine: String): List<List<List<TextPiece>>>? =
        generateSequence(1) { it + 1 }
            .map { page -> PageRead.entries.map { read -> readRepoFile("${Samples.FIXTURES}/${Samples.fixturePath(sample, engine, page, read)}") } }
            .takeWhile { reads -> reads.all { it != null } }
            .map { reads -> reads.map { Samples.piecesOf(requireNotNull(it)) } }
            .toList()
            .takeIf { it.isNotEmpty() }
}
