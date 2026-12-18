package com.beam.bingle.feature.history.presentation

import com.beam.bingle.core.model.PatternName
import kotlinx.datetime.LocalDate
import kotlinx.datetime.LocalDateTime

sealed interface FinishedGameUiState {
    data object Loading : FinishedGameUiState

    /** No such Game, or it is not finished. */
    data object NotFound : FinishedGameUiState

    /** The Game could not be read from the device. */
    data object Error : FinishedGameUiState

    /**
     * A finished Game, read-only (spec 004 AC-14 to AC-18).
     *
     * @property finishedAt in the device's current time zone (AC-14).
     * @property wins earliest winning Call first; empty means "No bingo in this game" (AC-15).
     * @property calls first Call first, numbered from 1 (AC-16).
     * @property cards every Card, Drafts included, in list order (AC-17).
     * @property isDeletePromptShown "Delete game" asks first, always, for a finished Game (spec 009 AC-5); the prompt
     *   counts [cards] and [calls].
     * @property isDeleting a delete is under way: ignore further taps (spec 009 AC-16).
     * @property deleteFailed the last delete failed and nothing was deleted (spec 009 AC-17); show it once, then send
     *   [FinishedGameEvent.DeleteErrorShown].
     */
    data class Content(
        val nickname: String,
        val date: LocalDate,
        val finishedAt: LocalDateTime,
        val wins: List<FinishedWinUi>,
        val patterns: List<PatternResultUi>,
        val calls: List<FinishedCallUi>,
        val cards: List<FinishedCardUi>,
        val isDeletePromptShown: Boolean = false,
        val isDeleting: Boolean = false,
        val deleteFailed: Boolean = false,
    ) : FinishedGameUiState
}

/** A Call with its letter and its place in the Game, e.g. "1. B-7" (AC-16). */
data class FinishedCallUi(val position: Int, val number: Int, val letter: String)

/**
 * One win (AC-15): the Card, the Pattern and the winning Call.
 *
 * @property cardLabel the Card's label, or null: then it is "Card [cardNumber]", or "Lucky card [cardNumber]" when
 *   [isLuckyCard] (spec 014 AC-9).
 * @property isLuckyPattern a lucky Pattern: show the "Lucky numbers" tag (spec 014 AC-28).
 */
data class FinishedWinUi(
    val cardLabel: String?,
    val cardNumber: Int,
    val patternName: PatternName,
    val call: FinishedCallUi,
    val isLuckyCard: Boolean = false,
    val isLuckyPattern: Boolean = false,
)

/** An active Pattern and whether any Card won it (AC-18). [isLucky]: show it under "Lucky numbers" (spec 014 AC-28). */
data class PatternResultUi(val id: String, val name: PatternName, val isWon: Boolean, val isLucky: Boolean = false)

/**
 * A Card of the finished Game (AC-17).
 *
 * @property label the Card's label, or null: then it is "Card [number]", or "Lucky card [number]", as in Game detail.
 * @property isDraft "Incomplete" and "Not played": it was never marked or checked, so no Cell is marked.
 * @property wins the Patterns this Card won, each with the cells of the completed shape.
 * @property isLuckyNumbers a lucky Card: show the "Lucky numbers" tag (spec 014 AC-28).
 */
data class FinishedCardUi(
    val id: String,
    val label: String?,
    val number: Int,
    val isDraft: Boolean,
    val cells: List<FinishedCellUi>,
    val wins: List<CardWinUi>,
    val isLuckyNumbers: Boolean = false,
)

/**
 * @property winningCells the cell indices of the completed shape, row-major.
 * @property isLucky a lucky Pattern: show the "Lucky numbers" tag (spec 014 AC-28).
 */
data class CardWinUi(val patternName: PatternName, val winningCells: List<Int>, val isLucky: Boolean = false)

/**
 * @property number null for a FREE or an empty Cell.
 * @property column the column letter and [row] 1–5, for accessibility ("B, row 2, 7, marked").
 */
data class FinishedCellUi(val number: Int?, val isFree: Boolean, val isMarked: Boolean, val column: String, val row: Int)
