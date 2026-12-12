package com.beam.bingle.feature.games.domain

import com.beam.bingle.core.common.AppError
import com.beam.bingle.core.common.AppResult
import com.beam.bingle.core.model.Game
import com.beam.bingle.core.model.GameId
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.map

/** In-memory [GameRepository]. Orders like the real one (date desc, then createdAt desc) unless [sortLikeDao] is false. */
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

    val saved: List<Game> get() = games.value

    fun add(vararg game: Game) {
        games.value = games.value + game
    }

    override fun observeActiveGames(): Flow<List<Game>> = readFailure?.let { failure -> flow { throw failure } }
        ?: games.map { list ->
            if (sortLikeDao) list.sortedWith(compareByDescending<Game> { it.date }.thenByDescending { it.createdAt }) else list
        }

    override fun observeGame(id: GameId): Flow<Game?> = readFailure?.let { failure -> flow { throw failure } }
        ?: games.map { list -> list.firstOrNull { it.id == id } }

    override suspend fun create(game: Game): AppResult<Unit> {
        createCalls++
        createGate?.await()
        if (failOnCreate) return AppResult.Failure(AppError.Storage)
        games.value = games.value + game
        return AppResult.Success(Unit)
    }
}
