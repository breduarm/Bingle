package com.beam.bingle.ui.navigation

import androidx.compose.runtime.Composable
import androidx.lifecycle.Lifecycle
import androidx.navigation.NavBackStackEntry
import androidx.navigation.NavDestination.Companion.hasRoute
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.rememberNavController
import androidx.navigation.toRoute
import com.beam.bingle.ui.cards.CardEditorRoute
import com.beam.bingle.ui.games.CreateGameRoute
import com.beam.bingle.ui.games.GameDetailRoute
import com.beam.bingle.ui.games.HomeRoute
import com.beam.bingle.ui.play.PlayRoute
import kotlinx.serialization.Serializable

/** App-level routes. Features expose screens; only this layer navigates between them (ADR-0008). */
@Serializable
internal data object Home

@Serializable
internal data object CreateGame

@Serializable
internal data class GameDetail(val gameId: String)

@Serializable
internal data class Play(val gameId: String)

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
            )
        }
        // Back pops Play with no prompt: nothing in it is ever unsaved (spec 003 AC-33).
        composable<Play> { entry -> PlayRoute(gameId = entry.toRoute<Play>().gameId) }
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
