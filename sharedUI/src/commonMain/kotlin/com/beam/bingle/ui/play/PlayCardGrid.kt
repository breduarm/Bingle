package com.beam.bingle.ui.play

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import bingle.sharedui.generated.resources.Res
import bingle.sharedui.generated.resources.editor_cell_description
import bingle.sharedui.generated.resources.editor_cell_free
import bingle.sharedui.generated.resources.play_card_description
import bingle.sharedui.generated.resources.play_cell_marked
import bingle.sharedui.generated.resources.play_cell_not_marked
import bingle.sharedui.generated.resources.play_cell_winning
import com.beam.bingle.core.model.CardLayout
import com.beam.bingle.feature.play.presentation.PlayCardUi
import com.beam.bingle.feature.play.presentation.PlayCellUi
import com.beam.bingle.ui.designsystem.BingleSizes
import org.jetbrains.compose.resources.stringResource

/**
 * A Card in Play: read-only, because Cells are marked only by Calls. A marked Cell gets a filled dauber
 * circle, not only a color; Cells of a won shape get a thick outline ([winningCells]).
 */
@Composable
internal fun PlayCardGrid(card: PlayCardUi, modifier: Modifier = Modifier, winningCells: Set<Int> = emptySet()) {
    val side = CardLayout.SIZE_PER_SIDE
    val description = stringResource(Res.string.play_card_description, cardTitle(card))
    Column(
        modifier.semantics { contentDescription = description },
        verticalArrangement = Arrangement.spacedBy(BingleSizes.cellGap),
    ) {
        Row(horizontalArrangement = Arrangement.spacedBy(BingleSizes.cellGap)) {
            // Read as part of each Cell's label instead.
            card.cells.take(side).forEach { cell ->
                Text(
                    cell.column,
                    style = MaterialTheme.typography.titleMedium,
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
                    PlayCell(card.cells[index], isWinning = index in winningCells, Modifier.weight(1f))
                }
            }
        }
    }
}

@Composable
private fun PlayCell(cell: PlayCellUi, isWinning: Boolean, modifier: Modifier) {
    val colors = MaterialTheme.colorScheme
    val description = cellDescription(cell, isWinning)
    Box(
        modifier
            .aspectRatio(1f)
            .background(if (cell.isFree) colors.surfaceVariant else colors.surface, MaterialTheme.shapes.small)
            .border(
                if (isWinning) BingleSizes.cellBorderEmphasized else BingleSizes.cellBorder,
                if (isWinning) colors.primary else colors.outline,
                MaterialTheme.shapes.small,
            )
            .clearAndSetSemantics { contentDescription = description },
        contentAlignment = Alignment.Center,
    ) {
        if (cell.isMarked) {
            Box(Modifier.fillMaxSize().padding(BingleSizes.cellGap).background(colors.primary, CircleShape))
        }
        val textColor = if (cell.isMarked) colors.onPrimary else colors.onSurface
        if (cell.isFree) {
            Text(stringResource(Res.string.editor_cell_free), style = MaterialTheme.typography.labelSmall, color = textColor)
        } else {
            Text(
                cell.number?.toString().orEmpty(),
                style = MaterialTheme.typography.titleMedium,
                fontWeight = if (cell.isMarked) FontWeight.Bold else FontWeight.Normal,
                color = textColor,
            )
        }
    }
}

/** "B, row 2, 7, marked" (spec 003 UX notes). */
@Composable
private fun cellDescription(cell: PlayCellUi, isWinning: Boolean): String {
    val value = if (cell.isFree) stringResource(Res.string.editor_cell_free) else cell.number?.toString().orEmpty()
    val parts = listOfNotNull(
        stringResource(Res.string.editor_cell_description, cell.column, cell.row, value),
        stringResource(if (cell.isMarked) Res.string.play_cell_marked else Res.string.play_cell_not_marked),
        if (isWinning) stringResource(Res.string.play_cell_winning) else null,
    )
    return parts.joinToString(", ")
}
