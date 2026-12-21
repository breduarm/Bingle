package com.beam.bingle.feature.cards.importing.presentation

import com.beam.bingle.core.model.CellFlag
import kotlin.test.Test
import kotlin.test.assertEquals

class ImportCardUiTest {
    private fun cell(flag: ImportFlag? = null, invalid: Set<CellFlag> = emptySet()) =
        ImportCellUi(text = "7", isFree = false, readFlag = flag, invalid = invalid)

    @Test
    fun `a card counts each kind of flag for its words`() {
        val cells = listOf(
            cell(ImportFlag.CHECK), cell(ImportFlag.CHECK), cell(ImportFlag.UNREADABLE), cell(ImportFlag.MISSING),
            cell(invalid = setOf(CellFlag.OUT_OF_RANGE)), cell(ImportFlag.CHECK, setOf(CellFlag.DUPLICATE)),
        ) + List(19) { cell() }
        val card = ImportCardUi(1, null, 1, 1, 1, cells, null, isInGame = false, isFoundTwice = false, isIncomplete = true)

        assertEquals(listOf(3, 1, 1, 2), listOf(card.checkCount, card.unreadableCount, card.missingCount, card.invalidCount))
    }
}
