package com.beam.bingle.ui.navigation

import androidx.compose.runtime.Composable
import androidx.compose.runtime.State
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.navigation.NavBackStackEntry
import androidx.navigation.NavController
import androidx.navigation.NavDestination.Companion.hasRoute
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.rememberNavController
import androidx.navigation.toRoute
import com.beam.bingle.feature.games.domain.SetupStep
import com.beam.bingle.ui.cards.CardEditorRoute
import com.beam.bingle.ui.cards.SetupCardsRoute
import com.beam.bingle.ui.cards.SetupLuckyCardsRoute
import com.beam.bingle.ui.cards.importing.ImportCameraScreen
import com.beam.bingle.ui.cards.importing.ImportCardEditorRoute
import com.beam.bingle.ui.cards.importing.ImportResult
import com.beam.bingle.ui.cards.importing.ImportRoute
import com.beam.bingle.ui.cards.importing.ImportSourceKind
import com.beam.bingle.ui.cards.importing.PendingImports
import com.beam.bingle.ui.cards.importing.rememberImportLauncher
import com.beam.bingle.ui.games.CreateGameRoute
import com.beam.bingle.ui.games.EditGameRoute
import com.beam.bingle.ui.games.GameDetailRoute
import com.beam.bingle.ui.games.HomeRoute
import com.beam.bingle.ui.games.SetupGameRoute
import com.beam.bingle.ui.history.FinishedGameRoute
import com.beam.bingle.ui.history.HistoryRoute
import com.beam.bingle.ui.patterns.PatternEditorRoute
import com.beam.bingle.ui.patterns.PatternLibraryRoute
import com.beam.bingle.ui.play.PlayRoute
import com.beam.bingle.ui.play.SetupPatternsRoute
import com.beam.bingle.ui.settings.SettingsRoute
import kotlinx.serialization.Serializable

/** App-level routes. Features expose screens; only this layer navigates between them (ADR-0008). */
@Serializable
internal data object Home

/** Setup step 1 for a new Game (spec 012 AC-1). */
@Serializable
internal data object CreateGame

/** Setup step 1 again, for a Game already saved (spec 012 AC-9). */
@Serializable
internal data class SetupGame(val gameId: String)

/** Setup step 2 (spec 012 AC-6 to AC-8). */
@Serializable
internal data class SetupCards(val gameId: String)

/** Setup step 3: the lucky Cards (spec 014 AC-3 to AC-5). */
@Serializable
internal data class SetupLuckyCards(val gameId: String)

/** Setup step 4 (spec 012 AC-10 to AC-12, spec 014 AC-1). */
@Serializable
internal data class SetupPatterns(val gameId: String)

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

/**
 * [patternId] is null for a new Pattern. [fromPicker]: a save hands the new Pattern back to the picker below it: Play,
 * setup step 4 or Game detail (spec 005 AC-28, spec 012). [lucky]: a new lucky Pattern (spec 014 AC-30a).
 */
@Serializable
internal data class PatternEditor(val patternId: String? = null, val fromPicker: Boolean = false, val lucky: Boolean = false)

/** The saved-state key a picker's screen reads for a Pattern created from it. */
private const val CREATED_PATTERN_KEY = "createdPatternId"

/** The import camera (spec 006 AC-4), for the Game an import was started in. */
@Serializable
internal data class ImportCamera(val gameId: String)

/** Processing and review of an import (spec 006 AC-10 to AC-40); [token] hands over its pages (`PendingImports`). */
@Serializable
internal data class Import(val gameId: String, val token: String)

/** The Card editor on Card [key] of the import below it (spec 006 AC-28). */
@Serializable
internal data class ImportCardEditor(val gameId: String, val token: String, val key: Int)

/** The saved-state key the screen an import started from reads what it added from (spec 006 AC-39). */
private const val IMPORT_RESULT_KEY = "importResult"

/** [cardId] is null for a new Card. [lucky]: a new lucky Card (spec 014 AC-6); an edited Card keeps its own kind. */
@Serializable
internal data class CardEditor(val gameId: String, val cardId: String? = null, val lucky: Boolean = false)

