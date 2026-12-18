package com.beam.bingle.ui.designsystem

import androidx.compose.runtime.Composable
import bingle.sharedui.generated.resources.Res
import bingle.sharedui.generated.resources.card_row_default
import bingle.sharedui.generated.resources.lucky_card_row_default
import bingle.sharedui.generated.resources.pattern_blackout
import bingle.sharedui.generated.resources.pattern_four_corners
import bingle.sharedui.generated.resources.pattern_name_lucky
import bingle.sharedui.generated.resources.pattern_single_line
import bingle.sharedui.generated.resources.pattern_x
import bingle.sharedui.generated.resources.play_call
import com.beam.bingle.core.model.BuiltInPattern
import com.beam.bingle.core.model.PatternName
import org.jetbrains.compose.resources.stringResource

// Text every feature screen shows the same way. Formatting only: the shared state carries the data.

/** A built-in Pattern's localized name, or a custom Pattern's name as typed (spec 005 AC-30). */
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

/** A Pattern's name, with "(Lucky numbers)" for a lucky Pattern, wherever a win names it (spec 014 AC-24, AC-28). */
@Composable
internal fun patternName(name: PatternName, lucky: Boolean): String =
    if (lucky) stringResource(Res.string.pattern_name_lucky, patternName(name)) else patternName(name)

/** The Card's label, or "Card N" as in Game detail (spec 002 AC-5), or "Lucky card N" for a lucky Card (spec 014 AC-9). */
@Composable
internal fun cardTitle(label: String?, number: Int, lucky: Boolean = false): String =
    label ?: stringResource(if (lucky) Res.string.lucky_card_row_default else Res.string.card_row_default, number)

/** "B-7" (spec 003 AC-17). */
@Composable
internal fun callText(letter: String, number: Int): String = stringResource(Res.string.play_call, letter, number)
