package com.beam.bingle.ui.play

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import bingle.sharedui.generated.resources.Res
import bingle.sharedui.generated.resources.play_all_calls
import bingle.sharedui.generated.resources.play_no_calls
import com.beam.bingle.feature.play.presentation.CallUi
import com.beam.bingle.feature.play.presentation.PlayEvent
import com.beam.bingle.ui.designsystem.BingleSpacing
import com.beam.bingle.ui.designsystem.BingleTag
import org.jetbrains.compose.resources.stringResource

/** Every Call of the Game, newest first (spec 003 AC-21, Q6). */
@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
internal fun AllCallsSheet(calls: List<CallUi>, onEvent: (PlayEvent) -> Unit) {
    ModalBottomSheet(onDismissRequest = { onEvent(PlayEvent.HideAllCalls) }) {
        Column(
            Modifier.navigationBarsPadding().verticalScroll(rememberScrollState()).padding(BingleSpacing.medium),
            verticalArrangement = Arrangement.spacedBy(BingleSpacing.medium),
        ) {
            Text(
                stringResource(Res.string.play_all_calls),
                style = MaterialTheme.typography.titleLarge,
                modifier = Modifier.semantics { heading() },
            )
            if (calls.isEmpty()) Text(stringResource(Res.string.play_no_calls))
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(BingleSpacing.small),
                verticalArrangement = Arrangement.spacedBy(BingleSpacing.small),
            ) {
                calls.forEach { BingleTag(callText(it)) }
            }
        }
    }
}
