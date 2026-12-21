package com.beam.bingle.ui.cards.importing

import com.beam.bingle.feature.cards.importing.presentation.ImportPages
import kotlin.random.Random

/**
 * Hands the picked pages to the import screen, which navigation can't carry (they are not saveable). Taken once, by the
 * import's ViewModel; it holds them from then on, across configuration changes. If the app is ended meanwhile, the pages
 * are gone and the import with them (spec 006, Edge cases): nothing was saved and no image is kept (AC-41).
 */
internal object PendingImports {
    private val pages = mutableMapOf<String, ImportPages>()

    /** Keeps [import] until [take]; returns its token. */
    fun put(import: ImportPages): String {
        val token = Random.nextLong().toULong().toString(16)
        pages[token] = import
        return token
    }

    fun take(token: String): ImportPages? = pages.remove(token)
}
