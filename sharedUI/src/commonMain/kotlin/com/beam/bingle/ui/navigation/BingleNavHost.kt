package com.beam.bingle.ui.navigation

import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.navigation.NavBackStackEntry
import androidx.navigation.NavDestination.Companion.hasRoute
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.rememberNavController
import androidx.navigation.toRoute
import com.beam.bingle.ui.cards.CardEditorRoute
import com.beam.bingle.ui.games.CreateGameRoute
import com.beam.bingle.ui.games.EditGameRoute
import com.beam.bingle.ui.games.GameDetailRoute
import com.beam.bingle.ui.games.HomeRoute
import com.beam.bingle.ui.history.FinishedGameRoute
import com.beam.bingle.ui.history.HistoryRoute
import com.beam.bingle.ui.patterns.PatternEditorRoute
import com.beam.bingle.ui.patterns.PatternLibraryRoute
import com.beam.bingle.ui.play.PlayRoute
import com.beam.bingle.ui.settings.SettingsScreen
import kotlinx.serialization.Serializable

/** App-level routes. Features expose screens; only this layer navigates between them (ADR-0008). */
@Serializable
internal data object Home

@Serializable
internal data object CreateGame

@Serializable
internal data class GameDetail(val gameId: String)

/** "Edit game" for an active or finished Game (spec 008). */
@Serializable
internal data class EditGame(val gameId: String)

@Serializable
internal data class Play(val gameId: String)

/** Finished Games (spec 004). */
@Serializable
internal data object History

@Serializable
internal data class FinishedGame(val gameId: String)

/** Settings, and the Pattern library under it (spec 005). */
@Serializable
internal data object Settings

@Serializable
internal data object Patterns

/** [patternId] is null for a new Pattern. [fromPicker]: a save hands the new Pattern back to Play (spec 005 AC-28). */
@Serializable
internal data class PatternEditor(val patternId: String? = null, val fromPicker: Boolean = false)

/** The saved-state key Play reads for a Pattern created from its picker. */
private const val CREATED_PATTERN_KEY = "createdPatternId"

/** [cardId] is null for a new Card. */
@Serializable
internal data class CardEditor(val gameId: String, val cardId: String? = null)

