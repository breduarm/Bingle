package com.beam.bingle.ui.games

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExtendedFloatingActionButton
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.ListItem
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.Preview
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import bingle.sharedui.generated.resources.Res
import bingle.sharedui.generated.resources.action_create_game
import bingle.sharedui.generated.resources.home_empty_body
import bingle.sharedui.generated.resources.home_empty_title
import bingle.sharedui.generated.resources.home_error
import bingle.sharedui.generated.resources.home_history
import bingle.sharedui.generated.resources.home_settings
import bingle.sharedui.generated.resources.home_title
import com.beam.bingle.feature.games.domain.SetupStep
import com.beam.bingle.feature.games.presentation.GameRow
import com.beam.bingle.feature.games.presentation.HomeEffect
import com.beam.bingle.feature.games.presentation.HomeEvent
import com.beam.bingle.feature.games.presentation.HomeUiState
import com.beam.bingle.feature.games.presentation.HomeViewModel
import com.beam.bingle.ui.designsystem.BingleSpacing
import com.beam.bingle.ui.designsystem.BingleTheme
import com.beam.bingle.ui.designsystem.CenteredMessage
import com.beam.bingle.ui.designsystem.DeleteGameErrorAlert
import com.beam.bingle.ui.designsystem.SwipeToRevealRow
import com.beam.bingle.ui.designsystem.formatMedium
import kotlinx.datetime.LocalDate
import org.jetbrains.compose.resources.stringResource
import org.koin.compose.viewmodel.koinViewModel

@Composable
fun HomeRoute(
    onCreateGame: () -> Unit,
    /** [step] is where the Game reopens: a setup step, or Game detail (spec 012 AC-15, AC-16). */
    onOpenGame: (gameId: String, step: SetupStep) -> Unit,
    onOpenHistory: () -> Unit,
    onOpenSettings: () -> Unit,
    onLaunchCreateGame: () -> Unit,
    viewModel: HomeViewModel = koinViewModel(),
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    // Spec 008 AC-7: the app opened with no active Games, so Create game opens over Home. Saved with Home's entry, so
    // a restore after process death or a destroyed activity (a new ViewModel, a new effect) never reopens it (AC-8).
    var launchHandled by rememberSaveable { mutableStateOf(false) }
    val currentOnLaunchCreateGame by rememberUpdatedState(onLaunchCreateGame)
    var deleteFailed by remember { mutableStateOf(false) }
    LaunchedEffect(viewModel) {
        viewModel.effects.collect { effect ->
            when (effect) {
                HomeEffect.OpenCreateGame -> if (!launchHandled) {
                    launchHandled = true
                    currentOnLaunchCreateGame()
                }
                HomeEffect.DeleteFailed -> deleteFailed = true // spec 009 AC-17
            }
        }
    }
    if (deleteFailed) DeleteGameErrorAlert(onDismiss = { deleteFailed = false })
    HomeScreen(
        state = state,
        onCreateGame = onCreateGame,
        onOpenGame = onOpenGame,
        onOpenHistory = onOpenHistory,
        onOpenSettings = onOpenSettings,
        onDeleteGame = { id -> viewModel.onEvent(HomeEvent.DeleteGame(id)) },
    )
}

