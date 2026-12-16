package com.beam.bingle.ui.play

import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import bingle.sharedui.generated.resources.Res
import bingle.sharedui.generated.resources.play_card_description
import com.beam.bingle.feature.play.presentation.PlayCardUi
import com.beam.bingle.ui.designsystem.GridCell
import com.beam.bingle.ui.designsystem.ReadOnlyCardGrid
import com.beam.bingle.ui.designsystem.WinStyle
import org.jetbrains.compose.resources.stringResource

/**
 * A Card in Play: read-only, because Cells are marked only by Calls. Its won Cells glow gold (spec 013 AC-17): every
 * shape it won, or only [winningCells] when given (the Bingo! dialog shows each win's own shape).
 */
@Composable
internal fun PlayCardGrid(
    card: PlayCardUi,
    modifier: Modifier = Modifier,
    winningCells: Set<Int> = card.wonCells.toSet(),
    compact: Boolean = false,
) {
    ReadOnlyCardGrid(
        cells = card.cells.map { GridCell(it.number, it.isFree, it.isMarked, it.column, it.row) },
        description = stringResource(Res.string.play_card_description, cardTitle(card)),
        modifier = modifier,
        winningCells = winningCells,
        compact = compact,
        winStyle = WinStyle.Glow,
    )
}
