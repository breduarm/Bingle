package com.beam.bingle.ui.history

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.ListItem
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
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
import bingle.sharedui.generated.resources.finish_win_count
import bingle.sharedui.generated.resources.history_empty_body
import bingle.sharedui.generated.resources.history_empty_title
import bingle.sharedui.generated.resources.history_error
import bingle.sharedui.generated.resources.history_no_bingo
import bingle.sharedui.generated.resources.history_title
import com.beam.bingle.feature.history.presentation.HistoryEffect
import com.beam.bingle.feature.history.presentation.HistoryEvent
import com.beam.bingle.feature.history.presentation.HistoryRowUi
import com.beam.bingle.feature.history.presentation.HistoryUiState
import com.beam.bingle.feature.history.presentation.HistoryViewModel
import com.beam.bingle.ui.designsystem.BingleSpacing
import com.beam.bingle.ui.designsystem.BingleTheme
import com.beam.bingle.ui.designsystem.CenteredMessage
import com.beam.bingle.ui.designsystem.DeleteGameErrorAlert
import com.beam.bingle.ui.designsystem.SwipeToRevealRow
import com.beam.bingle.ui.designsystem.formatMedium
import kotlinx.datetime.LocalDate
import org.jetbrains.compose.resources.pluralStringResource
import org.jetbrains.compose.resources.stringResource
import org.koin.compose.viewmodel.koinViewModel

@Composable
fun HistoryRoute(onOpenGame: (gameId: String) -> Unit, viewModel: HistoryViewModel = koinViewModel()) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    var deleteFailed by remember { mutableStateOf(false) }
    LaunchedEffect(viewModel) {
        viewModel.effects.collect { effect ->
            when (effect) {
                HistoryEffect.DeleteFailed -> deleteFailed = true // spec 009 AC-17
            }
        }
    }
    if (deleteFailed) DeleteGameErrorAlert(onDismiss = { deleteFailed = false })
    HistoryScreen(state, onOpenGame, onDeleteGame = { id -> viewModel.onEvent(HistoryEvent.DeleteGame(id)) })
}

/** Finished Games, most recently finished first (spec 004 AC-11 to AC-13). Back returns to Home. */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun HistoryScreen(state: HistoryUiState, onOpenGame: (gameId: String) -> Unit, onDeleteGame: (gameId: String) -> Unit) {
    Scaffold(topBar = { TopAppBar(title = { Text(stringResource(Res.string.history_title)) }) }) { padding ->
        val modifier = Modifier.fillMaxSize().padding(padding)
        when (state) {
            HistoryUiState.Loading -> Box(modifier) // Local reads are near-instant: no spinner to flash.
            HistoryUiState.Empty -> EmptyHistory(modifier)
            HistoryUiState.Error -> CenteredMessage(stringResource(Res.string.history_error), modifier)
            // The list state is saved with the back stack entry, so back from a Game keeps the scroll (AC-13).
            is HistoryUiState.Content -> {
                // Spec 009 AC-3, AC-4: at most one row shows its "Delete" button; scrolling closes it.
                val listState = rememberLazyListState()
                var openRowId by remember { mutableStateOf<String?>(null) }
                LaunchedEffect(listState.isScrollInProgress) { if (listState.isScrollInProgress) openRowId = null }
                LazyColumn(modifier, state = listState) {
                    items(state.rows, key = { it.gameId }) { row ->
                        SwipeToRevealRow(
                            isOpen = openRowId == row.gameId,
                            onOpenChange = { open -> openRowId = if (open) row.gameId else openRowId.takeUnless { it == row.gameId } },
                            // A tap while any row is open only closes it, as on iOS (AC-4).
                            onClick = { if (openRowId != null) openRowId = null else onOpenGame(row.gameId) },
                            onDelete = {
                                openRowId = null
                                onDeleteGame(row.gameId)
                            },
                        ) {
                            ListItem(
                                headlineContent = { Text(row.nickname, maxLines = 1, overflow = TextOverflow.Ellipsis) },
                                supportingContent = { Text(row.date.formatMedium()) },
                                trailingContent = { Text(winCountText(row.winCount)) },
                            )
                        }
                        HorizontalDivider()
                    }
                }
            }
        }
    }
}

/** Explains where finished Games come from (AC-12). */
@Composable
private fun EmptyHistory(modifier: Modifier) {
    Column(
        modifier.padding(BingleSpacing.extraLarge),
        verticalArrangement = Arrangement.spacedBy(BingleSpacing.medium, Alignment.CenterVertically),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Text(
            stringResource(Res.string.history_empty_title),
            style = MaterialTheme.typography.headlineSmall,
            modifier = Modifier.semantics { heading() },
        )
        Text(stringResource(Res.string.history_empty_body), style = MaterialTheme.typography.bodyLarge, textAlign = TextAlign.Center)
    }
}

/** "2 bingos", or "No bingo" (AC-11). */
@Composable
private fun winCountText(count: Int): String =
    if (count == 0) stringResource(Res.string.history_no_bingo) else pluralStringResource(Res.plurals.finish_win_count, count, count)

@Preview
@Composable
private fun HistoryContentPreview() = BingleTheme {
    HistoryScreen(
        HistoryUiState.Content(
            listOf(
                HistoryRowUi("1", "Friday at St. Mary's", LocalDate(2026, 12, 12), winCount = 2),
                HistoryRowUi("2", "A very long nickname that fills forty ch", LocalDate(2026, 12, 5), winCount = 0),
                HistoryRowUi("3", "Bingo night", LocalDate(2026, 11, 28), winCount = 1),
            ),
        ),
        onOpenGame = {},
        onDeleteGame = {},
    )
}

@Preview
@Composable
private fun HistoryEmptyPreview() = BingleTheme { HistoryScreen(HistoryUiState.Empty, onOpenGame = {}, onDeleteGame = {}) }

@Preview
@Composable
private fun HistoryErrorPreview() = BingleTheme { HistoryScreen(HistoryUiState.Error, onOpenGame = {}, onDeleteGame = {}) }

@Preview
@Composable
private fun HistoryLoadingPreview() = BingleTheme { HistoryScreen(HistoryUiState.Loading, onOpenGame = {}, onDeleteGame = {}) }
