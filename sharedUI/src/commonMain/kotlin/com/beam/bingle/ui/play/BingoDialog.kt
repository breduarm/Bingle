package com.beam.bingle.ui.play

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.paneTitle
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import bingle.sharedui.generated.resources.Res
import bingle.sharedui.generated.resources.bingo_announcement
import bingle.sharedui.generated.resources.bingo_keep_playing
import bingle.sharedui.generated.resources.bingo_title
import bingle.sharedui.generated.resources.bingo_win
import com.beam.bingle.feature.play.presentation.BingoUi
import com.beam.bingle.feature.play.presentation.PlayEvent
import com.beam.bingle.ui.designsystem.BingleSizes
import com.beam.bingle.ui.designsystem.BingleSpacing
import com.beam.bingle.ui.designsystem.patternName
import org.jetbrains.compose.resources.stringResource

/**
 * Every win from one action (spec 003 AC-26). Only "Keep playing" closes it: not back, not a tap outside,
 * and not the board, which the ViewModel ignores while it is open (AC-27; spec 010 AC-10).
 */
@Composable
internal fun BingoDialog(bingo: BingoUi, onEvent: (PlayEvent) -> Unit) {
    Dialog(
        onDismissRequest = {},
        properties = DialogProperties(dismissOnBackPress = false, dismissOnClickOutside = false, usePlatformDefaultWidth = false),
    ) {
        BingoContent(bingo, onEvent)
    }
}

@Composable
internal fun BingoContent(bingo: BingoUi, onEvent: (PlayEvent) -> Unit) {
    val winLines = bingo.wins.map { stringResource(Res.string.bingo_win, cardTitle(it.card), patternName(it.patternName)) }
    val announcement = stringResource(Res.string.bingo_announcement, winLines.joinToString(", "))
    // TalkBack reads a new window's pane title, so the win is announced as the dialog opens.
    Surface(
        shape = MaterialTheme.shapes.extraLarge,
        modifier = Modifier.padding(BingleSpacing.medium).semantics { paneTitle = announcement },
    ) {
        Column(
            Modifier.verticalScroll(rememberScrollState()).padding(BingleSpacing.large),
            verticalArrangement = Arrangement.spacedBy(BingleSpacing.medium),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Text(
                stringResource(Res.string.bingo_title),
                style = MaterialTheme.typography.displayMedium,
                fontWeight = FontWeight.Black,
                color = MaterialTheme.colorScheme.primary,
                modifier = Modifier.semantics {
                    heading()
                    liveRegion = LiveRegionMode.Assertive
                    contentDescription = announcement
                },
            )
            bingo.wins.forEachIndexed { i, win ->
                Text(winLines[i], style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
                PlayCardGrid(win.card, Modifier.fillMaxWidth(), winningCells = win.winningCells.toSet())
            }
            Button(
                onClick = { onEvent(PlayEvent.DismissBingo) },
                modifier = Modifier.fillMaxWidth().heightIn(min = BingleSizes.primaryButton),
            ) { Text(stringResource(Res.string.bingo_keep_playing), style = MaterialTheme.typography.titleMedium) }
        }
    }
}
