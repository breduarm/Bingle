package com.beam.bingle.ui.play

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import bingle.sharedui.generated.resources.Res
import bingle.sharedui.generated.resources.action_back
import bingle.sharedui.generated.resources.action_cancel
import bingle.sharedui.generated.resources.action_delete
import bingle.sharedui.generated.resources.card_detail_delete
import bingle.sharedui.generated.resources.card_detail_edit
import bingle.sharedui.generated.resources.card_detail_win
import bingle.sharedui.generated.resources.card_detail_wins
import bingle.sharedui.generated.resources.editor_delete_body
import bingle.sharedui.generated.resources.editor_delete_title
import com.beam.bingle.core.model.BuiltInPattern
import com.beam.bingle.core.model.PatternName
import com.beam.bingle.feature.play.presentation.CallUi
import com.beam.bingle.feature.play.presentation.CardDetailUi
import com.beam.bingle.feature.play.presentation.CardWinUi
import com.beam.bingle.feature.play.presentation.PlayCardUi
import com.beam.bingle.feature.play.presentation.PlayCellUi
import com.beam.bingle.feature.play.presentation.PlayEvent
import com.beam.bingle.ui.designsystem.BingleAlert
import com.beam.bingle.ui.designsystem.BingleAlertAction
import com.beam.bingle.ui.designsystem.BingleSizes
import com.beam.bingle.ui.designsystem.BingleSpacing
import com.beam.bingle.ui.designsystem.BingleTheme
import com.beam.bingle.ui.designsystem.WinGlowProvider
import com.beam.bingle.ui.designsystem.patternName
import org.jetbrains.compose.resources.stringResource

/**
 * Card detail (spec 013 AC-9 to AC-16), drawn over Play while it is open: the Card at full width with its marks and
 * glowing won Cells, its wins, then "Edit" and "Delete". Back closes it (AC-11). Play keeps owning the Bingo! dialog,
 * which shows over this screen (AC-13).
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun CardDetailScreen(detail: CardDetailUi, onEvent: (PlayEvent) -> Unit, onEdit: (cardId: String) -> Unit) {
    BackHandler { onEvent(PlayEvent.CloseCard) }
    Scaffold(
        topBar = {
            TopAppBar(
                title = {
                    Text(
                        cardTitle(detail.card),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.semantics { heading() },
                    )
                },
                navigationIcon = {
                    TextButton(onClick = { onEvent(PlayEvent.CloseCard) }, enabled = !detail.isDeleting) {
                        Text(stringResource(Res.string.action_back))
                    }
                },
            )
        },
    ) { padding ->
        // The glow runs on Play's clock (PlayScreen's WinGlowProvider), shared with the Bingo! dialog.
        BoxWithConstraints(Modifier.fillMaxSize().padding(padding).padding(BingleSpacing.medium)) {
            if (maxWidth > maxHeight && maxWidth >= SIDE_BY_SIDE_MIN_WIDTH) {
                // Landscape: the Card as tall as the screen allows, its wins and actions beside it.
                // The Card is its letter header plus a square of Cells, so leave room for the header.
                val cardSide = minOf(maxHeight - CARD_HEADER_ALLOWANCE, maxWidth / 2, CARD_MAX_WIDTH)
                Row(horizontalArrangement = Arrangement.spacedBy(BingleSpacing.large)) {
                    PlayCardGrid(detail.card, Modifier.width(cardSide))
                    Column(
                        Modifier.weight(1f).verticalScroll(rememberScrollState()),
                        verticalArrangement = Arrangement.spacedBy(BingleSpacing.large),
                    ) { DetailInfo(detail, onEvent, onEdit) }
                }
            } else {
                Column(
                    Modifier.fillMaxSize().verticalScroll(rememberScrollState()),
                    verticalArrangement = Arrangement.spacedBy(BingleSpacing.large),
                    horizontalAlignment = Alignment.CenterHorizontally,
                ) {
                    // Full width on a phone; capped on a tablet.
                    PlayCardGrid(detail.card, Modifier.fillMaxWidth().widthIn(max = CARD_MAX_WIDTH))
                    DetailInfo(detail, onEvent, onEdit)
                }
            }
        }
    }
    // AC-14: asks to confirm; no undo. The prompt stays up while it deletes, so a second tap does nothing.
    if (detail.deletePromptOpen) {
        BingleAlert(
            title = stringResource(Res.string.editor_delete_title),
            body = stringResource(Res.string.editor_delete_body),
            actions = listOf(
                BingleAlertAction(stringResource(Res.string.action_delete), destructive = true) { onEvent(PlayEvent.ConfirmDeleteCard) },
                BingleAlertAction(stringResource(Res.string.action_cancel)) { onEvent(PlayEvent.CancelDeleteCard) },
            ),
            onDismiss = { onEvent(PlayEvent.CancelDeleteCard) },
        )
    }
}

/** The wins, then "Edit" and "Delete". */
@Composable
private fun DetailInfo(detail: CardDetailUi, onEvent: (PlayEvent) -> Unit, onEdit: (cardId: String) -> Unit) {
    if (detail.wins.isNotEmpty()) WinsList(detail.wins, Modifier.fillMaxWidth())
    Row(horizontalArrangement = Arrangement.spacedBy(BingleSpacing.medium)) {
        OutlinedButton(
            onClick = { onEdit(detail.card.id) },
            enabled = !detail.isDeleting,
            modifier = Modifier.weight(1f).heightIn(min = BingleSizes.primaryButton),
        ) { Text(stringResource(Res.string.card_detail_edit)) }
        OutlinedButton(
            onClick = { onEvent(PlayEvent.OpenDeleteCard) },
            enabled = !detail.isDeleting,
            colors = ButtonDefaults.outlinedButtonColors(contentColor = MaterialTheme.colorScheme.error),
            modifier = Modifier.weight(1f).heightIn(min = BingleSizes.primaryButton),
        ) { Text(stringResource(Res.string.card_detail_delete)) }
    }
}

