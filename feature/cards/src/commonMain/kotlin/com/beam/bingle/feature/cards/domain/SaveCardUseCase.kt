package com.beam.bingle.feature.cards.domain

import com.beam.bingle.core.common.AppError
import com.beam.bingle.core.common.AppResult
import com.beam.bingle.core.common.IdGenerator
import com.beam.bingle.core.common.PatternNameProblem
import com.beam.bingle.core.common.PatternNameRules
import com.beam.bingle.core.model.BingoCard
import com.beam.bingle.core.model.BuiltInPattern
import com.beam.bingle.core.model.CardId
import com.beam.bingle.core.model.CardKind
import com.beam.bingle.core.model.CardLayout
import com.beam.bingle.core.model.CardRules
import com.beam.bingle.core.model.GameId
import com.beam.bingle.core.model.LuckyBuiltInPattern
import com.beam.bingle.core.model.LuckyPatterns
import com.beam.bingle.core.model.PatternId
import com.beam.bingle.core.model.PatternKind
import com.beam.bingle.core.model.PatternName
import com.beam.bingle.core.model.WinPattern
import kotlin.time.Clock

/**
 * Saves a new or existing Card (spec 002 AC-24 to AC-29, AC-33, AC-38, AC-40, AC-41). Empty Cells are saved as
 * FREE (spec 008 AC-11): a Card is judged on that filled layout, and only one that is still not valid (a flagged
 * Cell, or no number) is a Draft, which keeps its Cells exactly as typed (spec 008 AC-15 to AC-17).
 *
 * A lucky Card (spec 014) is saved with its lucky Pattern: the library's one of exactly its shape, or a new one, named
 * after the regular Pattern of that shape or by the player (AC-7d, AC-11, AC-12, AC-29). Once the Game's setup is done,
 * a shape new to the Game is made active (AC-16).
 *
 * @param existing the Card being edited, or null for a new one. An edit keeps its id, `createdAt` and kind,
 *   so it keeps its place in the list.
 * @param asDraft save even when the Card breaks a rule. Only a Card that is still invalid is kept as typed and skips
 *   the duplicate check; one that is valid once filled is saved as a Card.
 * @param allowDuplicate the user chose "Save anyway".
 * @param kind the kind of a new Card, from where it is added (spec 014 AC-8).
 * @param patternName the name the player gave a new lucky Pattern, after [SaveCardResult.NeedsPatternName].
 * @param builtInPatternNames the regular built-ins' names as the app shows them, in [BuiltInPattern] order: platform
 *   strings, so the screen passes them in. A new lucky Pattern of a built-in's shape takes its name (AC-12).
 */
