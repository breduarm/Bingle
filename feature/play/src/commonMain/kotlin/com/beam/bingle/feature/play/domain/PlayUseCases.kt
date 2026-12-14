package com.beam.bingle.feature.play.domain

import com.beam.bingle.core.common.AppResult
import com.beam.bingle.core.model.GameId
import com.beam.bingle.core.model.PatternId
import com.beam.bingle.core.model.Win
import com.beam.bingle.core.model.WinPattern
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.combine
import kotlin.time.Clock

/** A Game's snapshot together with the Patterns it can use. */
internal data class PlayData(val snapshot: PlaySnapshot, val patterns: List<WinPattern>)

/** See [PlayRepository.observeSnapshot]: collectors must catch failures. */
internal class ObservePlayUseCase(private val repository: PlayRepository, private val catalog: PatternCatalog) {
    operator fun invoke(gameId: GameId): Flow<PlayData> =
        combine(repository.observeSnapshot(gameId), catalog.observePatterns(), ::PlayData)
}

internal class ObservePlayEntryUseCase(private val repository: PlayRepository) {
    operator fun invoke(gameId: GameId): Flow<PlayEntry> = repository.observeEntry(gameId)
}

/** The result of entering a number: what [PlayRules.onCall] decided, or a failed write that stored nothing. */
internal sealed interface EnterCallResult {
    data class Done(val outcome: CallOutcome) : EnterCallResult

    data object Failed : EnterCallResult
}

internal class EnterCallUseCase(private val repository: PlayRepository) {
    suspend operator fun invoke(gameId: GameId, data: PlayData, number: Int): EnterCallResult {
        val outcome = PlayRules.onCall(data.snapshot, data.patterns, number)
        if (outcome !is CallOutcome.Recorded) return EnterCallResult.Done(outcome)
        requireWinsOf(data.snapshot, outcome.newWins)
        return when (repository.recordCall(gameId, outcome.number, outcome.newWins)) {
            is AppResult.Success -> EnterCallResult.Done(outcome)
            is AppResult.Failure -> EnterCallResult.Failed
        }
    }
}

/** No confirmation (AC-22); its wins go with it. */
internal class UndoCallUseCase(private val repository: PlayRepository) {
    suspend operator fun invoke(gameId: GameId): AppResult<Int?> = repository.undoLastCall(gameId)
}

/**
 * Makes [ids] the active Patterns. Returns the wins that activating them produced, to announce (AC-29).
 * Wins to remove after a Card edit are left to [ReconcileWinsUseCase], which runs on every snapshot.
 */
internal class SetActivePatternsUseCase(private val repository: PlayRepository) {
    suspend operator fun invoke(gameId: GameId, data: PlayData, ids: Set<PatternId>): AppResult<List<Win>> {
        val added = PlayRules.reconcile(data.snapshot.copy(activePatterns = ids), data.patterns).add
        requireWinsOf(data.snapshot, added)
        return when (val result = repository.setActivePatterns(gameId, ids, added)) {
            is AppResult.Success -> AppResult.Success(added)
            is AppResult.Failure -> result
        }
    }
}

/** Brings the wins in line with the Cards and active Patterns (AC-31, AC-32). Returns the added wins, to announce. */
internal class ReconcileWinsUseCase(private val repository: PlayRepository) {
    suspend operator fun invoke(gameId: GameId, data: PlayData): AppResult<List<Win>> {
        // A finished Game is kept exactly as it was (spec 004 AC-6).
        if (data.snapshot.isFinished) return AppResult.Success(emptyList())
        val changes = PlayRules.reconcile(data.snapshot, data.patterns)
        if (changes.isEmpty) return AppResult.Success(emptyList())
        requireWinsOf(data.snapshot, changes.add)
        return when (val result = repository.applyWinChanges(gameId, changes)) {
            is AppResult.Success -> AppResult.Success(changes.add)
            is AppResult.Failure -> result
        }
    }
}

/** Finishes the Game now (spec 004 AC-4). Success(true) when it was finished by this call. */
internal class FinishGameUseCase(private val repository: PlayRepository, private val clock: Clock) {
    suspend operator fun invoke(gameId: GameId): AppResult<Boolean> = repository.finishGame(gameId, clock.now())
}

/**
 * A win's Card must belong to the Game (`WinEntity` invariant, which the database can't check). [PlayRules]
 * only builds wins from the snapshot's Cards, so this guards against a programming error.
 */
private fun requireWinsOf(snapshot: PlaySnapshot, wins: List<Win>) {
    val cardIds = snapshot.cards.map { it.id }.toSet()
    require(wins.all { it.cardId in cardIds }) { "a win's card must belong to the game" }
}