@Composable
fun BingleNavHost() {
    val navController = rememberNavController()
    NavHost(navController = navController, startDestination = Home) {
        composable<Home> { entry ->
            // Ignore taps while Home is leaving (e.g. a fast double tap), so a route is never pushed twice.
            HomeRoute(
                onCreateGame = { if (entry.isResumed()) navController.navigate(CreateGame) },
                onOpenGame = { gameId -> if (entry.isResumed()) navController.navigate(GameDetail(gameId)) },
                onOpenHistory = { if (entry.isResumed()) navController.navigate(History) },
                onOpenSettings = { if (entry.isResumed()) navController.navigate(Settings) },
                // Sent once per launch, possibly before Home is resumed; Create game stacks on Home, so Cancel and
                // back from its Game detail both land on Home (spec 008 AC-7 to AC-9).
                onLaunchCreateGame = { if (navController.currentBackStackEntry == entry) navController.navigate(CreateGame) },
            )
        }
        composable<CreateGame> {
            CreateGameRoute(
                // Replace Create game, so back from Game detail returns to Home (AC-10, AC-17).
                onCreated = { gameId ->
                    if (navController.currentBackStackEntry?.destination?.hasRoute<CreateGame>() == true) {
                        navController.navigate(GameDetail(gameId)) { popUpTo<CreateGame> { inclusive = true } }
                    }
                },
                // Pops only Create game: a repeated Close can never pop Home.
                onClose = { navController.popBackStack<CreateGame>(inclusive = true) },
            )
        }
        composable<GameDetail> { entry ->
            val gameId = entry.toRoute<GameDetail>().gameId
            GameDetailRoute(
                gameId = gameId,
                // Straight to a blank editor until spec 006 adds the import chooser (spec 002 AC-3).
                onAddCard = { if (entry.isResumed()) navController.navigate(CardEditor(gameId)) },
                onOpenCard = { cardId -> if (entry.isResumed()) navController.navigate(CardEditor(gameId, cardId)) },
                onPlay = { if (entry.isResumed()) navController.navigate(Play(gameId)) },
                onEditGame = { if (entry.isResumed()) navController.navigate(EditGame(gameId)) },
                // A finished Game never shows here (spec 004 AC-7). Pops only this entry, once.
                onFinished = { if (navController.currentBackStackEntry == entry) navController.popBackStack() },
                // Spec 009 AC-7: back to Home, which Game detail is always opened from.
                onDeleted = { if (navController.currentBackStackEntry == entry) navController.popBackStack() },
            )
        }
        // Back pops Play with no prompt: nothing in it is ever unsaved (spec 003 AC-33).
        composable<Play> { entry ->
            val createdPatternId by entry.savedStateHandle.getStateFlow<String?>(CREATED_PATTERN_KEY, null).collectAsStateWithLifecycle()
            PlayRoute(
                gameId = entry.toRoute<Play>().gameId,
                // The picker sheet stays in Play's state while the editor is on top, and shows again on return (AC-28).
                onNewPattern = { if (entry.isResumed()) navController.navigate(PatternEditor(fromPicker = true)) },
                createdPatternId = createdPatternId,
                onCreatedPatternHandled = { entry.savedStateHandle[CREATED_PATTERN_KEY] = null },
                // Land on History with the Game on top; back goes to Home, not Play or Game detail (spec 004 AC-4).
                onFinished = {
                    if (navController.currentBackStackEntry == entry) {
                        navController.navigate(History) { popUpTo<Home> { inclusive = false } }
                    }
                },
            )
        }
        composable<History> { entry ->
            HistoryRoute(onOpenGame = { gameId -> if (entry.isResumed()) navController.navigate(FinishedGame(gameId)) })
        }
        composable<FinishedGame> { entry ->
            val gameId = entry.toRoute<FinishedGame>().gameId
            FinishedGameRoute(
                gameId = gameId,
                onEditGame = { if (entry.isResumed()) navController.navigate(EditGame(gameId)) },
                // Spec 009 AC-8: back to History.
                onDeleted = { if (navController.currentBackStackEntry == entry) navController.popBackStack() },
            )
        }
        composable<EditGame> { entry ->
            // Pops only the editor, once: a repeated close can never pop the screen below.
            EditGameRoute(
                gameId = entry.toRoute<EditGame>().gameId,
                onClose = { if (navController.currentBackStackEntry == entry) navController.popBackStack() },
            )
        }
        composable<Settings> { entry ->
            SettingsScreen(onOpenPatterns = { if (entry.isResumed()) navController.navigate(Patterns) })
        }
        composable<Patterns> { entry ->
            PatternLibraryRoute(
                onNewPattern = { if (entry.isResumed()) navController.navigate(PatternEditor()) },
                onOpenPattern = { patternId -> if (entry.isResumed()) navController.navigate(PatternEditor(patternId)) },
            )
        }
        composable<PatternEditor> { entry ->
            val route = entry.toRoute<PatternEditor>()
            PatternEditorRoute(
                patternId = route.patternId,
                onSaved = { patternId ->
                    if (navController.currentBackStackEntry == entry) {
                        if (route.fromPicker) navController.previousBackStackEntry?.savedStateHandle?.set(CREATED_PATTERN_KEY, patternId)
                        navController.popBackStack()
                    }
                },
                // Pops only the editor, once: a repeated close can never pop the screen below.
                onClose = { if (navController.currentBackStackEntry == entry) navController.popBackStack() },
            )
        }
        composable<CardEditor> { entry ->
            val route = entry.toRoute<CardEditor>()
            CardEditorRoute(
                gameId = route.gameId,
                cardId = route.cardId,
                // Pops only the editor: a repeated Close can never pop Game detail.
                onClose = { navController.popBackStack<CardEditor>(inclusive = true) },
            )
        }
    }
}

private fun NavBackStackEntry.isResumed(): Boolean = lifecycle.currentState == Lifecycle.State.RESUMED
