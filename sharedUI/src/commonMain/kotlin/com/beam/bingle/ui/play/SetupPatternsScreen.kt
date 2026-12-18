package com.beam.bingle.ui.play

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.Modifier
import androidx.compose.ui.tooling.preview.Preview
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import bingle.sharedui.generated.resources.Res
import bingle.sharedui.generated.resources.action_back
import bingle.sharedui.generated.resources.action_done
import bingle.sharedui.generated.resources.detail_patterns_error
import bingle.sharedui.generated.resources.play_error_save
import com.beam.bingle.core.model.BuiltInPattern
import com.beam.bingle.core.model.GameId
import com.beam.bingle.core.model.PatternName
import com.beam.bingle.feature.play.presentation.GamePatternsEffect
import com.beam.bingle.feature.play.presentation.GamePatternsEvent
import com.beam.bingle.feature.play.presentation.GamePatternsUiState
import com.beam.bingle.feature.play.presentation.GamePatternsViewModel
import com.beam.bingle.feature.play.presentation.PatternOptionUi
import com.beam.bingle.feature.play.presentation.PatternPickerUi
import com.beam.bingle.ui.designsystem.BingleSpacing
import com.beam.bingle.ui.designsystem.BingleTheme
import com.beam.bingle.ui.designsystem.CenteredMessage
import com.beam.bingle.ui.designsystem.SetupStepIndicator
import com.beam.bingle.ui.designsystem.SetupStepUi
import org.jetbrains.compose.resources.stringResource
import org.koin.compose.viewmodel.koinViewModel
import org.koin.core.parameter.parametersOf

/**
 * Setup step 3 (spec 012 AC-10 to AC-12): the Pattern picker as a full screen. "Done" saves and goes on to Game detail;
 * back returns to step 2 with nothing saved.
 */
@Composable
fun SetupPatternsRoute(
    gameId: String,
    onDone: () -> Unit,
    onBack: () -> Unit,
    onNewPattern: () -> Unit,
    createdPatternId: String?,
    onCreatedPatternHandled: () -> Unit,
    viewModel: GamePatternsViewModel = koinViewModel(key = "gamePatterns:setup:$gameId") { parametersOf(GameId(gameId), true) },
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val currentOnDone by rememberUpdatedState(onDone)
    LaunchedEffect(viewModel) {
        viewModel.effects.collect { effect ->
            when (effect) {
                GamePatternsEffect.Confirmed -> currentOnDone()
            }
        }
    }
    // A Pattern drawn with "New pattern" comes back selected (spec 005 AC-28).
    val currentOnCreatedPatternHandled by rememberUpdatedState(onCreatedPatternHandled)
    LaunchedEffect(createdPatternId) {
        if (createdPatternId != null) {
            viewModel.onEvent(GamePatternsEvent.PatternCreated(createdPatternId))
            currentOnCreatedPatternHandled()
        }
    }
    SetupPatternsScreen(state, viewModel::onEvent, onBack, onNewPattern)
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SetupPatternsScreen(
    state: GamePatternsUiState,
    onEvent: (GamePatternsEvent) -> Unit,
    onBack: () -> Unit,
    onNewPattern: () -> Unit,
) {
    Scaffold(
        topBar = {
            TopAppBar(
                title = {},
                // AC-12: back to step 2, nothing saved; the system back does the same.
                navigationIcon = { TextButton(onClick = onBack) { Text(stringResource(Res.string.action_back)) } },
            )
        },
    ) { padding ->
        val modifier = Modifier.fillMaxSize().padding(padding)
        when {
            state.loadFailed -> CenteredMessage(stringResource(Res.string.detail_patterns_error), modifier)
            else -> Column(modifier) {
                SetupStepIndicator(SetupStepUi.Patterns, Modifier.padding(horizontal = BingleSpacing.medium))
                // Opens with the screen once the Game is read; nothing to show before that (a local read).
                state.picker?.let { picker ->
                    PatternPickerContent(
                        picker,
                        PatternPickerActions(
                            onToggle = { onEvent(GamePatternsEvent.TogglePattern(it)) },
                            onConfirm = { onEvent(GamePatternsEvent.ConfirmPicker) },
                            onNewPattern = onNewPattern,
                        ),
                        Modifier.navigationBarsPadding(),
                        confirmLabel = Res.string.action_done, // AC-11
                        showTitle = false,
                        // Edge case: a failed save keeps the selection; the next "Done" clears this.
                        errorMessage = if (state.saveFailed) stringResource(Res.string.play_error_save) else null,
                    )
                }
            }
        }
    }
}

private val previewPicker = PatternPickerUi(
                listOf(
                    PatternOptionUi("single_line", PatternName.BuiltIn(BuiltInPattern.SINGLE_LINE), listOf(0, 1, 2, 3, 4), isSelected = true, isWon = false),
                    PatternOptionUi("four_corners", PatternName.BuiltIn(BuiltInPattern.FOUR_CORNERS), listOf(0, 4, 20, 24), isSelected = false, isWon = false),
                    PatternOptionUi("x", PatternName.BuiltIn(BuiltInPattern.X), listOf(0, 4, 6, 8, 12, 16, 18, 20, 24), isSelected = false, isWon = false),
                    PatternOptionUi("blackout", PatternName.BuiltIn(BuiltInPattern.BLACKOUT), (0 until 25).toList(), isSelected = false, isWon = false),
                ),
                canConfirm = true,
            )

@Preview
@Composable
private fun SetupPatternsPreview() = BingleTheme {
    SetupPatternsScreen(GamePatternsUiState(isLoading = false, picker = previewPicker), onEvent = {}, onBack = {}, onNewPattern = {})
}

/** Spec 014 AC-15, AC-16: the Game's lucky Patterns in their own section, already ticked. */
@Preview
@Composable
private fun SetupPatternsLuckyPreview() = BingleTheme {
    val picker = previewPicker.copy(
        options = previewPicker.options.map { it.copy(isSelected = false) },
        luckyOptions = listOf(
            PatternOptionUi("lucky_plus", PatternName.Custom("+"), listOf(2, 7, 10, 11, 13, 14, 17, 22), isSelected = true, isWon = false, isLucky = true),
        ),
    )
    SetupPatternsScreen(GamePatternsUiState(isLoading = false, picker = picker), onEvent = {}, onBack = {}, onNewPattern = {})
}

@Preview
@Composable
private fun SetupPatternsLoadingPreview() = BingleTheme {
    SetupPatternsScreen(GamePatternsUiState(), onEvent = {}, onBack = {}, onNewPattern = {})
}

@Preview
@Composable
private fun SetupPatternsLoadFailedPreview() = BingleTheme {
    SetupPatternsScreen(GamePatternsUiState(isLoading = false, loadFailed = true), onEvent = {}, onBack = {}, onNewPattern = {})
}

@Preview
@Composable
private fun SetupPatternsSaveFailedPreview() = BingleTheme {
    SetupPatternsScreen(
        GamePatternsUiState(isLoading = false, picker = previewPicker, saveFailed = true),
        onEvent = {}, onBack = {}, onNewPattern = {},
    )
}
