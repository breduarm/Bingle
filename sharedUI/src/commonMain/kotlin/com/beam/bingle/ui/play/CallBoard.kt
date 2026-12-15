package com.beam.bingle.ui.play

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.text.font.FontWeight
import bingle.sharedui.generated.resources.Res
import bingle.sharedui.generated.resources.play_board_call
import bingle.sharedui.generated.resources.play_board_called
import bingle.sharedui.generated.resources.play_board_not_called
import bingle.sharedui.generated.resources.play_board_number
import bingle.sharedui.generated.resources.play_board_remove
import com.beam.bingle.feature.play.presentation.BoardGroupUi
import com.beam.bingle.feature.play.presentation.BoardNumberUi
import com.beam.bingle.feature.play.presentation.PlayEvent
import com.beam.bingle.ui.designsystem.BingleSizes
import com.beam.bingle.ui.designsystem.BingleSpacing
import org.jetbrains.compose.resources.stringResource

/**
 * The 75-number board (spec 010 AC-1 to AC-3): five letter boxes of 3 rows of 5. A tap calls a number, or
 * removes it if it is called; the ViewModel decides which. Every number keeps the 48dp touch target, so
 * the board scrolls (Q3).
 */
@Composable
internal fun CallBoard(
    board: List<BoardGroupUi>,
    enabled: Boolean,
    onEvent: (PlayEvent) -> Unit,
    modifier: Modifier = Modifier,
) {
    LazyColumn(
        modifier,
        contentPadding = PaddingValues(BingleSpacing.small),
        verticalArrangement = Arrangement.spacedBy(BingleSpacing.small),
    ) {
        items(board, key = { it.letter }) { group -> LetterBox(group, enabled, onEvent) }
    }
}

@Composable
private fun LetterBox(group: BoardGroupUi, enabled: Boolean, onEvent: (PlayEvent) -> Unit) {
    Surface(shape = MaterialTheme.shapes.large, color = MaterialTheme.colorScheme.surfaceContainer) {
        Column(
            Modifier.padding(BingleSpacing.small),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(BingleSpacing.small),
        ) {
            Surface(shape = MaterialTheme.shapes.small, color = MaterialTheme.colorScheme.secondaryContainer) {
                Text(
                    group.letter,
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                    modifier = Modifier.padding(horizontal = BingleSpacing.medium, vertical = BingleSizes.tagVerticalPadding)
                        .clearAndSetSemantics { heading(); contentDescription = group.letter },
                )
            }
            group.numbers.chunked(NUMBERS_PER_ROW).forEach { row ->
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(BingleSpacing.small)) {
                    row.forEach { number ->
                        NumberButton(group.letter, number, enabled, Modifier.weight(1f)) {
                            onEvent(PlayEvent.TapNumber(number.number))
                        }
                    }
                }
            }
        }
    }
}

/** Called is said in words and shown filled and bold, never by color alone. */
@Composable
private fun NumberButton(letter: String, number: BoardNumberUi, enabled: Boolean, modifier: Modifier, onClick: () -> Unit) {
    val colors = MaterialTheme.colorScheme
    val description = stringResource(Res.string.play_board_number, letter, number.number)
    val state = stringResource(if (number.isCalled) Res.string.play_board_called else Res.string.play_board_not_called)
    val action = stringResource(if (number.isCalled) Res.string.play_board_remove else Res.string.play_board_call)
    val shape = MaterialTheme.shapes.medium
    val alpha = if (enabled) 1f else DISABLED_ALPHA
    Box(
        modifier
            .heightIn(min = BingleSizes.minTouchTarget)
            .clip(shape)
            .background(
                (if (number.isCalled) colors.primary else colors.surfaceContainerHighest).copy(alpha = alpha),
                shape,
            )
            .then(if (number.isCalled) Modifier.border(BingleSizes.cellBorder, colors.outline, shape) else Modifier)
            .clickable(enabled = enabled, role = Role.Button, onClickLabel = action, onClick = onClick)
            // The click, its label, the role and the disabled state come from clickable; the text is replaced.
            .clearAndSetSemantics {
                contentDescription = description
                stateDescription = state
            },
        contentAlignment = Alignment.Center,
    ) {
        Text(
            number.number.toString(),
            style = MaterialTheme.typography.titleLarge,
            fontWeight = if (number.isCalled) FontWeight.Bold else FontWeight.Normal,
            color = (if (number.isCalled) colors.onPrimary else colors.onSurface).copy(alpha = alpha),
        )
    }
}

private const val NUMBERS_PER_ROW = 5
private const val DISABLED_ALPHA = 0.38f
