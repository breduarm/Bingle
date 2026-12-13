package com.beam.bingle.ui.cards

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import bingle.sharedui.generated.resources.Res
import bingle.sharedui.generated.resources.editor_key_backspace
import bingle.sharedui.generated.resources.editor_key_backspace_symbol
import bingle.sharedui.generated.resources.editor_key_free
import bingle.sharedui.generated.resources.editor_key_next
import bingle.sharedui.generated.resources.editor_key_number
import bingle.sharedui.generated.resources.editor_make_free
import bingle.sharedui.generated.resources.editor_make_number
import com.beam.bingle.feature.cards.presentation.CardEditorEvent
import com.beam.bingle.feature.cards.presentation.KeypadMode
import com.beam.bingle.ui.designsystem.BingleSizes
import com.beam.bingle.ui.designsystem.BingleSpacing
import org.jetbrains.compose.resources.stringResource

/**
 * The in-app numeric keypad (plan decision 3): digits, FREE/Number for the focused Cell, clear and Next.
 * Every key is at least [BingleSizes.keypadKey] tall.
 */
@Composable
internal fun CardKeypad(mode: KeypadMode, focusedIndex: Int, onEvent: (CardEditorEvent) -> Unit, modifier: Modifier = Modifier) {
    val acceptsDigits = mode == KeypadMode.NUMBER
    Surface(tonalElevation = BingleSizes.keypadElevation, modifier = modifier) {
        Column(
            // The keypad is the screen's bottom bar, so it keeps clear of the navigation bar itself.
            Modifier.navigationBarsPadding().padding(BingleSpacing.small),
            verticalArrangement = Arrangement.spacedBy(BingleSpacing.small),
        ) {
            for (digits in DIGIT_ROWS) {
                Row(horizontalArrangement = Arrangement.spacedBy(BingleSpacing.small)) {
                    digits.forEach { digit ->
                        Key(digit.toString(), enabled = acceptsDigits) { onEvent(CardEditorEvent.Digit(digit)) }
                    }
                }
            }
            Row(horizontalArrangement = Arrangement.spacedBy(BingleSpacing.small)) {
                when (mode) {
                    KeypadMode.NUMBER -> Key(
                        stringResource(Res.string.editor_key_free),
                        description = stringResource(Res.string.editor_make_free),
                        weight = 2f,
                    ) { onEvent(CardEditorEvent.MakeFree(focusedIndex)) }
                    KeypadMode.FREE -> Key(
                        stringResource(Res.string.editor_key_number),
                        description = stringResource(Res.string.editor_make_number),
                        weight = 2f,
                    ) { onEvent(CardEditorEvent.MakeNumber(focusedIndex)) }
                }
                Key(
                    stringResource(Res.string.editor_key_backspace_symbol),
                    description = stringResource(Res.string.editor_key_backspace),
                    enabled = acceptsDigits,
                ) { onEvent(CardEditorEvent.Backspace) }
                Key(stringResource(Res.string.editor_key_next), weight = 2f, filled = true) { onEvent(CardEditorEvent.Next) }
            }
        }
    }
}

private val DIGIT_ROWS = listOf(listOf(1, 2, 3, 4, 5), listOf(6, 7, 8, 9, 0))

/** Narrow side padding, so a digit keeps its room at large font scales. */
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
    val label: @Composable RowScope.() -> Unit = { Text(text, style = MaterialTheme.typography.titleMedium) }
    if (filled) {
        FilledTonalButton(onClick = onClick, enabled = enabled, modifier = modifier, contentPadding = KEY_PADDING, content = label)
    } else {
        OutlinedButton(onClick = onClick, enabled = enabled, modifier = modifier, contentPadding = KEY_PADDING, content = label)
    }
}
