package com.beam.bingle.ui.i18n

import com.beam.bingle.feature.patterns.domain.BuiltInPatternNameCatalog
import java.io.File
import javax.xml.parsers.DocumentBuilderFactory
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue
import kotlin.test.fail
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonElement
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive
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

    // iOS (step 11b): the String Catalog and the Info.plist catalog.
    private val catalog = readCatalog(File(root, "iosApp/iosApp/Localizable.xcstrings"))

    @Test
    fun `the String Catalog is read`() {
        assertTrue(catalog.size > 100, "Localizable.xcstrings not found or empty")
    }

    @Test
    fun `every String Catalog key has translated Spanish`() {
        val missing = catalog.filter { (_, langs) ->
            val es = langs["es"]
            es == null || es.isEmpty() || es.values.any { it.state != "translated" || it.value.isBlank() }
        }.keys
        assertTrue(missing.isEmpty(), "No translated Spanish for: $missing")
    }

    @Test
    fun `every String Catalog key is a string or a plural in both languages`() {
        val differ = catalog.filter { (_, langs) ->
            val es = langs["es"] ?: return@filter false
            val en = langs["en"] ?: return@filter true // a key with no English is reported here
            (en.keys == setOf(SINGLE)) != (es.keys == setOf(SINGLE))
        }.keys
        assertTrue(differ.isEmpty(), "String in one language, plural in the other: $differ")
        val broken = catalog.filter { (_, langs) -> langs["es"]?.let { it.keys != setOf(SINGLE) && !it.keys.containsAll(listOf("one", "other")) } == true }.keys
        assertTrue(broken.isEmpty(), "Plurals without one and other: $broken")
    }

    @Test
    fun `String Catalog placeholders match`() {
        val broken = catalog.filter { (_, langs) ->
            val expected = (langs["en"] ?: return@filter true).values.map { iosPlaceholders(it.value) }.maxBy { it.size }
            langs["es"].orEmpty().any { (quantity, unit) ->
                val actual = iosPlaceholders(unit.value)
                actual != expected && !(quantity == "one" && actual.isEmpty())
            }
        }.keys
        assertTrue(broken.isEmpty(), "Placeholders differ from English: $broken")
    }

    @Test
    fun `built-in pattern names in the String Catalog match the catalog`() {
        val keys = listOf("pattern_single_line", "pattern_four_corners", "pattern_x", "pattern_blackout")
        val shown = listOf("en", "es").flatMap { lang -> keys.map { catalog[it]?.get(lang)?.get(SINGLE)?.value ?: fail("No $lang for $it") } }
        assertEquals(BuiltInPatternNameCatalog.all, shown)
    }

    @Test
    fun `the iOS app name has Spanish`() {
        val names = readCatalog(File(root, "iosApp/iosApp/InfoPlist.xcstrings"))["CFBundleDisplayName"] ?: fail("No CFBundleDisplayName in InfoPlist.xcstrings")
        assertEquals("Bingle", names["en"]?.get(SINGLE)?.value)
        assertEquals("Binguerito", names["es"]?.get(SINGLE)?.value)
    }

    // AC-7: the same Spanish on both platforms. iOS keys are the Compose key plus its format ("play_call %@ %d").
    @Test
    fun `iOS and Android Spanish are the same`() {
        // import_camera_permission_body: each platform names its own Settings path (spec 006 AC-8).
        val iosOnly = setOf("play_board_call_hint", "play_board_remove_hint", "play_card_open_hint", "import_camera_permission_body")
        val differ = catalog.mapNotNull { (key, langs) ->
            val base = key.substringBefore(' ')
            if (base in iosOnly) return@mapNotNull null
            val android = spanish[base] ?: return@mapNotNull "$key (no Compose key $base)"
            val ios = langs["es"].orEmpty().mapValues { normalized(it.value.value) }
            key.takeIf { ios != android.mapValues { normalized(it.value) } }
        }
        assertTrue(differ.isEmpty(), "Spanish differs between iOS and Android: $differ")
    }

    private class CatalogUnit(val state: String, val value: String)

    private companion object {
        const val SINGLE = "_"
        val PLACEHOLDER = Regex("""%(\d+\$)?[sd]""")
        val IOS_PLACEHOLDER = Regex("""%(\d+\$)?(@|lld|ld|d)""")

        /** One spelling for both platforms' placeholders, and real line breaks: "%1$s" and "%@" become "%@", "%1$d" "%d". */
        fun normalized(text: String): String = text
            .replace(Regex("""%(\d+\$)?(s|@)"""), "%@")
            .replace(Regex("""%(\d+\$)?(lld|ld|d)"""), "%d")
            .replace("\\n", "\n")

        fun iosPlaceholders(text: String): List<String> = IOS_PLACEHOLDER.findAll(text).map { it.value }.sorted().toList()

        /** key → language → quantity (or [SINGLE]) → unit. A missing file reads as empty. */
        fun readCatalog(file: File): Map<String, Map<String, Map<String, CatalogUnit>>> {
            if (!file.exists()) return emptyMap()
            val strings = Json.parseToJsonElement(file.readText()).jsonObject.getValue("strings").jsonObject
            return strings.mapValues { (_, entry) ->
                val localizations = entry.jsonObject["localizations"]?.jsonObject ?: return@mapValues emptyMap()
                localizations.mapValues { (_, loc) ->
                    val o = loc.jsonObject
                    val plural = o["variations"]?.jsonObject?.get("plural")?.jsonObject
                    val substituted = substitutedPlural(o)
                    when {
                        plural != null -> plural.mapValues { (_, v) -> unit(v) }
                        substituted != null -> substituted
                        else -> mapOf(SINGLE to unit(loc))
                    }
                }
            }
        }

        /**
         * A plural chosen by one argument while another fills the text ("%#@total@", with "%2$@ added" per quantity): read
         * as that plural, each quantity's text put in place of the variable, so it is checked like any other plural.
         */
        private fun substitutedPlural(localization: JsonObject): Map<String, CatalogUnit>? {
            val substitutions = localization["substitutions"]?.jsonObject ?: return null
            val (name, substitution) = substitutions.entries.singleOrNull() ?: return null
            val plural = substitution.jsonObject["variations"]?.jsonObject?.get("plural")?.jsonObject ?: return null
            val outer = unit(localization)
            return plural.mapValues { (_, v) ->
                val inner = unit(v)
                CatalogUnit(inner.state, outer.value.replace("%#@$name@", inner.value))
            }
        }

        private fun unit(element: JsonElement): CatalogUnit {
            val su = element.jsonObject.getValue("stringUnit").jsonObject
            return CatalogUnit(su.getValue("state").jsonPrimitive.content, su.getValue("value").jsonPrimitive.content)
        }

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