@Composable
fun BingleNavHost() {
    val navController = rememberNavController()
    NavHost(navController = navController, startDestination = Home) {
        composable<Home> { entry ->
            // Ignore taps while Home is leaving (e.g. a fast double tap), so a route is never pushed twice.
            HomeRoute(
                onCreateGame = { if (entry.isResumed()) navController.navigate(CreateGame) },
                onOpenGame = { gameId, step -> if (entry.isResumed()) navController.openGame(gameId, step) },
                onOpenHistory = { if (entry.isResumed()) navController.navigate(History) },
                onOpenSettings = { if (entry.isResumed()) navController.navigate(Settings) },
                // Sent once per launch, possibly before Home is resumed; Create game stacks on Home, so Cancel and
                // back out of the setup steps both land on Home (spec 008 AC-7 to AC-9, spec 012 AC-9).
                onLaunchCreateGame = { if (navController.currentBackStackEntry == entry) navController.navigate(CreateGame) },
            )
        }
        composable<CreateGame> {
            CreateGameRoute(
                // Spec 012 AC-3: on to step 2, with the saved Game's step 1 under it, so back edits it (AC-9).
                onCreated = { gameId ->
                    if (navController.currentBackStackEntry?.destination?.hasRoute<CreateGame>() == true) {
                        navController.navigate(SetupGame(gameId)) { popUpTo<CreateGame> { inclusive = true } }
                        navController.navigate(SetupCards(gameId))
                    }
                },
                // Pops only Create game: a repeated Close can never pop Home.
                onClose = { navController.popBackStack<CreateGame>(inclusive = true) },
            )
        }
        composable<SetupGame> { entry ->
            val gameId = entry.toRoute<SetupGame>().gameId
            SetupGameRoute(
                gameId = gameId,
                // A fresh step 1 under step 2 on each Next: the confirmed form stays locked (isSaving), so the
                // old entry must not be the one back returns to (spec 012 AC-9).
                onNext = {
                    if (navController.currentBackStackEntry == entry) {
                        navController.navigate(SetupGame(gameId)) { popUpTo<SetupGame> { inclusive = true } }
                        navController.navigate(SetupCards(gameId))
                    }
                },
                // Spec 012 AC-9: back to Home; the Game stays saved. Pops only this entry, once.
                onClose = { if (navController.currentBackStackEntry == entry) navController.popBackStack() },
            )
        }
        composable<SetupCards> { entry ->
            val gameId = entry.toRoute<SetupCards>().gameId
            val importResult by entry.importResult()
            SetupCardsRoute(
                gameId = gameId,
                onAddCard = { if (entry.isResumed()) navController.navigate(CardEditor(gameId)) },
                onImport = rememberImportStart(navController, entry, gameId),
                importResult = importResult,
                onImportResultShown = { entry.savedStateHandle[IMPORT_RESULT_KEY] = null },
                onOpenCard = { cardId -> if (entry.isResumed()) navController.navigate(CardEditor(gameId, cardId)) },
                // Spec 014 AC-2: on to the Lucky numbers step.
                onNext = { if (entry.isResumed()) navController.navigate(SetupLuckyCards(gameId)) },
                onBack = { if (navController.currentBackStackEntry == entry) navController.popBackStack() },
            )
        }
        composable<SetupLuckyCards> { entry ->
            val gameId = entry.toRoute<SetupLuckyCards>().gameId
            val importResult by entry.importResult()
            SetupLuckyCardsRoute(
                gameId = gameId,
                onAddCard = { if (entry.isResumed()) navController.navigate(CardEditor(gameId, lucky = true)) },
                onImport = rememberImportStart(navController, entry, gameId),
                importResult = importResult,
                onImportResultShown = { entry.savedStateHandle[IMPORT_RESULT_KEY] = null },
                onOpenCard = { cardId -> if (entry.isResumed()) navController.navigate(CardEditor(gameId, cardId)) },
                onNext = { if (entry.isResumed()) navController.navigate(SetupPatterns(gameId)) },
                onBack = { if (navController.currentBackStackEntry == entry) navController.popBackStack() },
            )
        }
        composable<SetupPatterns> { entry ->
            val gameId = entry.toRoute<SetupPatterns>().gameId
            val createdPatternId by entry.savedStateHandle.getStateFlow<String?>(CREATED_PATTERN_KEY, null).collectAsStateWithLifecycle()
            SetupPatternsRoute(
                gameId = gameId,
                // Spec 012 AC-11, AC-13: Game detail on top of Home; the steps are gone from back.
                onDone = {
                    if (navController.currentBackStackEntry == entry) {
                        navController.navigate(GameDetail(gameId)) { popUpTo<Home> { inclusive = false } }
                    }
                },
                onBack = { if (navController.currentBackStackEntry == entry) navController.popBackStack() },
                onNewPattern = { if (entry.isResumed()) navController.navigate(PatternEditor(fromPicker = true)) },
                createdPatternId = createdPatternId,
                onCreatedPatternHandled = { entry.savedStateHandle[CREATED_PATTERN_KEY] = null },
            )
        }
        composable<GameDetail> { entry ->
            val gameId = entry.toRoute<GameDetail>().gameId
            val createdPatternId by entry.savedStateHandle.getStateFlow<String?>(CREATED_PATTERN_KEY, null).collectAsStateWithLifecycle()
            val importResult by entry.importResult()
            GameDetailRoute(
                gameId = gameId,
                // "Enter manually" in the Add card menu (spec 006 AC-1); the menu also imports.
                onAddCard = { if (entry.isResumed()) navController.navigate(CardEditor(gameId)) },
                onImport = rememberImportStart(navController, entry, gameId),
                importResult = importResult,
                onImportResultShown = { entry.savedStateHandle[IMPORT_RESULT_KEY] = null },
                onAddLuckyCard = { if (entry.isResumed()) navController.navigate(CardEditor(gameId, lucky = true)) },
                onOpenCard = { cardId -> if (entry.isResumed()) navController.navigate(CardEditor(gameId, cardId)) },
                onPlay = { if (entry.isResumed()) navController.navigate(Play(gameId)) },
                onEditGame = { if (entry.isResumed()) navController.navigate(EditGame(gameId)) },
                // "New pattern" in the "Change" sheet (spec 012 AC-20); the sheet waits in its ViewModel.
                onNewPattern = { if (entry.isResumed()) navController.navigate(PatternEditor(fromPicker = true)) },
                createdPatternId = createdPatternId,
                onCreatedPatternHandled = { entry.savedStateHandle[CREATED_PATTERN_KEY] = null },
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
                // Card detail's "Edit" (spec 013 AC-12): back from the editor lands on Card detail, which lives in Play's state.
                onEditCard = { cardId -> if (entry.isResumed()) navController.navigate(CardEditor(entry.toRoute<Play>().gameId, cardId)) },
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
            SettingsRoute(onOpenPatterns = { if (entry.isResumed()) navController.navigate(Patterns) })
        }
        composable<Patterns> { entry ->
            PatternLibraryRoute(
                onNewPattern = { if (entry.isResumed()) navController.navigate(PatternEditor()) },
                onNewLuckyPattern = { if (entry.isResumed()) navController.navigate(PatternEditor(lucky = true)) },
                onOpenPattern = { patternId -> if (entry.isResumed()) navController.navigate(PatternEditor(patternId)) },
            )
        }
        composable<PatternEditor> { entry ->
            val route = entry.toRoute<PatternEditor>()
            PatternEditorRoute(
                patternId = route.patternId,
                lucky = route.lucky,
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
        composable<ImportCamera> { entry ->
            val gameId = entry.toRoute<ImportCamera>().gameId
            ImportCameraScreen(
                // The camera gives way to processing, so back from the import returns to where it started (AC-11).
                onDone = { pages ->
                    if (navController.currentBackStackEntry == entry) {
                        navController.navigate(Import(gameId, PendingImports.put(pages))) { popUpTo<ImportCamera> { inclusive = true } }
                    }
                },
                onClose = { if (navController.currentBackStackEntry == entry) navController.popBackStack() },
            )
        }
        composable<Import> { entry ->
            val route = entry.toRoute<Import>()
            ImportRoute(
                gameId = route.gameId,
                token = route.token,
                onOpenCard = { key -> if (entry.isResumed()) navController.navigate(ImportCardEditor(route.gameId, route.token, key)) },
                onClose = { if (navController.currentBackStackEntry == entry) navController.popBackStack() },
                // AC-39: back where it started, which says what was added.
                onDone = { result ->
                    if (navController.currentBackStackEntry == entry) {
                        navController.previousBackStackEntry?.savedStateHandle?.set(IMPORT_RESULT_KEY, result.encode())
                        navController.popBackStack()
                    }
                },
            )
        }
        composable<ImportCardEditor> { entry ->
            val route = entry.toRoute<ImportCardEditor>()
            // The import below keeps the Cards this editor changes.
            val importEntry = remember(entry) { navController.getBackStackEntry<Import>() }
            ImportCardEditorRoute(
                gameId = route.gameId,
                token = route.token,
                key = route.key,
                importOwner = importEntry,
                onClose = { if (navController.currentBackStackEntry == entry) navController.popBackStack() },
            )
        }
        composable<CardEditor> { entry ->
            val route = entry.toRoute<CardEditor>()
            CardEditorRoute(
                gameId = route.gameId,
                cardId = route.cardId,
                lucky = route.lucky,
                // Pops only the editor: a repeated Close can never pop Game detail.
                onClose = { navController.popBackStack<CardEditor>(inclusive = true) },
            )
        }
    }
}

/**
 * Opens a Game from Home where it left off (spec 012 AC-15, AC-16): Game detail once set up, or its setup step, with
 * the earlier steps under it, so back walks through them as in a new Game's setup (AC-9, AC-12).
 */
private fun NavController.openGame(gameId: String, step: SetupStep) {
    when (step) {
        SetupStep.Done -> navigate(GameDetail(gameId))
        SetupStep.Cards -> {
            navigate(SetupGame(gameId))
            navigate(SetupCards(gameId))
        }
        // Spec 014 AC-33.
        SetupStep.LuckyCards -> {
            navigate(SetupGame(gameId))
            navigate(SetupCards(gameId))
            navigate(SetupLuckyCards(gameId))
        }
        SetupStep.Patterns -> {
            navigate(SetupGame(gameId))
            navigate(SetupCards(gameId))
            navigate(SetupLuckyCards(gameId))
            navigate(SetupPatterns(gameId))
        }
    }
}

private fun NavBackStackEntry.isResumed(): Boolean = lifecycle.currentState == Lifecycle.State.RESUMED

/**
 * Starts an import from [entry] (spec 006 AC-1, AC-4 to AC-6): the camera screen, or the processing screen with the
 * picked photos or PDF. Picker results come back after [entry] resumes, so they are not checked for it.
 */
@Composable
private fun rememberImportStart(navController: NavController, entry: NavBackStackEntry, gameId: String): (ImportSourceKind) -> Unit {
    val launch = rememberImportLauncher(
        onPages = { pages -> if (navController.currentBackStackEntry == entry) navController.navigate(Import(gameId, PendingImports.put(pages))) },
        onCamera = { if (navController.currentBackStackEntry == entry) navController.navigate(ImportCamera(gameId)) },
    )
    return { kind -> if (entry.isResumed()) launch(kind) }
}

/** What an import added, for [IMPORT_RESULT_KEY]: "regular,lucky,incomplete". */
private fun ImportResult.encode(): String = "$regular,$lucky,$incomplete"

@Composable
private fun NavBackStackEntry.importResult(): State<ImportResult?> {
    val encoded = savedStateHandle.getStateFlow<String?>(IMPORT_RESULT_KEY, null).collectAsStateWithLifecycle()
    return remember(encoded) {
        derivedStateOf {
            encoded.value?.split(",")?.mapNotNull { it.toIntOrNull() }?.takeIf { it.size == 3 }?.let { (r, l, i) -> ImportResult(r, l, i) }
        }
    }
}
