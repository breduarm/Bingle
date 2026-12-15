package com.beam.bingle.ui.i18n

import com.beam.bingle.feature.patterns.domain.BuiltInPatternNameCatalog
import java.io.File
import javax.xml.parsers.DocumentBuilderFactory
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue
import kotlin.test.fail
import org.w3c.dom.Element

/**
 * Spec 011: every text the app supplies has a Spanish version, with the same values in it (AC-13, AC-18, AC-19), and the
 * built-in Pattern names match the catalog the name check uses (AC-6, Q8). Reads the string files from the source tree.
 */
class TranslationCompletenessTest {
    private val root = generateSequence(File("").absoluteFile) { it.parentFile }
        .first { File(it, "settings.gradle.kts").exists() }
    private val composeDir = File(root, "sharedUI/src/commonMain/composeResources")
    private val english = readCompose(File(composeDir, "values/strings.xml"))
    private val spanish = readCompose(File(composeDir, "values-es/strings.xml"))

    @Test
    fun `the English file is read`() {
        assertTrue(english.size > 100, "values/strings.xml not found or empty under $composeDir")
    }

    @Test
    fun `every Compose key has Spanish`() {
        val missing = english.keys.filter { key -> spanish[key].orEmpty().let { it.isEmpty() || it.values.any(String::isBlank) } }
        assertTrue(missing.isEmpty(), "No Spanish for: $missing")
    }

    @Test
    fun `Spanish has no key English lacks`() {
        val extra = spanish.keys - english.keys
        assertTrue(extra.isEmpty(), "Spanish only: $extra")
    }

    @Test
    fun `each key is a string or a plural in both languages`() {
        val isPlural = { forms: Map<String, String> -> forms.keys != setOf(SINGLE) }
        val differ = english.keys.filter { key -> spanish[key]?.let { isPlural(it) != isPlural(english.getValue(key)) } == true }
        assertTrue(differ.isEmpty(), "String in one language, plural in the other: $differ")
    }

    @Test
    fun `every Spanish plural has one and other`() {
        val plurals = english.filterValues { it.keys != setOf(SINGLE) }.keys
        val broken = plurals.filter { spanish[it]?.keys?.containsAll(listOf("one", "other")) != true }
        assertTrue(broken.isEmpty(), "Plurals without one and other: $broken")
    }

    @Test
    fun `placeholders match`() {
        val broken = english.mapNotNull { (key, forms) ->
            val expected = forms.values.map(::placeholders).maxBy { it.size }
            val actual = spanish[key] ?: return@mapNotNull null
            // Only a plural's "one" form may leave its number out ("Un cartón"); every other form keeps every value.
            key.takeIf { actual.any { (quantity, text) -> placeholders(text) != expected && !(quantity == "one" && placeholders(text).isEmpty()) } }
        }
        assertTrue(broken.isEmpty(), "Placeholders differ from English: $broken")
    }

    @Test
    fun `built-in pattern names match the catalog`() {
        val keys = listOf("pattern_single_line", "pattern_four_corners", "pattern_x", "pattern_blackout")
        val shown = keys.map { english.getValue(it).getValue(SINGLE) } + keys.map { spanish[it]?.get(SINGLE) ?: fail("No Spanish for $it") }
        assertEquals(BuiltInPatternNameCatalog.all, shown)
    }

    @Test
    fun `the app name has Spanish`() {
        val appRes = File(root, "androidApp/src/main/res")
        assertEquals("Bingle", readCompose(File(appRes, "values/strings.xml"))["app_name"]?.get(SINGLE))
        assertEquals("Binguerito", readCompose(File(appRes, "values-es/strings.xml"))["app_name"]?.get(SINGLE))
    }

    private companion object {
        const val SINGLE = "_"
        val PLACEHOLDER = Regex("""%(\d+\$)?[sd]""")

        /** "%1$d" and "%d" count the same; order matters only through the positions. */
        fun placeholders(text: String): List<String> = PLACEHOLDER.findAll(text).map { it.value }.sorted().toList()

        /** key → quantity (or [SINGLE] for a plain string) → text. */
        fun readCompose(file: File): Map<String, Map<String, String>> {
            if (!file.exists()) return emptyMap()
            val doc = DocumentBuilderFactory.newInstance().newDocumentBuilder().parse(file)
            val out = linkedMapOf<String, Map<String, String>>()
            val strings = doc.getElementsByTagName("string")
            for (i in 0 until strings.length) {
                val e = strings.item(i) as Element
                out[e.getAttribute("name")] = mapOf(SINGLE to e.textContent)
            }
            val plurals = doc.getElementsByTagName("plurals")
            for (i in 0 until plurals.length) {
                val e = plurals.item(i) as Element
                val items = e.getElementsByTagName("item")
                out[e.getAttribute("name")] = (0 until items.length).associate {
                    val item = items.item(it) as Element
                    item.getAttribute("quantity") to item.textContent
                }
            }
            return out
        }
    }
}
