package com.beam.bingle.feature.cards.importing.presentation

import com.beam.bingle.core.model.PatternId
import com.beam.bingle.core.model.PatternName
import com.beam.bingle.core.model.WinPattern
import com.beam.bingle.feature.cards.importing.domain.Box
import com.beam.bingle.feature.cards.importing.domain.GrayImage
import com.beam.bingle.feature.cards.importing.domain.ImportReview
import com.beam.bingle.feature.cards.importing.domain.ImportedCard
import com.beam.bingle.feature.cards.importing.domain.PageCards
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update

/**
 * One import while it is reviewed (spec 006 AC-25 to AC-34): its Cards, the lucky Patterns it will make, and a small
 * preview of each page. Shared by [ImportViewModel] and the Card editor it opens, and held in memory only: [release]
 * lets go of all of it (AC-41). Opaque outside this module: platforms only pass it from one ViewModel to the other.
 */
class ImportSession internal constructor() {
    /** The Cards in list order, and the new lucky Patterns some of them use (AC-31a). */
    internal data class Contents(val cards: List<ImportedCard> = emptyList(), val pending: List<WinPattern> = emptyList())

    private class Preview(val image: GrayImage, val scale: Float)

    private val state = MutableStateFlow(Contents())
    internal val contents: StateFlow<Contents> = state.asStateFlow()

    // Written once by start, read by the UI's region requests: replaced whole, never changed in place.
    private var previews: Map<Int, Preview> = emptyMap()

    internal fun start(cards: List<ImportedCard>, pages: List<PageCards>) {
        // Only pages with a Card: a long PDF keeps no preview it will never show.
        previews = pages.filter { it.cards.isNotEmpty() }.associate { it.page to Preview(it.preview, it.previewScale) }
        // Read Cards are lucky only with a library Pattern (AC-20): nothing new to make yet.
        state.value = Contents(cards)
    }

    internal fun card(key: Int): ImportedCard? = state.value.cards.firstOrNull { it.key == key }

    /** [card] takes the place of the Card with its key; [newPattern] is a lucky Pattern it makes. */
    internal fun replace(card: ImportedCard, newPattern: WinPattern? = null) = state.update { current ->
        val cards = current.cards.map { if (it.key == card.key) card else it }
        val pending = (current.pending + listOfNotNull(newPattern)).distinctBy { it.id }
        Contents(cards, ImportReview.usedPending(pending, cards))
    }

    /** AC-32. */
    internal fun remove(key: Int) = state.update { current ->
        val cards = current.cards.filterNot { it.key == key }
        Contents(cards, ImportReview.usedPending(current.pending, cards))
    }

    /** A new lucky Pattern's name, on its Cards too (spec 014 AC-12). */
    internal fun renamePending(id: PatternId, name: String) = state.update { current ->
        val renamed = current.pending.map { if (it.id == id) it.copy(name = PatternName.Custom(name.trim())) else it }
        val byId = renamed.associateBy { it.id }
        Contents(current.cards.map { card -> card.luckyPattern?.let { card.copy(luckyPattern = byId[it.id] ?: it) } ?: card }, renamed)
    }

    /** Where the Card was found (AC-25a): its region of the page preview, with a margin; null once released. */
    internal fun region(key: Int): GrayImage? {
        val card = card(key) ?: return null
        val preview = previews[card.page] ?: return null
        val margin = card.bounds.width * MARGIN
        val box = card.bounds.let { Box(it.left - margin, it.top - margin, it.right + margin, it.bottom + margin) }
        val s = preview.scale
        return preview.image.crop(Box(box.left * s, box.top * s, box.right * s, box.bottom * s))
    }

    /** Lets go of every Card and page (AC-41). */
    internal fun release() {
        previews = emptyMap()
        state.value = Contents()
    }

    private companion object {
        /** Around a Card's region, a tenth of its width. */
        const val MARGIN = 0.1f
    }
}