internal class SaveCardUseCase(
    private val repository: CardRepository,
    private val idGenerator: IdGenerator,
    private val clock: Clock,
) {
    @Suppress("LongParameterList") // Each is one input of the editor's save; grouping them would only rename them.
    suspend operator fun invoke(
        gameId: GameId,
        existing: CardId?,
        layout: CardLayout,
        rawLabel: String,
        asDraft: Boolean,
        allowDuplicate: Boolean,
        kind: CardKind = CardKind.REGULAR,
        patternName: String? = null,
        builtInPatternNames: List<String> = emptyList(),
    ): SaveCardResult {
        val label = when (val validation = CardLabel.validate(rawLabel)) {
            is CardLabelValidation.Valid -> validation.label
            CardLabelValidation.TooLong -> return SaveCardResult.InvalidLabel
        }
        val filled = CardRules.withEmptyAsFree(layout)
        val validation = CardRules.validate(filled)
        if (!asDraft && !validation.isValid) return SaveCardResult.Invalid(validation)
        val stored = if (validation.isValid) filled else layout
        val previous = existing?.let {
            when (val loaded = repository.getCard(it)) {
                is AppResult.Success -> loaded.value
                is AppResult.Failure -> return SaveCardResult.Failed(loaded.error)
            }
        }
        // The edited Card was deleted meanwhile, or belongs to another Game: never resurrect or move it.
        if (existing != null && previous?.gameId != gameId) return SaveCardResult.CardNotFound
        // An edit keeps the kind: it never changes once saved (spec 014 AC-8).
        val cardKind = previous?.kind ?: kind
        // Only a valid Card is compared with the others, and only a lucky one needs the Game's lucky shapes.
        val gameCards = if (!validation.isValid && cardKind == CardKind.REGULAR) {
            emptyList()
        } else {
            when (val others = repository.getCards(gameId)) {
                is AppResult.Success -> others.value
                is AppResult.Failure -> return SaveCardResult.Failed(others.error)
            }
        }
        // Judged by the Cells, not by how the user saved: a valid Card is never a Draft (spec 002 AC-29). Only Cards of
        // the same kind are compared (spec 014 AC-10).
        if (validation.isValid && !allowDuplicate &&
            gameCards.any { it.id != existing && it.kind == cardKind && it.layout == stored }
        ) {
            return SaveCardResult.DuplicateCard
        }
        val card = BingoCard(
            id = existing ?: CardId(idGenerator.newId()),
            gameId = gameId,
            label = label,
            layout = stored,
            createdAt = previous?.createdAt ?: clock.now(),
            kind = cardKind,
        )
        if (cardKind == CardKind.REGULAR) {
            return when (val saved = repository.save(card)) {
                is AppResult.Success -> SaveCardResult.Saved(card.id)
                is AppResult.Failure -> SaveCardResult.Failed(saved.error)
            }
        }
        // A lucky Draft brings no Pattern until it is valid (AC-14).
        if (card.isDraft) return saveLucky(card, newPattern = null, activate = null) ?: SaveCardResult.Failed(AppError.Storage)
        // Null: another screen saved a lucky Pattern of this shape meanwhile. Once more, and the Card uses it (AC-11).
        return saveValidLucky(card, gameCards, previous, patternName, builtInPatternNames)
            ?: saveValidLucky(card, gameCards, previous, patternName, builtInPatternNames)
            ?: SaveCardResult.Failed(AppError.Storage)
    }

    private suspend fun saveValidLucky(
        card: BingoCard,
        gameCards: List<BingoCard>,
        previous: BingoCard?,
        patternName: String?,
        builtInPatternNames: List<String>,
    ): SaveCardResult? {
        val custom = when (val loaded = repository.customPatterns()) {
            is AppResult.Success -> loaded.value
            is AppResult.Failure -> return SaveCardResult.Failed(loaded.error)
        }
        val luckyLibrary = LuckyBuiltInPattern.entries.map { it.pattern } + custom.filter { it.kind == PatternKind.LUCKY }
        val shape = LuckyPatterns.shapeOf(card)
        var newPattern: WinPattern? = null
        val pattern = LuckyPatterns.findByShape(shape, luckyLibrary) ?: run {
            val luckyNames = luckyLibrary.map { it.text }
            val automatic = regularNameOf(shape, custom, builtInPatternNames)?.takeIf { PatternNameRules.problem(it, luckyNames) == null }
            val name = patternName ?: automatic ?: return SaveCardResult.NeedsPatternName(shape)
            PatternNameRules.problem(name, luckyNames)?.let { return SaveCardResult.InvalidPatternName(it) }
            WinPattern(PatternId(idGenerator.newId()), PatternName.Custom(name.trim()), listOf(shape), PatternKind.LUCKY)
                .also { newPattern = it }
        }
        val active = when (val loaded = repository.activePatternIds(card.gameId)) {
            is AppResult.Success -> loaded.value
            is AppResult.Failure -> return SaveCardResult.Failed(loaded.error)
        }
        // The Game's lucky shapes before this save, the edited Card's own included: only a shape new to the Game is
        // ticked, so one the player unticked stays unticked (AC-16, AC-17). Before setup is done, step 4 ticks them.
        val shapesBefore = (gameCards.filter { it.id != card.id } + listOfNotNull(previous))
            .filter { it.kind == CardKind.LUCKY_NUMBERS && !it.isDraft }
            .map { LuckyPatterns.shapeOf(it) }
            .toSet()
        val activate = pattern.id.takeIf { active.isNotEmpty() && shape !in shapesBefore && it !in active }
        return saveLucky(card, newPattern, activate)
    }

    /** Null when storage refused [newPattern]'s shape: another lucky Pattern has it now. */
    private suspend fun saveLucky(card: BingoCard, newPattern: WinPattern?, activate: PatternId?): SaveCardResult? =
        when (val saved = repository.saveLucky(card, newPattern, activate)) {
            is AppResult.Failure -> SaveCardResult.Failed(saved.error)
            is AppResult.Success -> when (saved.value) {
                LuckySaveOutcome.SAVED -> SaveCardResult.Saved(card.id)
                LuckySaveOutcome.NAME_TAKEN -> SaveCardResult.InvalidPatternName(PatternNameProblem.TAKEN)
                LuckySaveOutcome.SHAPE_TAKEN -> null
            }
        }

    /**
     * The name of the regular Pattern, built-in or custom, with [shape] among its shapes (AC-12). A lucky Card's FREE center
     * is not one of its Cells, so a regular shape also matches without the center: 24 numbers and the center FREE is
     * "Blackout".
     */
    private fun regularNameOf(shape: Set<Int>, custom: List<WinPattern>, builtInNames: List<String>): String? {
        fun WinPattern.matches() = shapes.any { it == shape || it - CardLayout.CENTER == shape }
        return BuiltInPattern.entries.withIndex().firstOrNull { (_, builtIn) -> builtIn.pattern.matches() }
            ?.let { (index, _) -> builtInNames.getOrNull(index) }
            ?: custom.firstOrNull { it.kind == PatternKind.REGULAR && it.matches() }?.text
    }

    private val WinPattern.text: String get() = (name as? PatternName.Custom)?.text.orEmpty()
}
