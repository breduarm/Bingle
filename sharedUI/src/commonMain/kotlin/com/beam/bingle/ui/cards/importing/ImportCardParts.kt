package com.beam.bingle.ui.cards.importing

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import bingle.sharedui.generated.resources.Res
import bingle.sharedui.generated.resources.action_more_options
import bingle.sharedui.generated.resources.card_badge_incomplete
import bingle.sharedui.generated.resources.editor_cell_marker
import bingle.sharedui.generated.resources.editor_cell_missing_marker
import bingle.sharedui.generated.resources.editor_lucky_pattern_description
import bingle.sharedui.generated.resources.ic_more_vert
import bingle.sharedui.generated.resources.import_card_place
import bingle.sharedui.generated.resources.import_cell_free_marker
import bingle.sharedui.generated.resources.import_cell_unreadable_marker
import bingle.sharedui.generated.resources.import_flag_check
import bingle.sharedui.generated.resources.import_flag_found_twice
import bingle.sharedui.generated.resources.import_flag_in_game
import bingle.sharedui.generated.resources.import_flag_invalid
import bingle.sharedui.generated.resources.import_flag_missing
import bingle.sharedui.generated.resources.import_flag_unreadable
import bingle.sharedui.generated.resources.import_kind_lucky
import bingle.sharedui.generated.resources.import_kind_regular
import bingle.sharedui.generated.resources.import_move_to_lucky
import bingle.sharedui.generated.resources.import_move_to_regular
import bingle.sharedui.generated.resources.import_remove
import com.beam.bingle.core.model.CardLayout
import com.beam.bingle.feature.cards.importing.presentation.ImportCardUi
import com.beam.bingle.feature.cards.importing.presentation.ImportCellUi
import com.beam.bingle.feature.cards.importing.presentation.ImportEvent
import com.beam.bingle.feature.cards.importing.presentation.ImportFlag
import com.beam.bingle.feature.cards.importing.presentation.ImportSummaryUi
import com.beam.bingle.feature.cards.importing.presentation.ImportUiState
import com.beam.bingle.ui.designsystem.BingleSizes
import com.beam.bingle.ui.designsystem.BingleSpacing
import com.beam.bingle.ui.designsystem.BingleTag
import com.beam.bingle.ui.designsystem.cardTitle
import org.jetbrains.compose.resources.painterResource
import org.jetbrains.compose.resources.pluralStringResource
import org.jetbrains.compose.resources.stringResource

/** "Card 3", or its label (AC-25, spec 014 AC-9). */
@Composable
internal fun importCardName(card: ImportCardUi, lucky: Boolean): String = cardTitle(card.label, card.number, lucky)

/** "Page 2, card 3": where on its page or photo it was found (AC-25). */
@Composable
internal fun importCardPlace(card: ImportCardUi): String = stringResource(Res.string.import_card_place, card.page, card.positionOnPage)

/** The Card's flags in words (AC-26), so nothing relies on the grid's marks or color. */
@Composable
private fun flagWords(card: ImportCardUi): List<String> {
    val check = card.cells.count { it.readFlag == ImportFlag.CHECK }
    val unreadable = card.cells.count { it.readFlag == ImportFlag.UNREADABLE }
    val missing = card.cells.count { it.readFlag == ImportFlag.MISSING }
    val invalid = card.cells.count { it.invalid.isNotEmpty() }
    return buildList {
        if (check > 0) add(pluralStringResource(Res.plurals.import_flag_check, check, check))
        if (unreadable > 0) add(pluralStringResource(Res.plurals.import_flag_unreadable, unreadable, unreadable))
        if (missing > 0) add(pluralStringResource(Res.plurals.import_flag_missing, missing, missing))
        if (invalid > 0) add(pluralStringResource(Res.plurals.import_flag_invalid, invalid, invalid))
        if (card.isInGame) add(stringResource(Res.string.import_flag_in_game))
        if (card.isFoundTwice) add(stringResource(Res.string.import_flag_found_twice))
        // Spec 002: saved as a Draft (AC-37).
        if (card.isIncomplete) add(stringResource(Res.string.card_badge_incomplete))
    }
}

