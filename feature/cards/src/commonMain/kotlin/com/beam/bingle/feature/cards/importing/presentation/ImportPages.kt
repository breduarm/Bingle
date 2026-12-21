package com.beam.bingle.feature.cards.importing.presentation

import com.beam.bingle.core.common.DispatcherProvider
import com.beam.bingle.feature.cards.importing.domain.UnreadableSourceException
import com.beam.bingle.feature.cards.importing.platform.ImportSource

/**
 * What the user picked to import (spec 006 AC-4 to AC-6): photos, camera pages or a PDF. Each platform makes it from what
 * its pickers and camera give (`AndroidImportPages`, `IosImportPages`); it is opened when reading starts.
 */
class ImportPages internal constructor(internal val open: suspend (DispatcherProvider) -> ImportSource) {
    companion object {
        /** Pages that are gone, as when the app was ended during an import: it says they can't be read (AC-9). */
        val Unavailable: ImportPages = ImportPages { throw UnreadableSourceException("the picked pages are gone") }
    }
}
