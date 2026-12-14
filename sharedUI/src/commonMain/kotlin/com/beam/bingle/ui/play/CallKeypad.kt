package com.beam.bingle.ui.play

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Button
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import bingle.sharedui.generated.resources.Res
import bingle.sharedui.generated.resources.editor_key_backspace_symbol
import bingle.sharedui.generated.resources.play_key_backspace
import bingle.sharedui.generated.resources.play_key_call
import bingle.sharedui.generated.resources.play_key_undo
import bingle.sharedui.generated.resources.play_key_undo_description
import com.beam.bingle.feature.play.presentation.PlayEvent
import com.beam.bingle.ui.designsystem.BingleSizes
import com.beam.bingle.ui.designsystem.BingleSpacing
import org.jetbrains.compose.resources.stringResource

/**
 * The call keypad (plan decision 6), pinned at the bottom of Play: digits, ⌫, Undo and Call. A Call is
 * the digits plus one tap on Call (spec 003 AC-12, Principle 1).
 */
@Composable
internal fun CallKeypad(
    enabled: Boolean,
    canCall: Boolean,
    canUndo: Boolean,
    onEvent: (PlayEvent) -> Unit,
    modifier: Modifier = Modifier,
    entry: @Composable () -> Unit,
) {
    Surface(tonalElevation = BingleSizes.keypadElevation, modifier = modifier) {
        Column(
            Modifier.navigationBarsPadding().padding(BingleSpacing.small),
            verticalArrangement = Arrangement.spacedBy(BingleSpacing.small),
        ) {
            entry()
            for (digits in DIGIT_ROWS) {
                Row(horizontalArrangement = Arrangement.spacedBy(BingleSpacing.small)) {
                    digits.forEach { digit -> Key(digit.toString(), enabled = enabled) { onEvent(PlayEvent.Digit(digit)) } }
                }
            }
            Row(horizontalArrangement = Arrangement.spacedBy(BingleSpacing.small)) {
                Key(
                    stringResource(Res.string.play_key_undo),
                    description = stringResource(Res.string.play_key_undo_description),
                    enabled = canUndo,
                    weight = 2f,
                ) { onEvent(PlayEvent.Undo) }
                Key(
                    stringResource(Res.string.editor_key_backspace_symbol),
                    description = stringResource(Res.string.play_key_backspace),
                    enabled = enabled,
                ) { onEvent(PlayEvent.Backspace) }
                Key(stringResource(Res.string.play_key_call), enabled = enabled && canCall, weight = 2f, filled = true) {
                    onEvent(PlayEvent.ConfirmCall)
                }
            }
        }
    }
}

private val DIGIT_ROWS = listOf(listOf(1, 2, 3, 4, 5), listOf(6, 7, 8, 9, 0))

private val KEY_PADDING = PaddingValues(horizontal = BingleSizes.keyHorizontalPadding)

@Composable
private fun RowScope.Key(
    text: String,
    description: String? = null,
    enabled: Boolean = true,
    weight: Float = 1f,
    filled: Boolean = false,
    onClick: () -> Unit,
) {
    val modifier = Modifier
        .weight(weight)
        .heightIn(min = BingleSizes.keypadKey)
        .then(if (description != null) Modifier.semantics { contentDescription = description } else Modifier)
    val label: @Composable RowScope.() -> Unit = { Text(text, style = MaterialTheme.typography.titleLarge) }
    if (filled) {
        Button(onClick = onClick, enabled = enabled, modifier = modifier, contentPadding = KEY_PADDING, content = label)
    } else {
        OutlinedButton(onClick = onClick, enabled = enabled, modifier = modifier, contentPadding = KEY_PADDING, content = label)
    }
}