/** "Single line · B-7", in the order they were won (AC-10). */
@Composable
private fun WinsList(wins: List<CardWinUi>, modifier: Modifier = Modifier) {
    Column(modifier, verticalArrangement = Arrangement.spacedBy(BingleSpacing.small)) {
        Text(
            stringResource(Res.string.card_detail_wins),
            style = MaterialTheme.typography.titleMedium,
            modifier = Modifier.semantics { heading() },
        )
        wins.forEach { win ->
            Text(
                stringResource(Res.string.card_detail_win, patternName(win.patternName, win.isLucky), callText(win.call)),
                style = MaterialTheme.typography.bodyLarge,
            )
        }
    }
}

private val CARD_MAX_WIDTH = 480.dp
private val SIDE_BY_SIDE_MIN_WIDTH = 560.dp
private val CARD_HEADER_ALLOWANCE = 40.dp

// Previews

private fun previewDetailCard(): PlayCardUi {
    val numbers = listOf(14, 16, 31, 46, 61, 3, 17, 32, 47, 62, 11, 18, null, 48, 63, 1, 19, 33, 49, 64, 7, 20, 34, 50, 65)
    val marked = setOf(14, 16, 31, 46, 61, 3, 18)
    val won = (0..4).toSet()
    return PlayCardUi(
        "a", "Blue 42", 2,
        numbers.mapIndexed { i, n ->
            PlayCellUi(n, isFree = n == null, isMarked = n == null || n in marked, column = "BINGO"[i % 5].toString(), row = i / 5 + 1, isWon = i in won)
        },
        wonCells = won.sorted(),
    )
}

@Preview
@Composable
private fun CardDetailPreview() = BingleTheme {
    WinGlowProvider(active = true) {
        CardDetailScreen(
            CardDetailUi(
                previewDetailCard(),
                wins = listOf(CardWinUi(PatternName.BuiltIn(BuiltInPattern.SINGLE_LINE), CallUi(61, "O"))),
            ),
            onEvent = {},
            onEdit = {},
        )
    }
}

@Preview
@Composable
private fun CardDetailDeletePreview() = BingleTheme {
    CardDetailScreen(CardDetailUi(previewDetailCard(), wins = emptyList(), deletePromptOpen = true), onEvent = {}, onEdit = {})
}
