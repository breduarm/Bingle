package com.beam.bingle.feature.games.domain

import com.beam.bingle.core.common.AppError
import com.beam.bingle.core.common.AppResult
import com.beam.bingle.core.model.Game
import com.beam.bingle.core.model.GameId
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.emitAll
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.map
import kotlinx.datetime.LocalDate

/** In-memory [GameRepository]. Lists active Games only and orders them like the real one (date desc, then createdAt desc) unless [sortLikeDao] is false. */
internal class FakeGameRepository : GameRepository {
    private val games = MutableStateFlow<List<Game>>(emptyList())

    /** When false, observers get Games in insertion order, to prove callers don't re-sort. */
    var sortLikeDao = true

    /** When set, observing fails with this exception, like a broken database read. */
    var readFailure: Exception? = null

    /** When true, [create] fails with a storage error and saves nothing. */
    var failOnCreate = false

    /** When set, [create] suspends until the test completes it, so a save can be "in progress". */
    var createGate: CompletableDeferred<Unit>? = null

    /** Every call to [create], including failed ones. */
    var createCalls = 0
        private set

    /** When set, [observeGame] waits for it before its first value, so a load can be "in progress". */
    var observeGate: CompletableDeferred<Unit>? = null

    /** When true, [update] fails with a storage error and changes nothing. */
    var failOnUpdate = false

    /** When set, [update] suspends until the test completes it, so a save can be "in progress". */
    var updateGate: CompletableDeferred<Unit>? = null

    /** Every call to [update], including failed ones. */
    var updateCalls = 0
        private set

    /** Cards (Drafts included) and Calls per Game; a Game not listed has none. */
    val contents = MutableStateFlow<Map<GameId, GameContents>>(emptyMap())

    /** Active Patterns per Game; with [contents], decides each Game's [SetupStep] as the real repository does. */
    val activePatternCounts = MutableStateFlow<Map<GameId, Int>>(emptyMap())

    /** Lucky Cards, Drafts included, per Game (spec 014 AC-33). */
    val luckyCardCounts = MutableStateFlow<Map<GameId, Int>>(emptyMap())

    /** When true, [delete] fails with a storage error and deletes nothing. */
    var failOnDelete = false

    /** When set, [delete] suspends until the test completes it, so a delete can be "in progress". */
    var deleteGate: CompletableDeferred<Unit>? = null

    /** When true, [delete] removes the Game before waiting on [deleteGate], as Room's observer can see the row go before the call returns. */
    var removeBeforeDeleteGate = false

    /** Every call to [delete] and [deleteAll], including failed ones. */
    var deleteCalls = 0
        private set

    val saved: List<Game> get() = games.value

    fun add(vararg game: Game) {
        games.value = games.value + game
    }

    fun remove(id: GameId) {
        games.value = games.value.filterNot { it.id == id }
    }

    override fun observeActiveGames(): Flow<List<GameWithSetup>> = readFailure?.let { failure -> flow { throw failure } }
        ?: combine(games, contents, activePatternCounts, luckyCardCounts) { all, cards, patterns, luckyCardCounts ->
            val list = all.filter { it.finishedAt == null } // active only, like the real repository
            val ordered = if (sortLikeDao) list.sortedWith(compareByDescending<Game> { it.date }.thenByDescending { it.createdAt }) else list
            ordered.map { GameWithSetup(it, SetupRules.resumeStep(cards[it.id]?.cardCount ?: 0, luckyCardCounts[it.id] ?: 0, patterns[it.id] ?: 0)) }
        }

    override fun observeGame(id: GameId): Flow<Game?> = readFailure?.let { failure -> flow { throw failure } }
        ?: flow {
            observeGate?.await()
            emitAll(games.map { list -> list.firstOrNull { it.id == id } })
        }

    override suspend fun create(game: Game): AppResult<Unit> {
        createCalls++
        createGate?.await()
        if (failOnCreate) return AppResult.Failure(AppError.Storage)
        games.value = games.value + game
        return AppResult.Success(Unit)
    }

    override suspend fun update(id: GameId, nickname: String, date: LocalDate): AppResult<Boolean> {
        updateCalls++
        updateGate?.await()
        if (failOnUpdate) return AppResult.Failure(AppError.Storage)
        if (games.value.none { it.id == id }) return AppResult.Success(false)
        games.value = games.value.map { if (it.id == id) it.copy(nickname = nickname, date = date) else it }
        return AppResult.Success(true)
    }

    override fun observeContents(id: GameId): Flow<GameContents> = readFailure?.let { failure -> flow { throw failure } }
        ?: contents.map { it[id] ?: GameContents(0, 0) }

    override suspend fun delete(id: GameId): AppResult<Boolean> {
        deleteCalls++
        if (removeBeforeDeleteGate) games.value = games.value.filterNot { it.id == id }
        deleteGate?.await()
        if (failOnDelete) return AppResult.Failure(AppError.Storage)
        if (games.value.none { it.id == id }) return AppResult.Success(false)
        games.value = games.value.filterNot { it.id == id }
        contents.value = contents.value - id
        return AppResult.Success(true)
    }

    override fun observeCounts(): Flow<GameCounts> = readFailure?.let { failure -> flow { throw failure } }
        ?: games.map { all -> GameCounts(active = all.count { it.finishedAt == null }, finished = all.count { it.finishedAt != null }) }

    /** Fails and waits like [delete]: [failOnDelete], [deleteGate]. */
    override suspend fun deleteAll(): AppResult<Int> {
        deleteCalls++
        deleteGate?.await()
        if (failOnDelete) return AppResult.Failure(AppError.Storage)
        val count = games.value.size
        games.value = emptyList()
        contents.value = emptyMap()
        return AppResult.Success(count)
    }
}
