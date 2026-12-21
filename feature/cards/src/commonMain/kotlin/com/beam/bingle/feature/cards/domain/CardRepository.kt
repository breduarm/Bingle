package com.beam.bingle.feature.cards.domain

import com.beam.bingle.core.common.AppResult
import com.beam.bingle.core.model.BingoCard
import com.beam.bingle.core.model.CardId
import com.beam.bingle.core.model.GameId
import com.beam.bingle.core.model.PatternId
import com.beam.bingle.core.model.WinPattern
import kotlinx.coroutines.flow.Flow

internal interface CardRepository {
    /**
     * A Game's Cards and Drafts, in the order they were first saved (spec 002 AC-4).
     * The flow fails on a storage error or an unreadable row; collectors must `.catch` it and show an
     * error state, as the games ViewModels do. The suspend functions return `AppError.Storage` instead.
     */
    fun observeCards(gameId: GameId): Flow<List<BingoCard>>

    suspend fun getCards(gameId: GameId): AppResult<List<BingoCard>>

    suspend fun getCard(id: CardId): AppResult<BingoCard?>

    /** Adds the Card, or replaces the one with the same id. */
    suspend fun save(card: BingoCard): AppResult<Unit>

    suspend fun delete(id: CardId): AppResult<Unit>

    /**
     * The lucky Patterns a lucky Card can choose (spec 014 AC-7a): the built-ins in their fixed order, then the live custom
     * lucky ones by name. Collectors must catch failures.
     */
    fun observeLuckyPatterns(): Flow<List<WinPattern>>

    /** Every live custom Pattern, regular and lucky (spec 014 AC-11, AC-12). */
    suspend fun customPatterns(): AppResult<List<WinPattern>>

    /** The Game's active Patterns: none until its setup is done (spec 012, spec 014 AC-16). */
    suspend fun activePatternIds(gameId: GameId): AppResult<Set<PatternId>>

    /**
     * Saves a lucky Card with, in the same transaction, [newPattern] (a lucky Pattern new to the library) and the
     * activation of [activate] in its Game (spec 014 AC-11, AC-16, AC-29). Nothing is stored unless it is [LuckySaveOutcome.SAVED].
     */
    suspend fun saveLucky(card: BingoCard, newPattern: WinPattern?, activate: PatternId?): AppResult<LuckySaveOutcome>

    /**
     * Saves an import (spec 006 "Save all", AC-35, AC-40) in one transaction: [newPatterns] (lucky Patterns new to the
     * library), every Card of [cards], and the activation of [activate] in Game [gameId]. Nothing is stored unless it is
     * [LuckySaveOutcome.SAVED].
     */
    suspend fun saveImport(
        gameId: GameId,
        cards: List<BingoCard>,
        newPatterns: List<WinPattern>,
        activate: List<PatternId>,
    ): AppResult<LuckySaveOutcome>
}

internal enum class LuckySaveOutcome {
    SAVED,

    /** Another live lucky Pattern took the name meanwhile. */
    NAME_TAKEN,

    /** Another live lucky Pattern took the shape meanwhile. */
    SHAPE_TAKEN,
}
