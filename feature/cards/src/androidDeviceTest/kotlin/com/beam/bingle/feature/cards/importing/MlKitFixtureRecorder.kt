package com.beam.bingle.feature.cards.importing

import android.net.Uri
import android.util.Log
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import com.beam.bingle.core.common.DefaultDispatcherProvider
import com.beam.bingle.feature.cards.importing.domain.PageRead
import com.beam.bingle.feature.cards.importing.domain.TextPiece
import com.beam.bingle.feature.cards.importing.platform.AndroidImportSources
import com.beam.bingle.feature.cards.importing.platform.MlKitTextRecognizer
import kotlinx.coroutines.test.runTest
import org.json.JSONArray
import org.json.JSONObject
import org.junit.Assert.assertEquals
import org.junit.Test
import org.junit.runner.RunWith
import java.io.File
import kotlin.math.roundToInt
import kotlin.time.Duration.Companion.minutes

private val samples = mapOf(
    "pdfs/001-scan-4-per-sheet-3-pages" to "card.pdf",
    "pdfs/002-scan-4-per-sheet-with-lucky-8-pages" to "card.pdf",
    "photos/001-screen-photo-regular" to "card.heic",
    "photos/002-screen-photo-lucky" to "card.heic",
)

/**
 * Records the ML Kit fixtures of the sample tests (plan 006): every sample file goes through the real Android reading
 * (PdfRenderer or ImageDecoder, the shared cleaning, ML Kit), and each read is written as a fixture. Run it by hand on a
 * device or emulator; Gradle copies what it writes back to the build folder. Then copy them into the test resources:
 *
 * ```
 * ./gradlew :feature:cards:connectedAndroidDeviceTest
 * cp -R feature/cards/build/outputs/connected_android_test_additional_output/<task>/<device>/ocr/. \
 *   feature/cards/src/commonTest/resources/ocr/
 * ```
 * Then run the sample tests and review the change in the fixtures and the scores before committing.
 */
@RunWith(AndroidJUnit4::class)
class MlKitFixtureRecorder {
    private val context = InstrumentationRegistry.getInstrumentation().targetContext
    private val recognizer = MlKitTextRecognizer(DefaultDispatcherProvider)

    @Test
    fun recordEverySample() = runTest(timeout = 10.minutes) {
        // AGP's additional test output: Gradle pulls this folder into build/outputs after the run.
        val pulled = requireNotNull(InstrumentationRegistry.getArguments().getString("additionalTestOutputDir")) { "run through Gradle" }
        val out = File(pulled, "ocr")
        samples.forEach { (sample, file) ->
            val copy = File(context.cacheDir, "$sample/$file".replace('/', '_'))
            copy.outputStream().use { output ->
                requireNotNull(javaClass.classLoader?.getResourceAsStream("$sample/$file")) { "no $sample/$file in the test resources" }.use { it.copyTo(output) }
            }
            val uri = Uri.fromFile(copy)
            val resolver = context.contentResolver
            val source = if (file.endsWith(".pdf")) {
                AndroidImportSources.pdf(resolver, uri, DefaultDispatcherProvider)
            } else {
                AndroidImportSources.photos(resolver, listOf(uri), DefaultDispatcherProvider)
            }
            try {
                for (index in 0 until source.pageCount) {
                    val page = source.page(index)
                    assertEquals("$sample page ${index + 1} is upright", true, page.height > page.width)
                    PageRead.entries.forEach { read ->
                        val target = File(out, "$sample/mlkit/page-${index + 1}-${read.name.lowercase()}.json")
                        target.parentFile?.mkdirs()
                        target.writeText(jsonOf(recognizer.read(read.of(page))))
                    }
                }
            } finally {
                source.close()
                copy.delete()
            }
            Log.i("MlKitFixtureRecorder", "recorded $sample into $out")
        }
    }

    /** As the iOS recordings: one piece per line, top to bottom. */
    private fun jsonOf(pieces: List<TextPiece>): String {
        val lines = pieces.sortedWith(compareBy({ it.box.top }, { it.box.left })).map { piece ->
            JSONObject()
                .put("text", piece.text)
                .put("box", JSONArray(listOf(piece.box.left, piece.box.top, piece.box.right, piece.box.bottom).map { (it * 10).roundToInt() / 10.0 }))
                .apply { piece.confidence?.let { put("confidence", (it * 1000).roundToInt() / 1000.0) } }
                .toString()
        }
        return "{\"pieces\": [\n" + lines.joinToString(",\n") { "  $it" } + "\n]}\n"
    }
}
