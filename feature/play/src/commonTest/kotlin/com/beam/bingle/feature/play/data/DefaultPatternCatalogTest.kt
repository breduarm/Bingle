package com.beam.bingle.feature.play.data

import com.beam.bingle.core.database.CustomPatternEntity
import com.beam.bingle.core.database.testing.FakePatternDao
import com.beam.bingle.core.model.BuiltInPattern
import com.beam.bingle.core.model.LuckyBuiltInPattern
import com.beam.bingle.core.model.PatternId
import com.beam.bingle.core.model.PatternKind
import com.beam.bingle.core.model.PatternName
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import kotlin.test.Test
import kotlin.test.assertEquals

class DefaultPatternCatalogTest {
    private val dao = FakePatternDao()
    private val catalog = DefaultPatternCatalog(dao)

    private fun row(id: String, name: String, cells: String = "0,4", deletedAt: Long? = null, isLucky: Boolean = false) =
        CustomPatternEntity(id, name, cells, createdAtEpochMs = 1, deletedAtEpochMs = deletedAt, isLucky = isLucky)

    private val luckyBuiltIns = LuckyBuiltInPattern.entries.map { it.pattern }

    /** The custom regular Patterns: after the regular built-ins, before the lucky ones (spec 014). */
    private suspend fun customRegular() = catalog.observePatterns().first()
        .drop(BuiltInPattern.entries.size).filter { it.kind == PatternKind.REGULAR }

    @Test
    fun `built-ins alone when there is no custom pattern`() = runTest {
        assertEquals(BuiltInPattern.entries.map { it.pattern } + luckyBuiltIns, catalog.observePatterns().first())
    }

    // Spec 014 AC-15, AC-29a: regular built-ins, custom regular, then lucky built-ins and custom lucky, each by name.
    @Test
    fun `lucky patterns follow the regular ones`() = runTest {
        dao.rows.value = listOf(
            row("l2", "zig", cells = "1,2", isLucky = true),
            row("r1", "Corners"),
            row("l1", "Arc", cells = "5,6", isLucky = true),
        )

        val ids = catalog.observePatterns().first().map { it.id.value }

        assertEquals(
            BuiltInPattern.entries.map { it.pattern.id.value } + "r1" + luckyBuiltIns.map { it.id.value } + listOf("l1", "l2"),
            ids,
        )
        assertEquals(PatternKind.LUCKY, catalog.observePatterns().first().last().kind)
    }

    @Test
    fun `custom patterns follow the built-ins sorted by name ignoring case`() = runTest {
        dao.rows.value = listOf(row("p1", "postage stamp"), row("p2", "Letter T"), row("p3", "diamond"))

        val names = customRegular().map { it.name }

        assertEquals(listOf("diamond", "Letter T", "postage stamp").map { PatternName.Custom(it) }, names)
    }

    @Test
    fun `a custom pattern has its id and one shape`() = runTest {
        dao.rows.value = listOf(row("p1", "Corners", cells = "0,4,20,24"))

        val custom = customRegular().single()

        assertEquals(PatternId("p1"), custom.id)
        assertEquals(listOf(setOf(0, 4, 20, 24)), custom.shapes)
    }

    @Test
    fun `deleted patterns are left out`() = runTest {
        dao.rows.value = listOf(row("p1", "Gone", deletedAt = 2), row("p2", "Kept"))

        assertEquals(listOf(PatternId("p2")), customRegular().map { it.id })
    }

    @Test
    fun `an edit reaches the catalog`() = runTest {
        dao.rows.value = listOf(row("p1", "Corners", cells = "0,4"))
        dao.rows.value = listOf(row("p1", "Big corners", cells = "0,1,3,4"))

        val custom = customRegular().single()

        assertEquals(PatternName.Custom("Big corners"), custom.name)
        assertEquals(listOf(setOf(0, 1, 3, 4)), custom.shapes)
    }

    @Test
    fun `an unreadable row is left out`() = runTest {
        dao.rows.value = listOf(row("bad", "Bad", cells = "0,x"), row("p1", "Good"))

        assertEquals(listOf(PatternId("p1")), customRegular().map { it.id })
    }
}
