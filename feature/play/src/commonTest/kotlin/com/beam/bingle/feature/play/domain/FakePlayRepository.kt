package com.beam.bingle.feature.play.domain

import com.beam.bingle.core.common.AppError
import com.beam.bingle.core.common.AppResult
import com.beam.bingle.core.model.BingoCard
import com.beam.bingle.core.model.CardId
import com.beam.bingle.core.model.GameId
import com.beam.bingle.core.model.PatternId
import com.beam.bingle.core.model.Win
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.update
import kotlin.time.Instant

/** One Game's play state in memory, with the same rules as the real storage: a repeated Call or win fails, storing nothing. */
internal class FakePlayRepository(vararg cards: BingoCard) : PlayRepository {
    val state = MutableStateFlow(PlaySnapshot(cards.toList(), emptyList(), emptySet(), emptyList()))
    var failWrites = false
    var writeCount = 0

    /** When set, observing fails with this exception, like a broken database read. */
    var observeFailure: Exception? = null

    /** When set, writes suspend until the test completes it, so a write can be "in progress". */
    var writeGate: CompletableDeferred<Unit>? = null

    var cards: List<BingoCard>
        get() = state.value.cards
        set(value) = state.update { s -> s.copy(cards = value, wins = s.wins.filter { w -> value.any { it.id == w.cardId } }) }

    override fun observeSnapshot(gameId: GameId): Flow<PlaySnapshot> = state.map {
        observeFailure?.let { throw it }
        it
    }

    override fun observeEntry(gameId: GameId): Flow<PlayEntry> = state.map {
        observeFailure?.let { throw it }
        PlayEntry(completeCards = it.cards.count { card -> !card.isDraft }, callCount = it.calls.size, isFinished = it.isFinished)
    }

    override suspend fun recordCall(gameId: GameId, number: Int, wins: List<Win>): AppResult<Unit> = write {
        val s = state.value
        check(number !in s.calls && wins.none { w -> s.wins.any { it.sameKey(w) } })
        state.value = s.copy(calls = s.calls + number, wins = s.wins + wins)
    }

    /** Like the real one: the Call goes with the wins it won, then [changes] are applied; false when it isn't a Call. */
    override suspend fun removeCall(gameId: GameId, number: Int, changes: WinChanges): AppResult<Boolean> = write {
        val s = state.value
        if (number !in s.calls) return@write false
        val kept = s.wins.filter { it.callNumber != number } - changes.remove.toSet()
        check(changes.add.none { w -> kept.any { it.sameKey(w) } })
        state.value = s.copy(calls = s.calls - number, wins = kept + changes.add)
        true
    }

    override suspend fun setActivePatterns(gameId: GameId, ids: Set<PatternId>, newWins: List<Win>): AppResult<Unit> = write {
        val s = state.value
        check(newWins.none { w -> s.wins.any { it.sameKey(w) } })
        state.value = s.copy(activePatterns = ids, wins = s.wins + newWins)
    }

    override suspend fun applyWinChanges(gameId: GameId, changes: WinChanges): AppResult<Unit> = write {
        val s = state.value
        val kept = s.wins - changes.remove.toSet()
        check(changes.add.none { w -> kept.any { it.sameKey(w) } })
        state.value = s.copy(wins = kept + changes.add)
    }

    /** Like the real one: the Card's wins go with it (FK cascade); false when the Game has no such Card. */
    override suspend fun deleteCard(gameId: GameId, cardId: CardId): AppResult<Boolean> = write {
        if (state.value.cards.none { it.id == cardId }) return@write false
        cards = state.value.cards.filterNot { it.id == cardId }
        true
    }

    /** When each finish happened, so a test can check a Game is finished once. */
    val finishedAt = mutableListOf<Instant>()

    override suspend fun finishGame(gameId: GameId, at: Instant): AppResult<Boolean> = write(allowFinished = true) {
        val s = state.value
        if (s.isFinished || s.calls.isEmpty()) return@write false
        finishedAt += at
        state.value = s.copy(isFinished = true)
        true
    }

    private suspend fun <T> write(allowFinished: Boolean = false, block: () -> T): AppResult<T> {
        writeGate?.await()
        if (failWrites) return AppResult.Failure(AppError.Storage)
        // Like the real DAO: a finished Game refuses every Play write.
        if (!allowFinished && state.value.isFinished) return AppResult.Failure(AppError.Storage)
        writeCount++
        return AppResult.Success(block())
    }

    private fun Win.sameKey(other: Win) = cardId == other.cardId && patternId == other.patternId
}
