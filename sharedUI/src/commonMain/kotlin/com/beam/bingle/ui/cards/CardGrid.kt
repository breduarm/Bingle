package com.beam.bingle.ui.cards

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.relocation.BringIntoViewRequester
import androidx.compose.foundation.relocation.bringIntoViewRequester
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.CustomAccessibilityAction
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.customActions
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import bingle.sharedui.generated.resources.Res
import bingle.sharedui.generated.resources.editor_cell_description
import bingle.sharedui.generated.resources.editor_cell_duplicate
import bingle.sharedui.generated.resources.editor_cell_empty
import bingle.sharedui.generated.resources.editor_cell_free
import bingle.sharedui.generated.resources.editor_cell_in_pattern
import bingle.sharedui.generated.resources.editor_cell_marker
import bingle.sharedui.generated.resources.editor_cell_missing
import bingle.sharedui.generated.resources.editor_cell_missing_marker
import bingle.sharedui.generated.resources.editor_cell_out_of_range
import bingle.sharedui.generated.resources.editor_cell_route_marker
import bingle.sharedui.generated.resources.editor_grid_description
import bingle.sharedui.generated.resources.editor_make_free
import bingle.sharedui.generated.resources.editor_make_number
import bingle.sharedui.generated.resources.import_cell_check
import bingle.sharedui.generated.resources.import_cell_unreadable
import bingle.sharedui.generated.resources.import_cell_unreadable_marker
import com.beam.bingle.core.model.CardLayout
import com.beam.bingle.core.model.CellFlag
import com.beam.bingle.feature.cards.importing.presentation.ImportFlag
import com.beam.bingle.feature.cards.presentation.CardEditorEvent
import com.beam.bingle.feature.cards.presentation.CellUi
import com.beam.bingle.ui.designsystem.BingleSizes
import org.jetbrains.compose.resources.stringResource

/**
 * The 5×5 grid under B I N G O. A flagged or missing Cell shows a "!" marker as well as an error
 * border, and FREE shows the word, so no state relies on color alone.
 */
@Composable
internal fun CardGrid(cells: List<CellUi>, onEvent: (CardEditorEvent) -> Unit, modifier: Modifier = Modifier) {
    val side = CardLayout.SIZE_PER_SIDE
    val gridDescription = stringResource(Res.string.editor_grid_description)
    Column(
        modifier.semantics { contentDescription = gridDescription },
        verticalArrangement = Arrangement.spacedBy(BingleSizes.cellGap),
    ) {
        Row(horizontalArrangement = Arrangement.spacedBy(BingleSizes.cellGap)) {
            // The headers are read as part of each Cell's label, so they are hidden from screen readers.
            cells.take(side).forEach { cell ->
                Text(
                    cell.column.name,
                    style = MaterialTheme.typography.titleLarge,
                    fontWeight = FontWeight.Bold,
                    textAlign = TextAlign.Center,
                    modifier = Modifier.weight(1f).clearAndSetSemantics {},
                )
            }
        }
        for (row in 0 until side) {
            Row(horizontalArrangement = Arrangement.spacedBy(BingleSizes.cellGap)) {
                for (column in 0 until side) {
                    val index = row * side + column
                    CardCell(cells[index], index, onEvent, Modifier.weight(1f))
                }
            }
        }
    }
}

