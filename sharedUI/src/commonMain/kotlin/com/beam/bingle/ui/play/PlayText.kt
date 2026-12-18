package com.beam.bingle.ui.play

import androidx.compose.runtime.Composable
import com.beam.bingle.feature.play.presentation.CallUi
import com.beam.bingle.feature.play.presentation.PlayCardUi
import com.beam.bingle.ui.designsystem.callText
import com.beam.bingle.ui.designsystem.cardTitle

/** Play's types in the shared text helpers of `ui/designsystem`. */
@Composable
internal fun callText(call: CallUi): String = callText(call.letter, call.number)

@Composable
internal fun cardTitle(card: PlayCardUi): String = cardTitle(card.label, card.number, card.isLuckyNumbers)
