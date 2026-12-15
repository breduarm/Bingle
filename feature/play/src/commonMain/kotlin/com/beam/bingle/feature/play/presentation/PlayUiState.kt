package com.beam.bingle.feature.play.presentation

import com.beam.bingle.core.model.PatternName

/**
 * The Play screen (spec 003). Ids are plain Strings so Swift can read them; text is formatted by each
 * platform from these values.
 *
 * @property isEntryEnabled the keypad takes digits: Patterns are active, not every number is called, and
 *   no picker or Bingo! dialog is open.
 * @property needsPatterns no Pattern is active and the picker is closed: ask the user to choose (AC-4).
 * @property latestCall the last Call, shown large; [recentCalls] are the few before it, newest first (AC-21).
 * @property allCalls every Call, newest first, while that sheet is open; null otherwise.
 * @property incompleteCards Drafts, which are not shown and not checked (AC-19).
 * @property bingo the wins to announce; while set, the keypad and Undo are ignored (AC-27).
 * @property canFinish "Finish game" is offered (spec 004 AC-1, AC-2): the Game has a Call, and nothing
 *   else is in progress or open.
 * @property finishPrompt the confirmation while it is open (AC-3); [isFinishing] while it saves.
 */
data class PlayUiState(
    val isLoading: Boolean = true,
    val loadFailed: Boolean = false,
    val activePatterns: List<PatternChipUi> = emptyList(),
    val picker: PatternPickerUi? = null,
    val needsPatterns: Boolean = false,
    val allPatternsWon: Boolean = false,
    val entry: String = "",
    val isEntryEnabled: Boolean = false,
    val allNumbersCalled: Boolean = false,
    val canUndo: Boolean = false,
    val latestCall: LatestCallUi? = null,
    val recentCalls: List<CallUi> = emptyList(),
    val callCount: Int = 0,
    val allCalls: List<CallUi>? = null,
    val message: PlayMessage? = null,
    val saveFailed: Boolean = false,
    val cards: List<PlayCardUi> = emptyList(),
    val incompleteCards: Int = 0,
    val bingo: BingoUi? = null,
    val canFinish: Boolean = false,
    val finishPrompt: FinishPromptUi? = null,
    val isFinishing: Boolean = false,
    /** Spec 010: B I N G O, 15 numbers each, once loaded (AC-1, AC-3). */
    val board: List<BoardGroupUi> = emptyList(),
    /** Spec 010: a tap calls or removes; false without an active Pattern, or under the picker, Bingo! or the finish prompt (AC-8, AC-10). */
    val isBoardEnabled: Boolean = false,
)

/** One letter of the board: its 15 numbers, in order (spec 010 AC-1). */
data class BoardGroupUi(val letter: String, val numbers: List<BoardNumberUi>)

/** A board number: a tap calls it, or removes its Call when [isCalled] (spec 010 AC-4, AC-5). */
data class BoardNumberUi(val number: Int, val isCalled: Boolean)

/** The "Finish game" confirmation (spec 004 AC-3): e.g. "20 calls, 2 bingos". */
data class FinishPromptUi(val callCount: Int, val winCount: Int)

/** A Call with its letter, e.g. B and 7 for "B-7" (AC-17). */
data class CallUi(val number: Int, val letter: String)

/** @property markedCards 0 means "not on any card" (AC-17). */
data class LatestCallUi(val call: CallUi, val markedCards: Int)

data class PatternChipUi(val id: String, val name: PatternName, val isWon: Boolean)

/**
 * @property canConfirm at least one Pattern is selected (AC-5).
 * @property canCreate "New pattern" is offered (spec 005 AC-28): not while the selection is saving.
 */
data class PatternPickerUi(val options: List<PatternOptionUi>, val canConfirm: Boolean, val canCreate: Boolean = true)

/** @property preview the cell indices of the shape to draw on a 5×5 grid, row-major. */
data class PatternOptionUi(
    val id: String,
    val name: PatternName,
    val preview: List<Int>,
    val isSelected: Boolean,
    val isWon: Boolean,
)

/**
 * One valid Card.
 *
 * @property label the Card's label, or null: then it is "Card [number]", its position among all the Game's
 *   Cards, Drafts included, as in Game detail.
 */
data class PlayCardUi(val id: String, val label: String?, val number: Int, val cells: List<PlayCellUi>)

/**
 * @property number null for a FREE Cell.
 * @property column the column letter and [row] 1–5, for accessibility ("B, row 2, 7, marked").
 */
data class PlayCellUi(val number: Int?, val isFree: Boolean, val isMarked: Boolean, val column: String, val row: Int)

/** Every win from one action (a Call, a Pattern change, or a Card change), in one dialog (AC-26). */
data class BingoUi(val wins: List<WinUi>)

/** @property winningCells the cell indices of the completed shape, to outline on [card]. */
data class WinUi(val card: PlayCardUi, val patternName: PatternName, val winningCells: List<Int>)

sealed interface PlayMessage {
    /** "A call must be from 1 to 75" (AC-13). */
    data object OutOfRange : PlayMessage

    /** "B-7 was already called" (AC-14). */
    data class AlreadyCalled(val call: CallUi) : PlayMessage

    /** "Undid B-7" (AC-22). */
    data class Undid(val call: CallUi) : PlayMessage

    /** "B-7 removed": a tap on a called number removed its Call (spec 010 AC-5). */
    data class Removed(val call: CallUi) : PlayMessage
}
