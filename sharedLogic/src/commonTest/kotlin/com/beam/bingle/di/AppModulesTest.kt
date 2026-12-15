package com.beam.bingle.di

import com.beam.bingle.core.common.DispatcherProvider
import com.beam.bingle.core.common.IdGenerator
import com.beam.bingle.core.database.CardDao
import com.beam.bingle.core.database.CardEntity
import com.beam.bingle.core.database.FinishedGameRow
import com.beam.bingle.core.database.GameContentsRow
import com.beam.bingle.core.database.GameDao
import com.beam.bingle.core.database.GameEntity
import com.beam.bingle.core.database.PatternDao
import com.beam.bingle.core.database.PlayDao
import com.beam.bingle.core.database.testing.FakePatternDao
import com.beam.bingle.core.database.testing.FakePlayDao
import com.beam.bingle.core.model.CardId
import com.beam.bingle.core.model.GameId
import com.beam.bingle.core.model.PatternId
import com.beam.bingle.feature.cards.di.cardsModule
import com.beam.bingle.feature.cards.presentation.CardEditorViewModel
import com.beam.bingle.feature.cards.presentation.CardListViewModel
import com.beam.bingle.feature.games.presentation.CreateGameViewModel
import com.beam.bingle.feature.games.presentation.GameDetailViewModel
import com.beam.bingle.feature.games.presentation.HomeViewModel
import com.beam.bingle.feature.history.di.historyModule
import com.beam.bingle.feature.history.presentation.FinishedGameViewModel
import com.beam.bingle.feature.history.presentation.HistoryViewModel
import com.beam.bingle.feature.patterns.di.patternsModule
import com.beam.bingle.feature.patterns.presentation.BuiltInPatternNames
import com.beam.bingle.feature.patterns.presentation.PatternEditorViewModel
import com.beam.bingle.feature.patterns.presentation.PatternLibraryViewModel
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
                    override suspend fun update(id: String, nickname: String, date: String): Int = 0
                    override fun observeContents(id: String): Flow<GameContentsRow> = flowOf(GameContentsRow(0, 0))
                    override suspend fun delete(id: String): Int = 0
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
            single<PatternDao> { FakePatternDao() }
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
        assertNotNull(koin.get<PatternLibraryViewModel>())
        assertNotNull(koin.get<PatternEditorViewModel> { parametersOf(BuiltInPatternNames(emptyList())) })
        assertNotNull(koin.get<PatternEditorViewModel> { parametersOf(BuiltInPatternNames(emptyList()), PatternId("p")) })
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

    @Test
    fun `the patterns feature is part of the app graph`() {
        assertTrue(patternsModule in appModules)
    }
}
