package com.beam.bingle.ui.cards

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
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
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.text.style.TextOverflow
import bingle.sharedui.generated.resources.Res
import bingle.sharedui.generated.resources.card_badge_incomplete
import bingle.sharedui.generated.resources.card_tag_lucky
import bingle.sharedui.generated.resources.cards_empty_body
import bingle.sharedui.generated.resources.cards_error
import bingle.sharedui.generated.resources.detail_cards_empty
import bingle.sharedui.generated.resources.lucky_cards_empty
import bingle.sharedui.generated.resources.lucky_cards_empty_body
import com.beam.bingle.feature.cards.presentation.CardListUiState
import com.beam.bingle.feature.cards.presentation.CardRow
import com.beam.bingle.ui.designsystem.BingleSpacing
import com.beam.bingle.ui.designsystem.BingleTag
import com.beam.bingle.ui.designsystem.PatternPreview
import com.beam.bingle.ui.designsystem.cardTitle
import org.jetbrains.compose.resources.stringResource

/**
 * The cards section of Game detail (spec 002 AC-2, AC-4 to AC-8), as items of the screen's lazy list,
 * so a Game with many Cards scrolls smoothly. "Add card" is the screen's floating action button.
 *
 * @param lucky the lucky Cards' list (spec 014 AC-3, AC-9): its own empty text, "Lucky card N", and each Card's shape.
 */
internal fun LazyListScope.cardListSection(state: CardListUiState, onOpenCard: (cardId: String) -> Unit, lucky: Boolean = false) {
    val keyPrefix = if (lucky) "lucky-" else ""
    when (state) {
        // Local reads are near-instant: show nothing rather than flash a spinner.
        CardListUiState.Loading -> Unit
        CardListUiState.Empty -> item(key = "${keyPrefix}cards-empty") {
            Column {
                Text(
                    stringResource(if (lucky) Res.string.lucky_cards_empty else Res.string.detail_cards_empty),
                    style = MaterialTheme.typography.bodyLarge,
                    modifier = Modifier.padding(horizontal = BingleSpacing.medium),
                )
                Text(
                    stringResource(if (lucky) Res.string.lucky_cards_empty_body else Res.string.cards_empty_body),
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(horizontal = BingleSpacing.medium, vertical = BingleSpacing.small),
                )
            }
        }
        CardListUiState.Error -> item(key = "${keyPrefix}cards-error") {
            Text(
                stringResource(Res.string.cards_error),
                style = MaterialTheme.typography.bodyLarge,
                modifier = Modifier.padding(horizontal = BingleSpacing.medium),
            )
        }
        is CardListUiState.Content -> items(state.rows, key = { keyPrefix + it.id }) { row ->
            CardListItem(row, onClick = { onOpenCard(row.id) })
        }
    }
}

@Composable
private fun CardListItem(row: CardRow, onClick: () -> Unit) {
    val name = cardTitle(row.label, row.number, row.isLuckyNumbers)
    ListItem(
        headlineContent = {
            // A long label is cut with an ellipsis so it never breaks the row.
            Text(name, maxLines = 1, overflow = TextOverflow.Ellipsis)
        },
        // A lucky Card shows the shape its numbers make (spec 014 AC-3). The row already says its name, so TalkBack
        // skips the picture rather than read the name twice.
        leadingContent = if (row.isLuckyNumbers) {
            { Box(Modifier.clearAndSetSemantics {}) { PatternPreview(row.shape, name) } }
        } else {
            null
        },
        trailingContent = if (row.isDraft || row.isLuckyNumbers) {
            {
                Row(horizontalArrangement = Arrangement.spacedBy(BingleSpacing.small)) {
                    if (row.isDraft) BingleTag(stringResource(Res.string.card_badge_incomplete), emphasized = true)
                    // Spec 014 AC-9: a lucky Card carries the tag wherever it is listed.
                    if (row.isLuckyNumbers) BingleTag(stringResource(Res.string.card_tag_lucky))
                }
            }
        } else {
            null
        },
        modifier = Modifier.clickable(role = Role.Button, onClick = onClick),
    )
}
