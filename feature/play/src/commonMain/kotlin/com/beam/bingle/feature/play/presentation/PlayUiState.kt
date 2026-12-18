package com.beam.bingle.feature.play.presentation

import com.beam.bingle.core.model.PatternName

/**
 * The Play screen (spec 003). Ids are plain Strings so Swift can read them; text is formatted by each
 * platform from these values.
 *
 * @property needsPatterns no Pattern is active and the picker is closed: ask the user to choose (AC-4).
 * @property latestCall the last Call, shown large, with how many Cards it marked (AC-17, AC-21).
 * @property allCalls every Call, newest first, while that sheet is open; null otherwise.
 * @property incompleteCards Drafts, which are not shown and not checked (AC-19).
 * @property bingo the wins to announce; while set, the board is ignored (AC-27; spec 010 AC-10).
 * @property canFinish "Finish game" is offered (spec 004 AC-1, AC-2): the Game has a Call, and nothing
 *   else is in progress or open.
 * @property finishPrompt the confirmation while it is open (AC-3); [isFinishing] while it saves.
 * @property cardDetail Card detail while it is open (spec 013 AC-9 to AC-16); draw the Bingo! dialog over it.
 */
data class PlayUiState(
    val isLoading: Boolean = true,
    val loadFailed: Boolean = false,
    val activePatterns: List<PatternChipUi> = emptyList(),
    val picker: PatternPickerUi? = null,
    val needsPatterns: Boolean = false,
    val allPatternsWon: Boolean = false,
    val allNumbersCalled: Boolean = false,
    val latestCall: LatestCallUi? = null,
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
    val cardDetail: CardDetailUi? = null,
)

/**
 * Card detail (spec 013 AC-10): the Card as stored, with its marks and [PlayCardUi.wonCells], and its wins in the order
 * won. [deletePromptOpen] while "Delete" asks to confirm; [isDeleting] while it deletes.
 */
data class CardDetailUi(
    val card: PlayCardUi,
    val wins: List<CardWinUi>,
    val deletePromptOpen: Boolean = false,
    val isDeleting: Boolean = false,
)

/** One win of a Card: "Single line · B-7" (spec 013 AC-10). */
/** @property isLucky a lucky Pattern: show the "Lucky numbers" tag (spec 014 AC-24). */
data class CardWinUi(val patternName: PatternName, val call: CallUi, val isLucky: Boolean = false)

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

/** @property isLucky a lucky Pattern (spec 014 AC-15). */
data class PatternChipUi(val id: String, val name: PatternName, val isWon: Boolean, val isLucky: Boolean = false)

/**
 * @property canConfirm at least one Pattern is selected (AC-5).
 * @property canCreate "New pattern" is offered (spec 005 AC-28): not while the selection is saving.
 * @property savesOnTap each tap is saved at once: show a close action, no confirm button (spec 013 AC-1).
 * @property needsOneHint the user tried to untick the only selected Pattern: say at least one is needed (spec 013 AC-3).
 */
/**
 * @property options the regular Patterns, built-in then custom.
 * @property luckyOptions the Game's lucky Patterns, shown under a "Lucky numbers" heading; hidden when empty (spec 014
 *   AC-15, AC-32).
 */
data class PatternPickerUi(
    val options: List<PatternOptionUi>,
    val canConfirm: Boolean,
    val canCreate: Boolean = true,
    val savesOnTap: Boolean = false,
    val needsOneHint: Boolean = false,
    val luckyOptions: List<PatternOptionUi> = emptyList(),
)

/**
 * @property preview the cell indices of the shape to draw on a 5×5 grid, row-major.
 * @property isLucky a lucky Pattern (spec 014).
 */
data class PatternOptionUi(
    val id: String,
    val name: PatternName,
    val preview: List<Int>,
    val isSelected: Boolean,
    val isWon: Boolean,
    val isLucky: Boolean = false,
)

/**
 * One valid Card.
 *
 * @property label the Card's label, or null: then it is "Card [number]", or "Lucky card [number]", its position among
 *   the Game's Cards of its kind, Drafts included, as in Game detail (spec 014 AC-9).
 * @property isLuckyNumbers a lucky Card: show the "Lucky numbers" tag (spec 014 AC-27).
 */
data class PlayCardUi(
    val id: String,
    val label: String?,
    val number: Int,
    val cells: List<PlayCellUi>,
    /** Spec 013 AC-17 to AC-19: the cell indices of every shape this Card won, to glow gold; empty without a win. */
    val wonCells: List<Int> = emptyList(),
    val isLuckyNumbers: Boolean = false,
)

/**
 * @property number null for a FREE Cell.
 * @property column the column letter and [row] 1–5, for accessibility ("B, row 2, 7, marked").
 * @property isWon part of a shape this Card won: read as "won" (spec 013 AC-21).
 */
data class PlayCellUi(
    val number: Int?,
    val isFree: Boolean,
    val isMarked: Boolean,
    val column: String,
    val row: Int,
    val isWon: Boolean = false,
)

/** Every win from one action (a Call, a Pattern change, or a Card change), in one dialog (AC-26). */
data class BingoUi(val wins: List<WinUi>)

/**
 * @property winningCells the cell indices of the completed shape, to outline on [card].
 * @property isLuckyPattern a lucky Pattern: show the "Lucky numbers" tag (spec 014 AC-24).
 */
data class WinUi(val card: PlayCardUi, val patternName: PatternName, val winningCells: List<Int>, val isLuckyPattern: Boolean = false)

sealed interface PlayMessage {
    /** "B-7 removed": a tap on a called number removed its Call (spec 010 AC-5). */
    data class Removed(val call: CallUi) : PlayMessage
}