@Composable
private fun CardCell(cell: CellUi, index: Int, onEvent: (CardEditorEvent) -> Unit, modifier: Modifier) {
    // A Missing Cell (spec 006 AC-29) needs a number or FREE before the Card can be saved: pointed out like a flag.
    // A read flag of an import (spec 006 AC-28) too: a number to check, or print that couldn't be read.
    val needsAttention = cell.flags.isNotEmpty() || cell.isMissing || cell.readFlag == ImportFlag.CHECK
    val colors = MaterialTheme.colorScheme
    val borderColor = when {
        needsAttention -> colors.error
        cell.isFocused -> colors.primary
        else -> colors.outline
    }
    // A Cell of the chosen lucky Pattern (spec 014 AC-7b): tinted, with a dot, and said by TalkBack, so not by color alone.
    val borderWidth = if (cell.isFocused || needsAttention) BingleSizes.cellBorderEmphasized else BingleSizes.cellBorder
    val description = cellDescription(cell)
    val makeFree = stringResource(Res.string.editor_make_free)
    val makeNumber = stringResource(Res.string.editor_make_number)
    // On a small screen part of the grid may scroll away: keep the Cell being typed in on screen.
    val bringIntoView = remember { BringIntoViewRequester() }
    LaunchedEffect(cell.isFocused) { if (cell.isFocused) bringIntoView.bringIntoView() }
    Box(
        modifier
            .bringIntoViewRequester(bringIntoView)
            .heightIn(min = BingleSizes.minTouchTarget)
            .aspectRatio(1f)
            .background(
                when {
                    cell.isFree -> colors.surfaceVariant
                    cell.isInRoute -> colors.primaryContainer
                    else -> colors.surface
                },
                MaterialTheme.shapes.small,
            )
            .border(borderWidth, borderColor, MaterialTheme.shapes.small)
            .clickable { onEvent(CardEditorEvent.CellTapped(index)) }
            .clearAndSetSemantics {
                contentDescription = description
                role = Role.Button
                selected = cell.isFocused
                // Reachable without a long press: TalkBack's actions menu (spec 002 UX notes).
                customActions = listOf(
                    if (cell.isFree) {
                        CustomAccessibilityAction(makeNumber) { onEvent(CardEditorEvent.MakeNumber(index)); true }
                    } else {
                        CustomAccessibilityAction(makeFree) { onEvent(CardEditorEvent.MakeFree(index)); true }
                    },
                )
            },
        contentAlignment = Alignment.Center,
    ) {
        if (cell.isFree) {
            Text(stringResource(Res.string.editor_cell_free), style = MaterialTheme.typography.labelMedium)
        } else if (cell.isMissing) {
            val marker = if (cell.readFlag == ImportFlag.UNREADABLE) Res.string.import_cell_unreadable_marker else Res.string.editor_cell_missing_marker
            Text(stringResource(marker), style = MaterialTheme.typography.titleLarge, color = colors.error)
        } else {
            Text(cell.text, style = MaterialTheme.typography.titleLarge)
        }
        if (cell.isInRoute) {
            Text(
                stringResource(Res.string.editor_cell_route_marker),
                color = colors.primary,
                style = MaterialTheme.typography.labelLarge,
                fontWeight = FontWeight.Bold,
                modifier = Modifier.align(Alignment.BottomStart).padding(start = BingleSizes.cellGap),
            )
        }
        if (needsAttention) {
            Text(
                stringResource(Res.string.editor_cell_marker),
                color = colors.error,
                style = MaterialTheme.typography.labelLarge,
                fontWeight = FontWeight.Bold,
                modifier = Modifier.align(Alignment.TopEnd).padding(end = BingleSizes.cellGap),
            )
        }
    }
}

/** "B, row 2, 22, out of range 1 to 15" (spec 002 UX notes). */
@Composable
private fun cellDescription(cell: CellUi): String {
    val value = when {
        cell.isFree -> stringResource(Res.string.editor_cell_free)
        cell.isEmpty -> stringResource(Res.string.editor_cell_empty)
        cell.isMissing -> stringResource(Res.string.editor_cell_missing)
        else -> cell.text
    }
    val problems = buildList {
        if (CellFlag.OUT_OF_RANGE in cell.flags) {
            add(stringResource(Res.string.editor_cell_out_of_range, cell.rangeStart, cell.rangeEnd))
        }
        if (CellFlag.DUPLICATE in cell.flags) add(stringResource(Res.string.editor_cell_duplicate))
        if (cell.isInRoute) add(stringResource(Res.string.editor_cell_in_pattern))
        when (cell.readFlag) {
            ImportFlag.CHECK -> add(stringResource(Res.string.import_cell_check))
            ImportFlag.UNREADABLE -> add(stringResource(Res.string.import_cell_unreadable))
            ImportFlag.MISSING, null -> Unit
        }
    }
    val base = stringResource(Res.string.editor_cell_description, cell.column.name, cell.row, value)
    return (listOf(base) + problems).joinToString(", ")
}
