package com.beam.bingle.di

import com.beam.bingle.core.common.DispatcherProvider
import com.beam.bingle.core.common.IdGenerator
import com.beam.bingle.core.database.ActivePatternEntity
import com.beam.bingle.core.database.CallEntity
import com.beam.bingle.core.database.CardDao
import com.beam.bingle.core.database.CardEntity
import com.beam.bingle.core.database.FinishedGameRow
import com.beam.bingle.core.database.GameDao
import com.beam.bingle.core.database.GameEntity
import com.beam.bingle.core.database.PlayDao
import com.beam.bingle.core.database.PlayRows
import com.beam.bingle.core.database.WinEntity
import com.beam.bingle.core.model.CardId
import com.beam.bingle.core.model.GameId
import com.beam.bingle.feature.cards.di.cardsModule
import com.beam.bingle.feature.cards.presentation.CardEditorViewModel
import com.beam.bingle.feature.cards.presentation.CardListViewModel
import com.beam.bingle.feature.games.presentation.CreateGameViewModel
import com.beam.bingle.feature.games.presentation.GameDetailViewModel
import com.beam.bingle.feature.games.presentation.HomeViewModel
import com.beam.bingle.feature.history.di.historyModule
import com.beam.bingle.feature.history.presentation.FinishedGameViewModel
import com.beam.bingle.feature.history.presentation.HistoryViewModel
import com.beam.bingle.feature.play.di.playModule
import com.beam.bingle.feature.play.presentation.PlayEntryViewModel
import com.beam.bingle.feature.play.presentation.PlayViewModel
import kotlin.test.AfterTest
import kotlin.test.BeforeTest
import kotlin.test.Test
import kotlin.test.assertNotNull
import kotlin.test.assertTrue
import kotlin.time.Clock
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.setMain
import org.koin.core.context.stopKoin
import org.koin.core.parameter.parametersOf
import org.koin.dsl.koinApplication
import org.koin.dsl.module
import org.koin.test.KoinTest
import org.koin.test.get

@OptIn(ExperimentalCoroutinesApi::class)
class AppModulesTest : KoinTest {
    @BeforeTest
    fun setUp() {
        Dispatchers.setMain(UnconfinedTestDispatcher())
    }

    @AfterTest
    fun tearDown() {
        stopKoin()
        Dispatchers.resetMain()
    }

    @Test
    fun `app graph resolves core bindings`() {
        initKoin()

        assertNotNull(get<DispatcherProvider>())
        assertNotNull(get<IdGenerator>())
        assertNotNull(get<Clock>())
    }

    @Test
    fun `production modules resolve every view model`() {
        // Only the DAO is replaced: the platform database builder needs a real device context.
        val noDatabase = module {
            single<GameDao> {
                object : GameDao {
                    override fun observeActive(): Flow<List<GameEntity>> = flowOf(emptyList())
                    override fun observeById(id: String): Flow<GameEntity?> = flowOf(null)
                    override suspend fun getById(id: String): GameEntity? = null
                    override fun observeFinished(): Flow<List<FinishedGameRow>> = flowOf(emptyList())
                    override suspend fun insert(game: GameEntity) = Unit
                }
            }
            single<CardDao> {
                object : CardDao {
                    override fun observeByGame(gameId: String): Flow<List<CardEntity>> = flowOf(emptyList())
                    override suspend fun getById(id: String): CardEntity? = null
                    override suspend fun upsert(card: CardEntity) = Unit
                    override suspend fun delete(id: String) = Unit
                }
            }
            single<PlayDao> { FakePlayDao() }
        }
        val koin = koinApplication {
            allowOverride(true)
            modules(appModules + noDatabase)
        }.koin

        assertNotNull(koin.get<HomeViewModel>())
        assertNotNull(koin.get<CreateGameViewModel>())
        assertNotNull(koin.get<GameDetailViewModel> { parametersOf(GameId("a")) })
        assertNotNull(koin.get<CardListViewModel> { parametersOf(GameId("a")) })
        assertNotNull(koin.get<CardEditorViewModel> { parametersOf(GameId("a")) })
        assertNotNull(koin.get<CardEditorViewModel> { parametersOf(GameId("a"), CardId("c")) })
        assertNotNull(koin.get<PlayEntryViewModel> { parametersOf(GameId("a")) })
        assertNotNull(koin.get<PlayViewModel> { parametersOf(GameId("a")) })
        assertNotNull(koin.get<HistoryViewModel>())
        assertNotNull(koin.get<FinishedGameViewModel> { parametersOf(GameId("a")) })
        koin.close()
    }

    @Test
    fun `the cards feature is part of the app graph`() {
        assertTrue(cardsModule in appModules)
    }

    @Test
    fun `the play feature is part of the app graph`() {
        assertTrue(playModule in appModules)
    }

    @Test
    fun `the history feature is part of the app graph`() {
        assertTrue(historyModule in appModules)
    }
}

/** A PlayDao with nothing in it. Its helpers are protected, so only a subclass can provide them. A copy of feature/play's test fake (tech-debt #9). */
private class FakePlayDao : PlayDao() {
    override fun observePlayChanges(gameId: String): Flow<Int> = flowOf(0)
    override suspend fun loadPlay(gameId: String): PlayRows = PlayRows(emptyList(), emptyList(), emptyList(), emptyList())
    override fun observeCalls(gameId: String): Flow<List<CallEntity>> = flowOf(emptyList())
    override fun observeCallCount(gameId: String): Flow<Int> = flowOf(0)
    override fun observeActivePatternIds(gameId: String): Flow<List<String>> = flowOf(emptyList())
    override fun observeWins(gameId: String): Flow<List<WinEntity>> = flowOf(emptyList())
    override fun observeIsFinished(gameId: String): Flow<Boolean> = flowOf(false)
    override suspend fun finishedAt(gameId: String): Long? = null
    override suspend fun markFinished(gameId: String, atEpochMs: Long): Int = 0
    override suspend fun cards(gameId: String): List<CardEntity> = emptyList()
    override suspend fun calls(gameId: String): List<CallEntity> = emptyList()
    override suspend fun activePatternIds(gameId: String): List<String> = emptyList()
    override suspend fun wins(gameId: String): List<WinEntity> = emptyList()
    override suspend fun lastSeq(gameId: String): Int? = null
    override suspend fun lastCall(gameId: String): CallEntity? = null
    override suspend fun insertCall(call: CallEntity) = Unit
    override suspend fun deleteCall(call: CallEntity) = Unit
    override suspend fun clearActivePatterns(gameId: String) = Unit
    override suspend fun insertActivePatterns(patterns: List<ActivePatternEntity>) = Unit
    override suspend fun insertWins(wins: List<WinEntity>) = Unit
    override suspend fun deleteWins(wins: List<WinEntity>) = Unit
}
