package com.beam.bingle.ui.designsystem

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
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import bingle.sharedui.generated.resources.Res
import bingle.sharedui.generated.resources.editor_cell_description
import bingle.sharedui.generated.resources.editor_cell_free
import bingle.sharedui.generated.resources.editor_cell_free_symbol
import bingle.sharedui.generated.resources.play_cell_marked
import bingle.sharedui.generated.resources.play_cell_not_marked
import bingle.sharedui.generated.resources.play_cell_winning
import com.beam.bingle.core.model.CardLayout
import org.jetbrains.compose.resources.stringResource

/**
 * One Cell of a read-only Card. Features map their own Cell state to it.
 *
 * @property number null for a FREE or an empty Cell.
 * @property column the column letter and [row] 1–5, for accessibility ("B, row 2, 7, marked").
 */
internal data class GridCell(val number: Int?, val isFree: Boolean, val isMarked: Boolean, val column: String, val row: Int)

/**
 * A read-only Card, as Play and the Finished game view draw it (spec 004 plan). A marked Cell gets a filled
 * dauber circle, not only a color; Cells of a won shape ([winningCells]) get a thick outline, gold and glowing with
 * [WinStyle.Glow] (spec 013 AC-17), so they differ from a marked Cell by more than color (AC-21).
 *
 * @param description what a screen reader says for the whole Card, e.g. "Card 2".
 * @param compact the small Card of Play's Cards row (spec 010 AC-14): no letter header, tighter gaps and
 *   smaller numbers, still at its true 5×5 shape.
 */
@Composable
internal fun ReadOnlyCardGrid(
    cells: List<GridCell>,
    description: String,
    modifier: Modifier = Modifier,
    winningCells: Set<Int> = emptySet(),
    compact: Boolean = false,
    winStyle: WinStyle = WinStyle.Outline,
) {
    val side = CardLayout.SIZE_PER_SIDE
    val gap = if (compact) BingleSizes.compactCellGap else BingleSizes.cellGap
    val gold = winGold()
    Column(
        modifier.semantics { contentDescription = description },
        verticalArrangement = Arrangement.spacedBy(gap),
    ) {
        if (!compact) Row(horizontalArrangement = Arrangement.spacedBy(gap)) {
            // Read as part of each Cell's label instead.
            cells.take(side).forEach { cell ->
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
            Row(horizontalArrangement = Arrangement.spacedBy(gap)) {
                for (column in 0 until side) {
                    val index = row * side + column
                    GridCellBox(cells[index], index, isWinning = index in winningCells, compact, winStyle, gold, Modifier.weight(1f))
                }
            }
        }
    }
}

@Composable
private fun GridCellBox(
    cell: GridCell,
    index: Int,
    isWinning: Boolean,
    compact: Boolean,
    winStyle: WinStyle,
    gold: WinGold,
    modifier: Modifier,
) {
    val colors = MaterialTheme.colorScheme
    val description = cellDescription(cell, isWinning)
    val glow = isWinning && winStyle == WinStyle.Glow
    val glowModifier = if (glow) {
        // No sparkle on a compact Cell, about 17dp wide: it would cover the number. The halo and border show the win.
        val gap = if (compact) BingleSizes.compactCellGap else BingleSizes.cellGap
        Modifier.winGlow(winGlowClock(), gold, BingleSizes.cellCornerRadius, gap, seed = index, sparkles = !compact)
    } else {
        Modifier
    }
    Box(
        modifier
            .aspectRatio(1f)
            .then(glowModifier)
            .background(if (cell.isFree) colors.surfaceVariant else colors.surface, MaterialTheme.shapes.small)
            .border(
                if (isWinning) BingleSizes.cellBorderEmphasized else BingleSizes.cellBorder,
                when {
                    glow -> gold.border
                    isWinning -> colors.primary
                    else -> colors.outline
                },
                MaterialTheme.shapes.small,
            )
            .clearAndSetSemantics { contentDescription = description },
        contentAlignment = Alignment.Center,
    ) {
        if (cell.isMarked) {
            Box(
                Modifier.fillMaxSize()
                    .padding(if (compact) BingleSizes.compactCellGap else BingleSizes.cellGap)
                    .background(if (glow) gold.dauber else colors.primary, CircleShape),
            )
        }
        val textColor = when {
            cell.isMarked && glow -> gold.onDauber
            cell.isMarked -> colors.onPrimary
            else -> colors.onSurface
        }
        if (cell.isFree) {
            // "FREE" does not fit a compact Cell, about 17dp wide: a star there. The screen reader still says FREE.
            Text(
                stringResource(if (compact) Res.string.editor_cell_free_symbol else Res.string.editor_cell_free),
                style = if (compact) compactStyle() else MaterialTheme.typography.labelSmall,
                maxLines = 1,
                color = textColor,
            )
        } else {
            Text(
                cell.number?.toString().orEmpty(),
                style = if (compact) compactStyle() else MaterialTheme.typography.titleMedium,
                fontWeight = if (cell.isMarked) FontWeight.Bold else FontWeight.Normal,
                maxLines = 1,
                color = textColor,
            )
        }
    }
}

/** "B, row 2, 7, marked" (spec 003 UX notes). */
@Composable
private fun cellDescription(cell: GridCell, isWinning: Boolean): String {
    val value = if (cell.isFree) stringResource(Res.string.editor_cell_free) else cell.number?.toString().orEmpty()
    val parts = listOfNotNull(
        stringResource(Res.string.editor_cell_description, cell.column, cell.row, value),
        stringResource(if (cell.isMarked) Res.string.play_cell_marked else Res.string.play_cell_not_marked),
        if (isWinning) stringResource(Res.string.play_cell_winning) else null,
    )
    return parts.joinToString(", ")
}

/**
 * A compact Card keeps its size on every device (spec 010 AC-14), so its text does not grow with the font
 * scale, which would clip it: a fixed size, in dp, that fits two digits in a Cell. Large text is read by
 * TalkBack from each Cell's description.
 */
@Composable
private fun compactStyle() = MaterialTheme.typography.labelMedium.copy(
    fontSize = with(LocalDensity.current) { BingleSizes.compactCellText.toSp() },
    lineHeight = with(LocalDensity.current) { BingleSizes.compactCellText.toSp() },
)
