package com.beam.bingle.ui.designsystem

import androidx.compose.foundation.layout.Box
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
import bingle.sharedui.generated.resources.Res
import bingle.sharedui.generated.resources.action_cancel
import bingle.sharedui.generated.resources.action_delete
import bingle.sharedui.generated.resources.action_delete_game
import bingle.sharedui.generated.resources.action_more_options
import bingle.sharedui.generated.resources.action_ok
import bingle.sharedui.generated.resources.game_delete_body
import bingle.sharedui.generated.resources.game_delete_body_empty
import bingle.sharedui.generated.resources.game_delete_call_count
import bingle.sharedui.generated.resources.game_delete_card_count
import bingle.sharedui.generated.resources.game_delete_counts_both
import bingle.sharedui.generated.resources.game_delete_error_body
import bingle.sharedui.generated.resources.game_delete_error_title
import bingle.sharedui.generated.resources.game_delete_title
import bingle.sharedui.generated.resources.ic_more_vert
import kotlinx.datetime.LocalDate
import org.jetbrains.compose.resources.painterResource
import org.jetbrains.compose.resources.pluralStringResource
import org.jetbrains.compose.resources.stringResource

/**
 * The ⋮ menu of Game detail and the Finished game view, holding "Delete game" (spec 009 AC-1, AC-2). It's in a menu,
 * not a visible button, so it can't be tapped by accident. Disabled while a delete is under way.
 */
@Composable
internal fun GameOverflowMenu(onDeleteGame: () -> Unit, enabled: Boolean = true) {
    var expanded by remember { mutableStateOf(false) }
    Box {
        IconButton(onClick = { expanded = true }, enabled = enabled) {
            Icon(painterResource(Res.drawable.ic_more_vert), contentDescription = stringResource(Res.string.action_more_options))
        }
        DropdownMenu(expanded = expanded, onDismissRequest = { expanded = false }) {
            DropdownMenuItem(
                text = { Text(stringResource(Res.string.action_delete_game), color = MaterialTheme.colorScheme.error) },
                onClick = {
                    expanded = false
                    onDeleteGame()
                },
            )
        }
    }
}

/** The confirm prompt (spec 009 AC-5): names the Game and says what goes with it. */
@Composable
internal fun DeleteGameDialog(
    nickname: String,
    date: LocalDate,
    cardCount: Int,
    callCount: Int,
    onConfirm: () -> Unit,
    onDismiss: () -> Unit,
) {
    val cards = pluralStringResource(Res.plurals.game_delete_card_count, cardCount, cardCount)
    val calls = pluralStringResource(Res.plurals.game_delete_call_count, callCount, callCount)
    val what = when {
        cardCount > 0 && callCount > 0 -> stringResource(Res.string.game_delete_counts_both, cards, calls)
        cardCount > 0 -> cards
        callCount > 0 -> calls
        else -> null
    }
    val day = date.formatMedium()
    val body = if (what == null) {
        stringResource(Res.string.game_delete_body_empty, nickname, day)
    } else {
        stringResource(Res.string.game_delete_body, nickname, day, what)
    }
    BingleAlert(
        title = stringResource(Res.string.game_delete_title),
        body = body,
        actions = listOf(
            BingleAlertAction(stringResource(Res.string.action_delete), destructive = true, onClick = onConfirm),
            BingleAlertAction(stringResource(Res.string.action_cancel), onClick = onDismiss),
        ),
        onDismiss = onDismiss,
    )
}

/** A delete failed and nothing was deleted (spec 009 AC-17). */
@Composable
internal fun DeleteGameErrorAlert(onDismiss: () -> Unit) {
    BingleAlert(
        title = stringResource(Res.string.game_delete_error_title),
        body = stringResource(Res.string.game_delete_error_body),
        actions = listOf(BingleAlertAction(stringResource(Res.string.action_ok), onClick = onDismiss)),
        onDismiss = onDismiss,
    )
}
