package com.beam.bingle.ui.play

import androidx.compose.runtime.Composable
import bingle.sharedui.generated.resources.Res
import bingle.sharedui.generated.resources.card_row_default
import bingle.sharedui.generated.resources.pattern_blackout
import bingle.sharedui.generated.resources.pattern_four_corners
import bingle.sharedui.generated.resources.pattern_single_line
import bingle.sharedui.generated.resources.pattern_x
import bingle.sharedui.generated.resources.play_call
import com.beam.bingle.core.model.BuiltInPattern
import com.beam.bingle.core.model.PatternName
import com.beam.bingle.feature.play.presentation.CallUi
import com.beam.bingle.feature.play.presentation.PlayCardUi
import org.jetbrains.compose.resources.stringResource

/** Formatting only: the shared state carries the data, and the text is localized here. */
@Composable
internal fun patternName(name: PatternName): String = when (name) {
    is PatternName.Custom -> name.text
    is PatternName.BuiltIn -> stringResource(
        when (name.pattern) {
            BuiltInPattern.SINGLE_LINE -> Res.string.pattern_single_line
            BuiltInPattern.FOUR_CORNERS -> Res.string.pattern_four_corners
            BuiltInPattern.X -> Res.string.pattern_x
            BuiltInPattern.BLACKOUT -> Res.string.pattern_blackout
        },
    )
}

/** "B-7" (spec 003 AC-17). */
@Composable
internal fun callText(call: CallUi): String = stringResource(Res.string.play_call, call.letter, call.number)

/** The label, or "Card N" as in Game detail. */
@Composable
internal fun cardTitle(card: PlayCardUi): String = card.label ?: stringResource(Res.string.card_row_default, card.number)
