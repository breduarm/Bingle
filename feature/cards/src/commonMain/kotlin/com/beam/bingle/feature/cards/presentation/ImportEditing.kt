package com.beam.bingle.feature.cards.presentation

import com.beam.bingle.core.common.IdGenerator
import com.beam.bingle.feature.cards.domain.CardRepository
import com.beam.bingle.feature.cards.importing.presentation.ImportSession

/** The Card editor edits Card [key] of an import's [session], not a stored Card (spec 006 AC-28 to AC-30). */
internal class ImportEditing(
    val session: ImportSession,
    val key: Int,
    val repository: CardRepository,
    val ids: IdGenerator,
)
