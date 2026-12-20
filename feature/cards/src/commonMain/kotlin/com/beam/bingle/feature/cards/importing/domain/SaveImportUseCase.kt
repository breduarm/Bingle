package com.beam.bingle.feature.cards.importing.domain

import com.beam.bingle.core.common.AppError
import com.beam.bingle.core.common.AppResult
import com.beam.bingle.core.common.IdGenerator
import com.beam.bingle.core.model.BingoCard
import com.beam.bingle.core.model.CardId
import com.beam.bingle.core.model.CardKind
import com.beam.bingle.core.model.CardRules
import com.beam.bingle.core.model.GameId
import com.beam.bingle.core.model.LuckyPatterns
import com.beam.bingle.core.model.PatternId
import com.beam.bingle.core.model.WinPattern
import com.beam.bingle.feature.cards.domain.CardRepository
import com.beam.bingle.feature.cards.domain.LuckyPatternNaming
import com.beam.bingle.feature.cards.domain.LuckySaveOutcome
import com.beam.bingle.feature.cards.importing.domain.ImportReview.stored
import kotlin.time.Clock
import kotlin.time.Duration.Companion.milliseconds

/** What to do with duplicates on "Save all" (AC-38). */
internal enum class DuplicatePolicy {
    /** Save nothing and report how many there are, so the user can choose. */
    ASK,
    SAVE_ANYWAY,

    /** Leave out each Card already in the Game, and of Cards found twice in the import keep the first in list order. */
    SKIP,
}

internal sealed interface SaveImportResult {
    /** Counts of what was added, for the message of AC-39. [incomplete] Cards were saved as Drafts. */
    data class Saved(val regular: Int, val lucky: Int, val incomplete: Int) : SaveImportResult

    /** [count] Cards are flagged as duplicates; nothing was saved. Ask, then save again with a policy. */
    data class Duplicates(val count: Int) : SaveImportResult

    /** Nothing was saved (AC-40). */
    data class Failed(val error: AppError) : SaveImportResult
}

/**
 * "Save all" (spec 006 AC-35 to AC-40): every Card in list order, in one transaction with the lucky Patterns it makes.
 *
 * A Card that is valid once its empty Cells are FREE is saved as a Card (a "Check" flag never blocks it, AC-36). Any other
 * Card, a regular one with Missing Cells included, is saved as a Draft, exactly as it is (AC-37), and a lucky Draft brings
 * no Pattern (spec 014 AC-14). A valid lucky Card uses the lucky Pattern of its shape: the library's, or a [pending] one,
 * which is then saved to the library (spec 014 AC-11, AC-29). Once the Game's setup is done, a shape new to the Game is
 * made active (spec 014 AC-16).
 */
internal class SaveImportUseCase(
    private val repository: CardRepository,
    private val ids: IdGenerator,
    private val clock: Clock,
) {
    suspend operator fun invoke(
        gameId: GameId,
        cards: List<ImportedCard>,
        pending: List<WinPattern>,
        duplicates: DuplicatePolicy,
    ): SaveImportResult {
        val gameCards = when (val loaded = repository.getCards(gameId)) {
            is AppResult.Success -> loaded.value
            is AppResult.Failure -> return SaveImportResult.Failed(loaded.error)
        }
        val flagged = ImportReview.duplicates(cards, gameCards)
        if (duplicates == DuplicatePolicy.ASK && flagged.isNotEmpty()) return SaveImportResult.Duplicates(flagged.size)
        val kept = if (duplicates == DuplicatePolicy.SKIP) skipDuplicates(cards, flagged) else cards
        val custom = when (val loaded = repository.customPatterns()) {
            is AppResult.Success -> loaded.value
            is AppResult.Failure -> return SaveImportResult.Failed(loaded.error)
        }
        val active = when (val loaded = repository.activePatternIds(gameId)) {
            is AppResult.Success -> loaded.value
            is AppResult.Failure -> return SaveImportResult.Failed(loaded.error)
        }
        val library = LuckyPatternNaming.luckyLibrary(custom)
        val start = clock.now()
        val toSave = kept.mapIndexed { index, card ->
            val filled = card.stored()
            BingoCard(
                id = CardId(ids.newId()),
                gameId = gameId,
                label = card.label,
                layout = if (CardRules.validate(filled).isValid) filled else card.layout,
                // createdAt orders a Game's Cards (spec 002 AC-4): one millisecond apart keeps the list order.
                createdAt = start + index.milliseconds,
                kind = card.kind,
            )
        }
        val validLucky = toSave.filter { it.kind == CardKind.LUCKY_NUMBERS && !it.isDraft }
        val patterns = validLucky.map { LuckyPatterns.shapeOf(it) }.distinct().mapNotNull { shape ->
            LuckyPatterns.findByShape(shape, library + pending)
        }
        val newPatterns = patterns.filter { pattern -> library.none { it.id == pattern.id } }
        val shapesBefore = gameCards.filter { it.kind == CardKind.LUCKY_NUMBERS && !it.isDraft }.map { LuckyPatterns.shapeOf(it) }.toSet()
        val activate: List<PatternId> = if (active.isEmpty()) {
            emptyList()
        } else {
            patterns.filter { pattern -> pattern.shapes.none { it in shapesBefore } && pattern.id !in active }.map { it.id }
        }
        return when (val saved = repository.saveImport(gameId, toSave, newPatterns, activate)) {
            is AppResult.Failure -> SaveImportResult.Failed(saved.error)
            // Another screen took a new Pattern's name or shape meanwhile: nothing was saved; the user can try again.
            is AppResult.Success -> if (saved.value != LuckySaveOutcome.SAVED) {
                SaveImportResult.Failed(AppError.Storage)
            } else {
                SaveImportResult.Saved(
                    regular = toSave.count { it.kind == CardKind.REGULAR },
                    lucky = toSave.count { it.kind == CardKind.LUCKY_NUMBERS },
                    incomplete = toSave.count { it.isDraft },
                )
            }
        }
    }

    private fun skipDuplicates(cards: List<ImportedCard>, flagged: Map<Int, Set<Duplicate>>): List<ImportedCard> {
        val seen = mutableSetOf<Pair<CardKind, Any>>()
        return cards.filter { card ->
            val marks = flagged[card.key].orEmpty()
            when {
                Duplicate.IN_GAME in marks -> false
                Duplicate.IN_IMPORT in marks -> seen.add(card.kind to card.stored())
                else -> true
            }
        }
    }
}
