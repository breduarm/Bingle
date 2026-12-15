package com.beam.bingle.ui.settings

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.ListItem
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.tooling.preview.Preview
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import bingle.sharedui.generated.resources.Res
import bingle.sharedui.generated.resources.action_cancel
import bingle.sharedui.generated.resources.action_delete_all
import bingle.sharedui.generated.resources.action_delete_all_games
import bingle.sharedui.generated.resources.action_ok
import bingle.sharedui.generated.resources.delete_all_active_count
import bingle.sharedui.generated.resources.delete_all_body
import bingle.sharedui.generated.resources.delete_all_done
import bingle.sharedui.generated.resources.delete_all_error_title
import bingle.sharedui.generated.resources.delete_all_finished_count
import bingle.sharedui.generated.resources.delete_all_title
import bingle.sharedui.generated.resources.game_delete_counts_both
import bingle.sharedui.generated.resources.game_delete_error_body
import bingle.sharedui.generated.resources.settings_data
import bingle.sharedui.generated.resources.settings_patterns
import bingle.sharedui.generated.resources.settings_patterns_body
import bingle.sharedui.generated.resources.settings_title
import com.beam.bingle.feature.games.presentation.DeleteAllGamesEffect
import com.beam.bingle.feature.games.presentation.DeleteAllGamesEvent
import com.beam.bingle.feature.games.presentation.DeleteAllGamesUiState
import com.beam.bingle.feature.games.presentation.DeleteAllGamesViewModel
import com.beam.bingle.ui.designsystem.BingleAlert
import com.beam.bingle.ui.designsystem.BingleAlertAction
import com.beam.bingle.ui.designsystem.BingleSpacing
import com.beam.bingle.ui.designsystem.BingleTheme
import org.jetbrains.compose.resources.getString
import org.jetbrains.compose.resources.pluralStringResource
import org.jetbrains.compose.resources.stringResource
import org.koin.compose.viewmodel.koinViewModel

/** Settings (spec 005 AC-2): "Patterns", then "Delete all games" (spec 009 AC-11 to AC-17). Back returns to Home. */
@Composable
fun SettingsRoute(
    onOpenPatterns: () -> Unit,
    viewModel: DeleteAllGamesViewModel = koinViewModel(),
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val snackbarHostState = remember { SnackbarHostState() }
    LaunchedEffect(viewModel) {
        viewModel.effects.collect { effect ->
            when (effect) {
                // AC-15: stay in Settings with a short confirmation.
                DeleteAllGamesEffect.AllDeleted -> snackbarHostState.showSnackbar(getString(Res.string.delete_all_done))
            }
        }
    }
    SettingsScreen(
        deleteAll = state,
        snackbarHostState = snackbarHostState,
        onOpenPatterns = onOpenPatterns,
        onEvent = viewModel::onEvent,
    )
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SettingsScreen(
    deleteAll: DeleteAllGamesUiState,
    snackbarHostState: SnackbarHostState,
    onOpenPatterns: () -> Unit,
    onEvent: (DeleteAllGamesEvent) -> Unit,
) {
    Scaffold(
        topBar = { TopAppBar(title = { Text(stringResource(Res.string.settings_title)) }) },
        snackbarHost = { SnackbarHost(snackbarHostState) },
    ) { padding ->
        Column(Modifier.fillMaxSize().padding(padding)) {
            ListItem(
                headlineContent = { Text(stringResource(Res.string.settings_patterns)) },
                supportingContent = { Text(stringResource(Res.string.settings_patterns_body)) },
                modifier = Modifier.clickable(role = Role.Button, onClick = onOpenPatterns),
            )
            HorizontalDivider()
            // AC-11: the whole section is hidden, not disabled, below two Games.
            if (deleteAll.isVisible) {
                Text(
                    stringResource(Res.string.settings_data),
                    style = MaterialTheme.typography.titleSmall,
                    color = MaterialTheme.colorScheme.primary,
                    modifier = Modifier
                        .padding(horizontal = BingleSpacing.medium)
                        .padding(top = BingleSpacing.large, bottom = BingleSpacing.small)
                        .semantics { heading() },
                )
                ListItem(
                    headlineContent = {
                        Text(stringResource(Res.string.action_delete_all_games), color = MaterialTheme.colorScheme.error)
                    },
                    modifier = Modifier.clickable(role = Role.Button, enabled = !deleteAll.isDeleting) {
                        onEvent(DeleteAllGamesEvent.DeleteAllTapped)
                    },
                )
                HorizontalDivider()
            }
        }
    }
    if (deleteAll.isWarningShown) {
        DeleteAllGamesDialog(
            activeCount = deleteAll.activeCount,
            finishedCount = deleteAll.finishedCount,
            onConfirm = { onEvent(DeleteAllGamesEvent.DeleteAllConfirmed) },
            onDismiss = { onEvent(DeleteAllGamesEvent.DeleteAllDismissed) },
        )
    }
    if (deleteAll.deleteFailed) {
        BingleAlert(
            title = stringResource(Res.string.delete_all_error_title),
            body = stringResource(Res.string.game_delete_error_body),
            actions = listOf(BingleAlertAction(stringResource(Res.string.action_ok), onClick = { onEvent(DeleteAllGamesEvent.DeleteErrorShown) })),
            onDismiss = { onEvent(DeleteAllGamesEvent.DeleteErrorShown) },
        )
    }
}

/** AC-13: what goes, that Patterns stay, and no undo. "Delete all" is destructive and not the default. */
@Composable
private fun DeleteAllGamesDialog(activeCount: Int, finishedCount: Int, onConfirm: () -> Unit, onDismiss: () -> Unit) {
    val active = pluralStringResource(Res.plurals.delete_all_active_count, activeCount, activeCount)
    val finished = pluralStringResource(Res.plurals.delete_all_finished_count, finishedCount, finishedCount)
    // A zero is left out: "5 finished games", not "0 active games and 5 finished games".
    val what = when {
        activeCount > 0 && finishedCount > 0 -> stringResource(Res.string.game_delete_counts_both, active, finished)
        activeCount > 0 -> active
        else -> finished
    }
    BingleAlert(
        title = stringResource(Res.string.delete_all_title),
        body = stringResource(Res.string.delete_all_body, what),
        actions = listOf(
            BingleAlertAction(stringResource(Res.string.action_delete_all), destructive = true, onClick = onConfirm),
            BingleAlertAction(stringResource(Res.string.action_cancel), onClick = onDismiss),
        ),
        onDismiss = onDismiss,
    )
}

@Preview
@Composable
private fun SettingsPreview() = BingleTheme {
    SettingsScreen(
        deleteAll = DeleteAllGamesUiState(isVisible = true, activeCount = 2, finishedCount = 5),
        snackbarHostState = remember { SnackbarHostState() },
        onOpenPatterns = {},
        onEvent = {},
    )
}

@Preview
@Composable
private fun SettingsHiddenPreview() = BingleTheme {
    SettingsScreen(
        deleteAll = DeleteAllGamesUiState(),
        snackbarHostState = remember { SnackbarHostState() },
        onOpenPatterns = {},
        onEvent = {},
    )
}

@Preview
@Composable
private fun SettingsWarningPreview() = BingleTheme {
    SettingsScreen(
        deleteAll = DeleteAllGamesUiState(isVisible = true, activeCount = 2, finishedCount = 5, isWarningShown = true),
        snackbarHostState = remember { SnackbarHostState() },
        onOpenPatterns = {},
        onEvent = {},
    )
}
