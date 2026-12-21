package com.beam.bingle.feature.cards.domain

import com.beam.bingle.core.common.AppError
import com.beam.bingle.core.common.AppResult
import com.beam.bingle.core.model.BingoCard
import com.beam.bingle.core.model.CardId
import com.beam.bingle.core.model.GameId
import com.beam.bingle.core.model.LuckyBuiltInPattern
import com.beam.bingle.core.model.PatternId
import com.beam.bingle.core.model.PatternKind
import com.beam.bingle.core.model.WinPattern
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.map

/** Keeps cards in memory, ordered like the real DAO (createdAt, then id). */
internal class FakeCardRepository(vararg initial: BingoCard) : CardRepository {
    val cards = MutableStateFlow(initial.toList())
    var failWrites = false
    var failReads = false
    var saveCount = 0
    var deleteCount = 0

    /** When set, observing fails with this exception, like a broken database read. */
    var observeFailure: Exception? = null

    /** When set, [save] and [delete] suspend until the test completes it, so a write can be "in progress". */
    var writeGate: CompletableDeferred<Unit>? = null

    private fun ordered(gameId: GameId) =
        cards.value.filter { it.gameId == gameId }.sortedWith(compareBy({ it.createdAt }, { it.id.value }))

    override fun observeCards(gameId: GameId): Flow<List<BingoCard>> = cards.map {
        observeFailure?.let { throw it }
        ordered(gameId)
    }

    override suspend fun getCards(gameId: GameId): AppResult<List<BingoCard>> =
        if (failReads) AppResult.Failure(AppError.Storage) else AppResult.Success(ordered(gameId))

    override suspend fun getCard(id: CardId): AppResult<BingoCard?> =
        if (failReads) AppResult.Failure(AppError.Storage) else AppResult.Success(cards.value.firstOrNull { it.id == id })

    override suspend fun save(card: BingoCard): AppResult<Unit> {
        writeGate?.await()
        if (failWrites) return AppResult.Failure(AppError.Storage)
        saveCount++
        cards.value = cards.value.filterNot { it.id == card.id } + card
        return AppResult.Success(Unit)
    }

    // Spec 014: lucky Patterns.

    /** Live custom Patterns, both kinds. */
    val customPatterns = MutableStateFlow<List<WinPattern>>(emptyList())

    /** Active Pattern ids per Game. */
    val active = MutableStateFlow<Map<GameId, Set<PatternId>>>(emptyMap())

    /** What the next [saveLucky] calls answer instead of saving, in order. */
    val luckyOutcomes = ArrayDeque<LuckySaveOutcome>()

    /** Runs when [saveLucky] answers [LuckySaveOutcome.SHAPE_TAKEN], like another screen saving that Pattern. */
    var onShapeTaken: () -> Unit = {}

    override fun observeLuckyPatterns(): Flow<List<WinPattern>> = customPatterns.map { custom ->
        LuckyBuiltInPattern.entries.map { it.pattern } + custom.filter { it.kind == PatternKind.LUCKY }
    }

    /** When set, [customPatterns] suspends until the test completes it, so a lookup can be "in progress". */
    var patternsGate: CompletableDeferred<Unit>? = null

    override suspend fun customPatterns(): AppResult<List<WinPattern>> {
        patternsGate?.await()
        return if (failReads) AppResult.Failure(AppError.Storage) else AppResult.Success(customPatterns.value)
    }

    override suspend fun activePatternIds(gameId: GameId): AppResult<Set<PatternId>> =
        if (failReads) AppResult.Failure(AppError.Storage) else AppResult.Success(active.value[gameId].orEmpty())

    override suspend fun saveLucky(card: BingoCard, newPattern: WinPattern?, activate: PatternId?): AppResult<LuckySaveOutcome> {
        writeGate?.await()
        if (failWrites) return AppResult.Failure(AppError.Storage)
        luckyOutcomes.removeFirstOrNull()?.let { outcome ->
            if (outcome == LuckySaveOutcome.SHAPE_TAKEN) onShapeTaken()
            return AppResult.Success(outcome)
        }
        saveCount++
        cards.value = cards.value.filterNot { it.id == card.id } + card
        if (newPattern != null) customPatterns.value = customPatterns.value + newPattern
        if (activate != null) active.value = active.value + (card.gameId to (active.value[card.gameId].orEmpty() + activate))
        return AppResult.Success(LuckySaveOutcome.SAVED)
    }

    // Spec 006: import's Save all.

    /** Every new lucky Pattern saved by [saveImport], in order. */
    val importedPatterns = mutableListOf<WinPattern>()

    /** Every Pattern made active by [saveImport], in order. */
    val importedActivations = mutableListOf<PatternId>()

    override suspend fun saveImport(
        gameId: GameId,
        cards: List<BingoCard>,
        newPatterns: List<WinPattern>,
        activate: List<PatternId>,
    ): AppResult<LuckySaveOutcome> {
        writeGate?.await()
        if (failWrites) return AppResult.Failure(AppError.Storage)
        luckyOutcomes.removeFirstOrNull()?.let { return AppResult.Success(it) }
        saveCount++
        this.cards.value = this.cards.value + cards
        customPatterns.value = customPatterns.value + newPatterns
        importedPatterns += newPatterns
        importedActivations += activate
        active.value = active.value + (gameId to (active.value[gameId].orEmpty() + activate))
        return AppResult.Success(LuckySaveOutcome.SAVED)
    }

    override suspend fun delete(id: CardId): AppResult<Unit> {
        writeGate?.await()
        if (failWrites) return AppResult.Failure(AppError.Storage)
        deleteCount++
        cards.value = cards.value.filterNot { it.id == id }
        return AppResult.Success(Unit)
    }
}