/** What TalkBack says for a Card of the review (AC-46): "Card 0158077, regular, page 1, card 2, 2 cells to check". */
@Composable
internal fun importCardDescription(card: ImportCardUi, lucky: Boolean): String {
    val parts = buildList {
        add(importCardName(card, lucky))
        add(stringResource(if (lucky) Res.string.import_kind_lucky else Res.string.import_kind_regular))
        card.luckyPatternName?.let { add(stringResource(Res.string.editor_lucky_pattern_description, it)) }
        add(importCardPlace(card))
        addAll(flagWords(card))
    }
    return parts.joinToString(", ")
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
internal fun ImportCardFlags(card: ImportCardUi) {
    card.luckyPatternName?.let {
        Text(stringResource(Res.string.editor_lucky_pattern_description, it), style = MaterialTheme.typography.bodyMedium)
    }
    val words = flagWords(card)
    if (words.isEmpty()) return
    FlowRow(horizontalArrangement = Arrangement.spacedBy(BingleSpacing.small), verticalArrangement = Arrangement.spacedBy(BingleSizes.cellGap)) {
        words.forEach { BingleTag(it, emphasized = true) }
    }
}

/**
 * A compact 5×5 preview of a read Card. A Cell to check or with an invalid number carries "!", one that couldn't be read
 * "✕", a missing one "?", and FREE "★": marks, not color alone (UX notes). The words are under the grid.
 */
@Composable
internal fun ImportCardGrid(cells: List<ImportCellUi>, modifier: Modifier = Modifier) {
    val side = CardLayout.SIZE_PER_SIDE
    val colors = MaterialTheme.colorScheme
    Column(modifier, verticalArrangement = Arrangement.spacedBy(BingleSizes.compactCellGap)) {
        for (row in 0 until side) {
            Row(horizontalArrangement = Arrangement.spacedBy(BingleSizes.compactCellGap)) {
                for (column in 0 until side) {
                    val cell = cells[row * side + column]
                    val flagged = cell.readFlag != null || cell.invalid.isNotEmpty()
                    Box(
                        Modifier.weight(1f).aspectRatio(1f)
                            .background(if (cell.isFree) colors.surfaceVariant else colors.surface, MaterialTheme.shapes.extraSmall)
                            .border(
                                if (flagged) BingleSizes.compactCellGap else BingleSizes.cellBorder,
                                if (flagged) colors.error else colors.outline,
                                MaterialTheme.shapes.extraSmall,
                            ),
                        contentAlignment = Alignment.Center,
                    ) {
                        val style = MaterialTheme.typography.labelSmall
                        when {
                            // A symbol: a word doesn't fit a compact Cell in every language (spec 011).
                            cell.isFree -> Text(stringResource(Res.string.import_cell_free_marker), style = style)
                            cell.readFlag == ImportFlag.UNREADABLE ->
                                Text(stringResource(Res.string.import_cell_unreadable_marker), style = style, color = colors.error, fontWeight = FontWeight.Bold)
                            cell.readFlag == ImportFlag.MISSING ->
                                Text(stringResource(Res.string.editor_cell_missing_marker), style = style, color = colors.error, fontWeight = FontWeight.Bold)
                            else -> Text(cell.text, style = style)
                        }
                        if (cell.readFlag == ImportFlag.CHECK || cell.invalid.isNotEmpty()) {
                            Text(
                                stringResource(Res.string.editor_cell_marker),
                                style = MaterialTheme.typography.labelSmall,
                                color = colors.error,
                                fontWeight = FontWeight.Bold,
                                modifier = Modifier.align(Alignment.TopEnd).padding(end = BingleSizes.cellBorder),
                            )
                        }
                    }
                }
            }
        }
    }
}

/** "Move to lucky numbers" or "Move to regular cards", and "Remove from import" (AC-31, AC-31a, AC-32). */
@Composable
internal fun ImportCardMenu(card: ImportCardUi, lucky: Boolean, onEvent: (ImportEvent) -> Unit) {
    var expanded by remember { mutableStateOf(false) }
    IconButton(onClick = { expanded = true }) {
        Icon(
            painterResource(Res.drawable.ic_more_vert),
            contentDescription = stringResource(Res.string.action_more_options) + ", " + importCardName(card, lucky),
        )
    }
    DropdownMenu(expanded = expanded, onDismissRequest = { expanded = false }) {
        fun choose(event: ImportEvent) {
            expanded = false
            onEvent(event)
        }
        if (lucky) {
            DropdownMenuItem(text = { Text(stringResource(Res.string.import_move_to_regular)) }, onClick = { choose(ImportEvent.MoveToRegular(card.key)) })
        } else {
            DropdownMenuItem(text = { Text(stringResource(Res.string.import_move_to_lucky)) }, onClick = { choose(ImportEvent.MoveToLucky(card.key)) })
        }
        DropdownMenuItem(
            text = { Text(stringResource(Res.string.import_remove), color = MaterialTheme.colorScheme.error) },
            onClick = { choose(ImportEvent.Remove(card.key)) },
        )
    }
}

// Preview data.

private fun previewCells(missing: Set<Int> = emptySet(), check: Set<Int> = emptySet(), free: Set<Int> = setOf(12)): List<ImportCellUi> =
    (0 until 25).map { index ->
        val number = (index % 5) * 15 + index / 5 + 1
        ImportCellUi(
            text = if (index in free || index in missing) "" else number.toString(),
            isFree = index in free,
            readFlag = when (index) {
                in missing -> ImportFlag.MISSING
                in check -> ImportFlag.CHECK
                else -> null
            },
            invalid = emptySet(),
        )
    }

internal fun previewReview(): ImportUiState.Review = ImportUiState.Review(
    summary = ImportSummaryUi(regular = 2, lucky = 1, toCheck = 1, incomplete = 1),
    regular = listOf(
        ImportCardUi(1, "0158077", 1, 1, 1, previewCells(check = setOf(3)), null, isInGame = false, isFoundTwice = false, isIncomplete = false),
        ImportCardUi(2, null, 2, 1, 2, previewCells(missing = setOf(7)), null, isInGame = true, isFoundTwice = false, isIncomplete = true),
    ),
    lucky = listOf(
        ImportCardUi(
            3, "0064902", 1, 2, 1,
            previewCells(free = (0 until 25).toSet() - setOf(5, 6, 7, 8, 9, 15, 16, 17, 18, 19)),
            "=", isInGame = false, isFoundTwice = false, isIncomplete = false,
        ),
    ),
)