/** History (spec 004 AC-8, AC-9) and Settings (spec 005 AC-1) are always offered, with or without Games. */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun HomeScreen(
    state: HomeUiState,
    onCreateGame: () -> Unit,
    /** [step] is where the Game reopens: a setup step, or Game detail (spec 012 AC-15, AC-16). */
    onOpenGame: (gameId: String, step: SetupStep) -> Unit,
    onOpenHistory: () -> Unit,
    onOpenSettings: () -> Unit,
    onDeleteGame: (gameId: String) -> Unit,
) {
    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text(stringResource(Res.string.home_title)) },
                actions = {
                    TextButton(onClick = onOpenHistory) { Text(stringResource(Res.string.home_history)) }
                    TextButton(onClick = onOpenSettings) { Text(stringResource(Res.string.home_settings)) }
                },
            )
        },
        floatingActionButton = {
            // AC-4: the action stays available once Games exist, and after a read error.
            if (state is HomeUiState.Content || state is HomeUiState.Error) {
                ExtendedFloatingActionButton(onClick = onCreateGame) {
                    Text(stringResource(Res.string.action_create_game))
                }
            }
        },
    ) { padding ->
        val modifier = Modifier.fillMaxSize().padding(padding)
        when (state) {
            HomeUiState.Loading -> Box(modifier) // Local reads are near-instant: show nothing rather than flash a spinner.
            HomeUiState.Empty -> EmptyGames(onCreateGame, modifier)
            HomeUiState.Error -> CenteredMessage(stringResource(Res.string.home_error), modifier)
            is HomeUiState.Content -> {
                // Spec 009 AC-3, AC-4: at most one row shows its "Delete" button; scrolling closes it.
                val listState = rememberLazyListState()
                var openRowId by remember { mutableStateOf<String?>(null) }
                LaunchedEffect(listState.isScrollInProgress) { if (listState.isScrollInProgress) openRowId = null }
                LazyColumn(modifier, state = listState, contentPadding = PaddingValues(bottom = BingleSpacing.fabClearance)) {
                    items(state.games, key = { it.id }) { game ->
                        SwipeToRevealRow(
                            isOpen = openRowId == game.id,
                            onOpenChange = { open -> openRowId = if (open) game.id else openRowId.takeUnless { it == game.id } },
                            // A tap while any row is open only closes it, as on iOS (AC-4).
                            onClick = { if (openRowId != null) openRowId = null else onOpenGame(game.id, game.setupStep) },
                            onDelete = {
                                openRowId = null
                                onDeleteGame(game.id)
                            },
                        ) {
                            ListItem(
                                headlineContent = { Text(game.nickname, maxLines = 1, overflow = TextOverflow.Ellipsis) },
                                supportingContent = { Text(game.date.formatMedium()) },
                            )
                        }
                        HorizontalDivider()
                    }
                }
            }
        }
    }
}

@Composable
private fun EmptyGames(onCreateGame: () -> Unit, modifier: Modifier) {
    Column(
        modifier = modifier.padding(BingleSpacing.extraLarge),
        verticalArrangement = Arrangement.spacedBy(BingleSpacing.medium, Alignment.CenterVertically),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Text(
            stringResource(Res.string.home_empty_title),
            style = MaterialTheme.typography.headlineSmall,
            modifier = Modifier.semantics { heading() },
        )
        Text(
            stringResource(Res.string.home_empty_body),
            style = MaterialTheme.typography.bodyLarge,
            textAlign = TextAlign.Center,
        )
        Button(onClick = onCreateGame) { Text(stringResource(Res.string.action_create_game)) }
    }
}

@Preview
@Composable
private fun HomeScreenContentPreview() = BingleTheme {
    HomeScreen(
        state = HomeUiState.Content(
            listOf(
                GameRow("1", "Friday at St. Mary's", LocalDate(2026, 12, 12), SetupStep.Done),
                GameRow("2", "A very long nickname that fills forty ch", LocalDate(2026, 12, 5), SetupStep.Cards),
            ),
        ),
        onCreateGame = {},
        onOpenGame = { _, _ -> },
        onOpenHistory = {},
        onOpenSettings = {},
        onDeleteGame = {},
    )
}

@Preview
@Composable
private fun HomeScreenEmptyPreview() = BingleTheme {
    HomeScreen(state = HomeUiState.Empty, onCreateGame = {}, onOpenGame = { _, _ -> }, onOpenHistory = {}, onOpenSettings = {}, onDeleteGame = {})
}

@Preview
@Composable
private fun HomeScreenLoadingPreview() = BingleTheme {
    HomeScreen(state = HomeUiState.Loading, onCreateGame = {}, onOpenGame = { _, _ -> }, onOpenHistory = {}, onOpenSettings = {}, onDeleteGame = {})
}

@Preview
@Composable
private fun HomeScreenErrorPreview() = BingleTheme {
    HomeScreen(state = HomeUiState.Error, onCreateGame = {}, onOpenGame = { _, _ -> }, onOpenHistory = {}, onOpenSettings = {}, onDeleteGame = {})
}
