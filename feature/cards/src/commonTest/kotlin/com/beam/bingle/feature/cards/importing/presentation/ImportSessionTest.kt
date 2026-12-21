package com.beam.bingle.feature.cards.importing.presentation

import com.beam.bingle.core.model.CardKind
import com.beam.bingle.core.model.LuckyPatterns
import com.beam.bingle.feature.cards.domain.LuckyPatternNaming
import com.beam.bingle.feature.cards.importing.domain.Box
import com.beam.bingle.feature.cards.importing.domain.CORNER
import com.beam.bingle.feature.cards.importing.domain.FULL
import com.beam.bingle.feature.cards.importing.domain.GrayImage
import com.beam.bingle.feature.cards.importing.domain.ImportKind
import com.beam.bingle.feature.cards.importing.domain.ImportReview
import com.beam.bingle.feature.cards.importing.domain.ImportedCard
import com.beam.bingle.feature.cards.importing.domain.PageCards
import com.beam.bingle.feature.cards.importing.domain.ParsedCard
import com.beam.bingle.feature.cards.importing.domain.luckyPattern
import com.beam.bingle.feature.cards.importing.domain.parsed
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull
import kotlin.test.assertTrue

class ImportSessionTest {
    private val builtIns = LuckyPatternNaming.luckyLibrary(emptyList())

    private fun card(vararg rows: String, key: Int, page: Int = 1, bounds: Box = Box(0f, 0f, 100f, 100f)): ImportedCard =
        ImportKind.classify(parsed(*rows, page = page), key, builtIns).copy(bounds = bounds)

    /** A page of 200×100 px whose pixel value is its x / 2, previewed at half size. */
    /** Page [number], holding the Card read as [cards]: a page with no Card keeps no preview. */
    private fun page(number: Int, vararg cards: ParsedCard): PageCards {
        val preview = GrayImage(100, 50, ByteArray(100 * 50) { (it % 100).toByte() })
        return PageCards(number, 0, cards.toList(), preview, previewScale = 0.5f)
    }

    // AC-25: in list order, keys kept
    @Test
    fun `a started session holds the cards in order and changes keep their place`() {
        val session = ImportSession()
        session.start(listOf(card(*FULL, key = 1), card(*FULL, key = 2), card(*FULL, key = 3)), emptyList())

        session.replace(ImportReview.asRegular(session.card(2) ?: error("no card 2")))
        session.remove(1)

        assertEquals(listOf(2, 3), session.contents.value.cards.map { it.key })
        assertNull(session.card(1))
    }

    // AC-31a: a lucky Pattern the import would make is kept only while a Card uses it
    @Test
    fun `a new lucky pattern is kept only while a card of the import uses it`() {
        val session = ImportSession()
        val shape = LuckyPatterns.shapeOf(card(*CORNER, key = 1).layout)
        val flag = luckyPattern("p-1", "Flag", shape)
        val lucky = card(*CORNER, key = 1).copy(kind = CardKind.LUCKY_NUMBERS, luckyPattern = flag)
        session.start(listOf(card(*CORNER, key = 1)), emptyList())

        session.replace(lucky, newPattern = flag)
        assertEquals(listOf(flag), session.contents.value.pending)

        session.replace(ImportReview.asRegular(lucky))
        assertTrue(session.contents.value.pending.isEmpty())
    }

    // AC-38 (a name taken meanwhile): renaming a pending Pattern renames it on its Cards too
    @Test
    fun `renaming a new lucky pattern renames it on its cards`() {
        val session = ImportSession()
        val flag = luckyPattern("p-1", "Flag", LuckyPatterns.shapeOf(card(*CORNER, key = 1).layout))
        session.start(listOf(card(*CORNER, key = 1)), emptyList())
        session.replace(card(*CORNER, key = 1).copy(kind = CardKind.LUCKY_NUMBERS, luckyPattern = flag), newPattern = flag)

        session.renamePending(flag.id, "Banner")

        val renamed = session.contents.value.pending.single()
        assertEquals("Banner", LuckyPatternNaming.textOf(renamed))
        assertEquals(renamed, session.card(1)?.luckyPattern)
    }

    // AC-25a: the Card's region of its page, from the preview
    @Test
    fun `a card's region is cut from its page preview`() {
        val session = ImportSession()
        val onPage = card(*FULL, key = 1, page = 2, bounds = Box(40f, 20f, 80f, 60f))
        session.start(listOf(onPage), listOf(page(1), page(2, parsed(*FULL, page = 2))))

        val region = session.region(1) ?: error("no region")

        // Bounds halved to the preview, with a margin of a tenth of the Card on each side.
        assertEquals(24, region.width)
        assertEquals(24, region.height)
        assertEquals(18, region[0, 0])
    }

    // AC-41
    @Test
    fun `a page with no card keeps no preview`() {
        val session = ImportSession()
        session.start(listOf(card(*FULL, key = 1, page = 1)), listOf(page(1)))

        assertNull(session.region(1))
    }

    // AC-41
    @Test
    fun `release lets go of every card and page`() {
        val session = ImportSession()
        session.start(listOf(card(*FULL, key = 1)), listOf(page(1, parsed(*FULL))))

        session.release()

        assertTrue(session.contents.value.cards.isEmpty())
        assertNull(session.region(1))
    }
}
