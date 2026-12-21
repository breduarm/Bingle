package com.beam.bingle.feature.cards.importing.presentation

import com.beam.bingle.core.common.PatternNameProblem
import com.beam.bingle.core.model.CellFlag

sealed interface ImportUiState {
    /** Reading (AC-10): "Page [page] of [pageCount]" once a page is read, and the Cards found so far; offer "Cancel". */
    data class Processing(val page: Int, val pageCount: Int, val cardsFound: Int) : ImportUiState

    /** The file can't be read (AC-9): say so; the user can choose another source. Nothing was imported. */
    data object CantRead : ImportUiState

    /** No Card was found (AC-13): say so, with tips (whole Sheet in frame, good light, flat paper). */
    data object NoCards : ImportUiState

    /**
     * The review screen, "Confirm import" (AC-25 to AC-40).
     *
     * @property regular the "Cards" section, and [lucky] the "Lucky numbers" one, each in list order.
     * @property canSaveAll false once every Card is removed: then say there is nothing to save (AC-34).
     * @property isSaving "Save all" is running: ignore taps (AC-40).
     * @property saveFailed the last "Save all" failed and nothing was saved (AC-40); show it once, then send
     *   [ImportEvent.ErrorShown].
     */
    data class Review(
        val summary: ImportSummaryUi,
        val regular: List<ImportCardUi>,
        val lucky: List<ImportCardUi>,
        val dialog: ImportDialog? = null,
        val isSaving: Boolean = false,
        val saveFailed: Boolean = false,
    ) : ImportUiState {
        val canSaveAll: Boolean get() = regular.isNotEmpty() || lucky.isNotEmpty()
    }
}

/** "30 cards, 2 lucky cards, 5 to check" (AC-25). [incomplete] Cards will be saved as Drafts. */
data class ImportSummaryUi(val regular: Int, val lucky: Int, val toCheck: Int, val incomplete: Int)

/**
 * One Card of the review list (AC-25, AC-26).
 *
 * @property key identifies it in [ImportEvent]s and to the editor; stable while the import is reviewed.
 * @property label its label, or null: then call it "Card [number]" or "Lucky card [number]", counted after the Game's
 *   Cards of its kind (spec 014 AC-9).
 * @property page the page or photo it was found on, from 1, and [positionOnPage] its place there, from 1, read left to
 *   right and top to bottom.
 * @property cells the 25 Cells, row-major, for the preview.
 * @property luckyPatternName a lucky Card's lucky Pattern, or null.
 * @property isIncomplete "Save all" keeps it as a Draft (AC-37).
 */
data class ImportCardUi(
    val key: Int,
    val label: String?,
    val number: Int,
    val page: Int,
    val positionOnPage: Int,
    val cells: List<ImportCellUi>,
    val luckyPatternName: String?,
    val isInGame: Boolean,
    val isFoundTwice: Boolean,
    val isIncomplete: Boolean,
) {
    /** Cells whose number should be checked against the paper (AC-26). */
    val checkCount: Int get() = cells.count { it.readFlag == ImportFlag.CHECK }

    /** Cells whose print couldn't be read. */
    val unreadableCount: Int get() = cells.count { it.readFlag == ImportFlag.UNREADABLE }

    /** Cells with no number found. */
    val missingCount: Int get() = cells.count { it.readFlag == ImportFlag.MISSING }

    /** Cells out of their column's range or repeated (spec 002 AC-21, AC-22). */
    val invalidCount: Int get() = cells.count { it.invalid.isNotEmpty() }
}

/**
 * One Cell of a review preview or of the editor. Flags are shown as a symbol and in words, not only color (AC-26).
 *
 * @property text the number, or "" for FREE, blank and Missing Cells.
 * @property readFlag what reading found: a number to check, print that couldn't be read, or a missing number.
 * @property invalid out of its column's range, or a number twice (spec 002 AC-21, AC-22).
 */
data class ImportCellUi(
    val text: String,
    val isFree: Boolean,
    val readFlag: ImportFlag?,
    val invalid: Set<CellFlag>,
)

/** What reading points out on a Cell (AC-18, AC-22): "Check", "Couldn't read", "Missing". */
enum class ImportFlag { CHECK, UNREADABLE, MISSING }

sealed interface ImportDialog {
    /** Leaving the review: "Discard [count] cards?" with "Discard" and "Keep reviewing" (AC-33). */
    data class ConfirmDiscard(val count: Int) : ImportDialog

    /** "Save all" found [count] duplicate Cards: "Save anyway", "Skip duplicates" or "Keep reviewing" (AC-38). */
    data class Duplicates(val count: Int) : ImportDialog

    /**
     * Name a new lucky Pattern (AC-31, spec 014 AC-12): "Save" or "Keep reviewing", which leaves the Card as it was.
     *
     * @property problem why the last name given can't be used, or null.
     */
    data class NameLuckyPattern(val name: String, val problem: PatternNameProblem?) : ImportDialog

    /** "Move to lucky numbers" refused: fix the [count] Cells that couldn't be read first (AC-31). "OK" closes it. */
    data class FixUnreadable(val count: Int) : ImportDialog
}

sealed interface ImportEvent {
    /** "Cancel" while reading (AC-11). */
    data object Cancel : ImportEvent

    /** Back, close or gesture: stops reading (AC-11), asks before discarding a review (AC-33), else closes. */
    data object Leave : ImportEvent

    /** "Discard" in [ImportDialog.ConfirmDiscard]. */
    data object Discard : ImportEvent

    /** Closes any dialog and changes nothing: "Keep reviewing", "OK". */
    data object KeepReviewing : ImportEvent

    data class Remove(val key: Int) : ImportEvent
    data class MoveToLucky(val key: Int) : ImportEvent
    data class MoveToRegular(val key: Int) : ImportEvent
    data class PatternNameChanged(val name: String) : ImportEvent
    data object ConfirmPatternName : ImportEvent
    data object SaveAll : ImportEvent
    data object SaveAnyway : ImportEvent
    data object SkipDuplicates : ImportEvent

    /** The save error was shown. */
    data object ErrorShown : ImportEvent
}

sealed interface ImportEffect {
    /** Return to where the import started: cancelled, discarded, or nothing to import. */
    data object Close : ImportEffect

    /** Saved (AC-39): return and say "[regular] cards and [lucky] lucky cards added, [incomplete] incomplete". */
    data class Done(val regular: Int, val lucky: Int, val incomplete: Int) : ImportEffect
}

/** A region of a page, 8-bit gray, row by row, for the platform to draw (AC-25a). Never stored. */
class ImportImage(val width: Int, val height: Int, val pixels: ByteArray)
