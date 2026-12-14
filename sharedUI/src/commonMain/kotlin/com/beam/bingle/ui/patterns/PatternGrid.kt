package com.beam.bingle.ui.patterns

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.sizeIn
import androidx.compose.foundation.selection.toggleable
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import bingle.sharedui.generated.resources.Res
import bingle.sharedui.generated.resources.pattern_cell_description
import bingle.sharedui.generated.resources.pattern_cell_free_description
import bingle.sharedui.generated.resources.pattern_editor_free
import bingle.sharedui.generated.resources.pattern_grid_description
import com.beam.bingle.core.model.CardLayout
import com.beam.bingle.core.model.Column as BingoColumn
import com.beam.bingle.feature.patterns.presentation.PatternCellUi
import com.beam.bingle.ui.designsystem.BingleSizes
import org.jetbrains.compose.resources.stringResource

/**
 * The editor's 5×5 grid under B I N G O headers (spec 005 AC-8, AC-9). One tap toggles a Cell. A selected Cell
 * is filled and shows a check, so the state never relies on color alone; TalkBack reads it as a checkbox.
 */
@Composable
internal fun PatternGrid(cells: List<PatternCellUi>, enabled: Boolean, onToggle: (index: Int) -> Unit, modifier: Modifier = Modifier) {
    val side = CardLayout.SIZE_PER_SIDE
    val gridDescription = stringResource(Res.string.pattern_grid_description)
    Column(modifier.semantics { contentDescription = gridDescription }, verticalArrangement = Arrangement.spacedBy(BingleSizes.cellGap)) {
        Row(horizontalArrangement = Arrangement.spacedBy(BingleSizes.cellGap)) {
            BingoColumn.entries.forEach { column ->
                Text(
                    column.name,
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                    textAlign = TextAlign.Center,
                    modifier = Modifier.weight(1f).clearAndSetSemantics {},
                )
            }
        }
        cells.chunked(side).forEach { row ->
            Row(horizontalArrangement = Arrangement.spacedBy(BingleSizes.cellGap)) {
                row.forEach { cell -> PatternCell(cell, enabled, onToggle, Modifier.weight(1f)) }
            }
        }
    }
}

@Composable
private fun PatternCell(cell: PatternCellUi, enabled: Boolean, onToggle: (index: Int) -> Unit, modifier: Modifier) {
    val colors = MaterialTheme.colorScheme
    val description = if (cell.isCenter) {
        stringResource(Res.string.pattern_cell_free_description)
    } else {
        stringResource(Res.string.pattern_cell_description, cell.column.name, cell.row)
    }
    Box(
        modifier
            .sizeIn(minWidth = BingleSizes.minTouchTarget, minHeight = BingleSizes.minTouchTarget)
            .aspectRatio(1f)
            .background(if (cell.isSelected) colors.primary else colors.surface, MaterialTheme.shapes.small)
            .border(
                if (cell.isSelected) BingleSizes.cellBorderEmphasized else BingleSizes.cellBorder,
                if (cell.isSelected) colors.primary else colors.outline,
                MaterialTheme.shapes.small,
            )
            .toggleable(value = cell.isSelected, enabled = enabled, role = Role.Checkbox) { onToggle(cell.index) }
            .semantics { contentDescription = description },
        contentAlignment = Alignment.Center,
    ) {
        val content = if (cell.isSelected) colors.onPrimary else colors.onSurface
        Column(horizontalAlignment = Alignment.CenterHorizontally, modifier = Modifier.clearAndSetSemantics {}) {
            if (cell.isCenter) Text(stringResource(Res.string.pattern_editor_free), style = MaterialTheme.typography.labelMedium, color = content)
            if (cell.isSelected) Text("✓", style = MaterialTheme.typography.titleMedium, color = content)
        }
    }
}
