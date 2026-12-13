package com.beam.bingle.ui.cards

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.ListItem
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.style.TextOverflow
import bingle.sharedui.generated.resources.Res
import bingle.sharedui.generated.resources.card_badge_incomplete
import bingle.sharedui.generated.resources.card_row_default
import bingle.sharedui.generated.resources.card_tag_lucky
import bingle.sharedui.generated.resources.cards_empty_body
import bingle.sharedui.generated.resources.cards_error
import bingle.sharedui.generated.resources.detail_cards_empty
import com.beam.bingle.feature.cards.presentation.CardListUiState
import com.beam.bingle.feature.cards.presentation.CardRow
import com.beam.bingle.ui.designsystem.BingleSpacing
import com.beam.bingle.ui.designsystem.BingleTag
import org.jetbrains.compose.resources.stringResource

/**
 * The cards section of Game detail (spec 002 AC-2, AC-4 to AC-8), as items of the screen's lazy list,
 * so a Game with many Cards scrolls smoothly. "Add card" is the screen's floating action button.
 */
internal fun LazyListScope.cardListSection(state: CardListUiState, onOpenCard: (cardId: String) -> Unit) {
    when (state) {
        // Local reads are near-instant: show nothing rather than flash a spinner.
        CardListUiState.Loading -> Unit
        CardListUiState.Empty -> item(key = "cards-empty") {
            Column {
                Text(
                    stringResource(Res.string.detail_cards_empty),
                    style = MaterialTheme.typography.bodyLarge,
                    modifier = Modifier.padding(horizontal = BingleSpacing.medium),
                )
                Text(
                    stringResource(Res.string.cards_empty_body),
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(horizontal = BingleSpacing.medium, vertical = BingleSpacing.small),
                )
            }
        }
        CardListUiState.Error -> item(key = "cards-error") {
            Text(
                stringResource(Res.string.cards_error),
                style = MaterialTheme.typography.bodyLarge,
                modifier = Modifier.padding(horizontal = BingleSpacing.medium),
            )
        }
        is CardListUiState.Content -> items(state.rows, key = { it.id }) { row ->
            CardListItem(row, onClick = { onOpenCard(row.id) })
        }
    }
}

@Composable
private fun CardListItem(row: CardRow, onClick: () -> Unit) {
    ListItem(
        headlineContent = {
            // A long label is cut with an ellipsis so it never breaks the row.
            Text(
                row.label ?: stringResource(Res.string.card_row_default, row.number),
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        },
        trailingContent = if (row.isDraft || row.isLuckyNumbers) {
            {
                Row(horizontalArrangement = Arrangement.spacedBy(BingleSpacing.small)) {
                    if (row.isDraft) BingleTag(stringResource(Res.string.card_badge_incomplete), emphasized = true)
                    if (row.isLuckyNumbers) BingleTag(stringResource(Res.string.card_tag_lucky))
                }
            }
        } else {
            null
        },
        modifier = Modifier.clickable(role = Role.Button, onClick = onClick),
    )
}
