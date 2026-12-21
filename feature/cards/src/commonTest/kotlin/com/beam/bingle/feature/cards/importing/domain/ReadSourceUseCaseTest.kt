package com.beam.bingle.feature.cards.importing.domain

import com.beam.bingle.core.testing.TestDispatcherProvider
import com.beam.bingle.feature.cards.importing.platform.ImportSource
import com.beam.bingle.feature.cards.importing.platform.TextRecognizer
import kotlinx.coroutines.Job
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.runTest
import kotlin.test.Test
import kotlin.test.assertContentEquals
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertTrue

/** Pages of the given sizes, gray; [unreadable] pages throw. */
private class FakeSource(private val sizes: List<Pair<Int, Int>>, private val unreadable: Set<Int> = emptySet()) : ImportSource {
    override val pageCount: Int get() = sizes.size

    override suspend fun page(index: Int): GrayImage {
        if (index in unreadable) throw UnreadableSourceException("page ${index + 1}")
        val (w, h) = sizes[index]
        return GrayImage(w, h, ByteArray(w * h) { (it % 256).toByte() })
    }

    override fun close() = Unit
}

/** Reads what [read] says of each image, and keeps every image it was given. */
private class FakeRecognizer(private val pieces: (GrayImage) -> List<TextPiece>) : TextRecognizer {
    val images = mutableListOf<GrayImage>()

    override suspend fun read(image: GrayImage): List<TextPiece> {
        images += image
        return pieces(image)
    }
}

class ReadSourceUseCaseTest {
    private val sheet = fourCards().pieces

    // AC-4 to AC-6, AC-10, AC-14
    @Test
    fun `every page is read in order and progress is reported after each`() = runTest {
        val recognizer = FakeRecognizer { sheet }
        val progress = mutableListOf<ReadProgress>()

        val pages = ReadSourceUseCase(recognizer, dispatchers())(FakeSource(List(3) { 12 to 20 }), progress::add)

        assertEquals(listOf(1, 2, 3), pages.map { it.page })
        assertTrue(pages.all { page -> page.quarterTurns == 0 && page.cards.size == 4 && page.cards.all { it.page == page.page } })
        // A page this small is kept whole, to show where its Cards were found (AC-25a).
        assertEquals(GrayImage(12, 20, ByteArray(12 * 20) { (it % 256).toByte() }), pages.first().preview)
        assertEquals(1f, pages.first().previewScale)
        assertEquals(
            listOf(ReadProgress(0, 3, 0), ReadProgress(1, 3, 4), ReadProgress(2, 3, 8), ReadProgress(3, 3, 12)),
            progress,
        )
    }

    // ADR-0006: three reads per page
    @Test
    fun `each page is read as it is and cleaned two ways`() = runTest {
        val recognizer = FakeRecognizer { sheet }
        val source = FakeSource(listOf(12 to 20))

        ReadSourceUseCase(recognizer, dispatchers())(source)

        val page = source.page(0)
        assertEquals(3, recognizer.images.size)
        assertContentEquals(page.pixels, recognizer.images[0].pixels)
        assertContentEquals(InkFilter.fixed(page).pixels, recognizer.images[1].pixels)
        assertContentEquals(InkFilter.byRegion(page).pixels, recognizer.images[2].pixels)
    }

    // AC-19
    @Test
    fun `a page with no card upright is read turned a quarter at a time`() = runTest {
        // Only upright (portrait) is there a sheet: the landscape page needs one quarter turn.
        val recognizer = FakeRecognizer { image -> if (image.height > image.width) sheet else emptyList() }

        val page = ReadSourceUseCase(recognizer, dispatchers())(FakeSource(listOf(20 to 12))).single()

        assertEquals(1, page.quarterTurns)
        assertEquals(4, page.cards.size)
        assertEquals(6, recognizer.images.size)
    }

    @Test
    fun `a page with no card at any turn gives none and the next page is still read`() = runTest {
        val recognizer = FakeRecognizer { image -> if (image.width == 11 || image.height == 11) emptyList() else sheet }

        val pages = ReadSourceUseCase(recognizer, dispatchers())(FakeSource(listOf(11 to 20, 12 to 20)))

        assertEquals(listOf(0, 4), pages.map { it.cards.size })
        assertEquals(4 * 3 + 3, recognizer.images.size)
    }

    // AC-9
    @Test
    fun `a page the source can't read stops reading`() = runTest {
        val recognizer = FakeRecognizer { sheet }

        assertFailsWith<UnreadableSourceException> { ReadSourceUseCase(recognizer, dispatchers())(FakeSource(listOf(12 to 20, 12 to 20), unreadable = setOf(1))) }
        assertEquals(3, recognizer.images.size)
    }

    // AC-9: a source with no page has nothing to read
    @Test
    fun `a source with no page can't be read`() = runTest {
        assertFailsWith<UnreadableSourceException> { ReadSourceUseCase(FakeRecognizer { sheet }, dispatchers())(FakeSource(emptyList())) }
    }

    // AC-10: Cancel stops reading between reads
    @Test
    fun `cancelling stops reading before the next read`() = runTest {
        lateinit var job: Job
        val recognizer = FakeRecognizer {
            job.cancel()
            sheet
        }
        job = launch { ReadSourceUseCase(recognizer, dispatchers())(FakeSource(List(2) { 12 to 20 })) }

        job.join()

        assertTrue(job.isCancelled)
        assertEquals(1, recognizer.images.size)
    }
}

private fun TestScope.dispatchers() = TestDispatcherProvider(StandardTestDispatcher(testScheduler))
