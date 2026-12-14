package com.beam.bingle.ui.designsystem

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.size
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import com.beam.bingle.core.model.CardLayout

/** A Pattern's shape on a small 5×5 grid: filled squares for the cells in it (the picker and the library). */
@Composable
internal fun PatternPreview(cells: Set<Int>, description: String) {
    val side = CardLayout.SIZE_PER_SIDE
    val colors = MaterialTheme.colorScheme
    Column(
        Modifier.semantics { contentDescription = description },
        verticalArrangement = Arrangement.spacedBy(BingleSizes.cellBorder),
    ) {
        for (row in 0 until side) {
            Row(horizontalArrangement = Arrangement.spacedBy(BingleSizes.cellBorder)) {
                for (column in 0 until side) {
                    val filled = row * side + column in cells
                    Box(
                        Modifier
                            .size(BingleSizes.previewCell)
                            .background(if (filled) colors.primary else colors.surface)
                            .border(BingleSizes.cellBorder, colors.outline),
                    )
                }
            }
        }
    }
}
