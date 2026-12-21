package com.beam.bingle.ui.cards.importing

import androidx.compose.material3.SnackbarHostState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import bingle.sharedui.generated.resources.Res
import bingle.sharedui.generated.resources.import_done
import bingle.sharedui.generated.resources.import_done_and
import bingle.sharedui.generated.resources.import_done_cards
import bingle.sharedui.generated.resources.import_done_incomplete
import bingle.sharedui.generated.resources.import_done_lucky
import kotlinx.coroutines.launch
import org.jetbrains.compose.resources.pluralStringResource
import org.jetbrains.compose.resources.stringResource

/** "28 cards and 4 lucky cards added, 2 incomplete" (spec 006 AC-39), with counts that agree in number (spec 011 AC-13). */
@Composable
internal fun importResultMessage(result: ImportResult): String {
    val cards = pluralStringResource(Res.plurals.import_done_cards, result.regular, result.regular)
    val lucky = pluralStringResource(Res.plurals.import_done_lucky, result.lucky, result.lucky)
    val what = when {
        result.lucky == 0 -> cards
        result.regular == 0 -> lucky
        else -> stringResource(Res.string.import_done_and, cards, lucky)
    }
    val total = result.regular + result.lucky
    val added = pluralStringResource(Res.plurals.import_done, total, what)
    return if (result.incomplete == 0) added else added + pluralStringResource(Res.plurals.import_done_incomplete, result.incomplete, result.incomplete)
}

/** Shows [result] once in [host], on the screen the import started from (AC-39). */
@Composable
internal fun ImportResultEffect(result: ImportResult?, host: SnackbarHostState, onShown: () -> Unit) {
    val message = result?.let { importResultMessage(it) }
    val currentOnShown by rememberUpdatedState(onShown)
    // The screen's scope, not the effect's: clearing the result ends the effect, and must not end the message with it.
    val scope = rememberCoroutineScope()
    LaunchedEffect(result) {
        if (message != null) {
            scope.launch { host.showSnackbar(message) }
            // Cleared at once, so it isn't shown again after a rotation.
            currentOnShown()
        }
    }
}
