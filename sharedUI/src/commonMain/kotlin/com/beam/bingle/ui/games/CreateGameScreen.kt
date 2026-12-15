package com.beam.bingle.ui.games

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.DatePicker
import androidx.compose.material3.DatePickerDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.rememberDatePickerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.tooling.preview.Preview
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import bingle.sharedui.generated.resources.Res
import bingle.sharedui.generated.resources.action_cancel
import bingle.sharedui.generated.resources.action_confirm_create
import bingle.sharedui.generated.resources.action_ok
import bingle.sharedui.generated.resources.action_save
import bingle.sharedui.generated.resources.create_date_change
import bingle.sharedui.generated.resources.create_date_label
import bingle.sharedui.generated.resources.create_error_nickname_required
import bingle.sharedui.generated.resources.create_error_nickname_too_long
import bingle.sharedui.generated.resources.create_error_save_failed
import bingle.sharedui.generated.resources.create_nickname_counter
import bingle.sharedui.generated.resources.create_nickname_counter_description
import bingle.sharedui.generated.resources.create_nickname_label
import bingle.sharedui.generated.resources.create_nickname_placeholder
import bingle.sharedui.generated.resources.create_title
import bingle.sharedui.generated.resources.edit_game_title
import com.beam.bingle.core.model.GameId
import com.beam.bingle.feature.games.presentation.CreateGameEffect
import com.beam.bingle.feature.games.presentation.CreateGameError
import com.beam.bingle.feature.games.presentation.CreateGameEvent
import com.beam.bingle.feature.games.presentation.CreateGameUiState
import com.beam.bingle.feature.games.presentation.CreateGameViewModel
import com.beam.bingle.feature.games.presentation.EditGameViewModel
import com.beam.bingle.ui.designsystem.BingleSpacing
import com.beam.bingle.ui.designsystem.BingleTheme
import com.beam.bingle.ui.designsystem.formatMedium
import kotlinx.datetime.LocalDate
import org.jetbrains.compose.resources.stringResource
import org.koin.compose.viewmodel.koinViewModel
import org.koin.core.parameter.parametersOf

@Composable
fun CreateGameRoute(
    onCreated: (gameId: String) -> Unit,
    onClose: () -> Unit,
    viewModel: CreateGameViewModel = koinViewModel(),
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val currentOnCreated by rememberUpdatedState(onCreated)
    val currentOnClose by rememberUpdatedState(onClose)
    LaunchedEffect(viewModel) {
        viewModel.effects.collect { effect ->
            when (effect) {
                is CreateGameEffect.NavigateToDetail -> currentOnCreated(effect.gameId)
                CreateGameEffect.Close -> currentOnClose()
                CreateGameEffect.Confirmed -> Unit // Edit game only
            }
        }
    }
    CreateGameScreen(state = state, onEvent = viewModel::onEvent)
}

/** "Edit game" (spec 008 AC-1 to AC-6): the Create game form, filled in with the Game's nickname and date. */
@Composable
fun EditGameRoute(
    gameId: String,
    onClose: () -> Unit,
    viewModel: EditGameViewModel = koinViewModel(key = "editGame:$gameId") { parametersOf(GameId(gameId)) },
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val currentOnClose by rememberUpdatedState(onClose)
    LaunchedEffect(viewModel) {
        viewModel.effects.collect { effect ->
            when (effect) {
                // Saved, unchanged or cancelled: Edit game closes either way (spec 008).
                CreateGameEffect.Confirmed, CreateGameEffect.Close -> currentOnClose()
                is CreateGameEffect.NavigateToDetail -> Unit // never sent when editing
            }
        }
    }
    CreateGameScreen(state = state, onEvent = viewModel::onEvent, isEditing = true)
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun CreateGameScreen(state: CreateGameUiState, onEvent: (CreateGameEvent) -> Unit, isEditing: Boolean = false) {
    // Back during a save is swallowed, like Cancel: the save can't be taken back (AC-14).
    BackHandler(enabled = state.isSaving) {}
    var showDatePicker by rememberSaveable { mutableStateOf(false) }
    val focusRequester = remember { FocusRequester() }
    // Create game: open, type, confirm (Principle 1). Editing opens without the keyboard (spec 008 UX notes).
    LaunchedEffect(Unit) { if (!isEditing) focusRequester.requestFocus() }
    val enabled = !state.isSaving && !state.isLoading

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text(stringResource(if (isEditing) Res.string.edit_game_title else Res.string.create_title)) },
                navigationIcon = {
                    TextButton(onClick = { onEvent(CreateGameEvent.Cancel) }, enabled = !state.isSaving) {
                        Text(stringResource(Res.string.action_cancel))
                    }
                },
                actions = {
                    TextButton(onClick = { onEvent(CreateGameEvent.Confirm) }, enabled = enabled) {
                        Text(stringResource(if (isEditing) Res.string.action_save else Res.string.action_confirm_create))
                    }
                },
            )
        },
    ) { padding ->
        Column(
            modifier = Modifier.fillMaxSize().padding(padding).padding(BingleSpacing.medium),
            verticalArrangement = Arrangement.spacedBy(BingleSpacing.medium),
        ) {
            val nicknameError = when (state.error) {
                CreateGameError.NicknameRequired -> stringResource(Res.string.create_error_nickname_required)
                CreateGameError.NicknameTooLong ->
                    stringResource(Res.string.create_error_nickname_too_long, state.maxNicknameLength)
                CreateGameError.SaveFailed, null -> null
            }
            OutlinedTextField(
                value = state.nickname,
                onValueChange = { onEvent(CreateGameEvent.NicknameChanged(it)) },
                label = { Text(stringResource(Res.string.create_nickname_label)) },
                placeholder = { Text(stringResource(Res.string.create_nickname_placeholder)) },
                supportingText = {
                    if (nicknameError != null) {
                        Text(nicknameError)
                    } else {
                        val counterDescription = stringResource(
                            Res.string.create_nickname_counter_description, state.nicknameLength, state.maxNicknameLength,
                        )
                        Text(
                            stringResource(Res.string.create_nickname_counter, state.nicknameLength, state.maxNicknameLength),
                            modifier = Modifier.semantics { contentDescription = counterDescription },
                        )
                    }
                },
                isError = nicknameError != null || state.isNicknameOverLimit,
                singleLine = true,
                enabled = enabled,
                keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Sentences, imeAction = ImeAction.Done),
                keyboardActions = KeyboardActions(onDone = { onEvent(CreateGameEvent.Confirm) }),
                modifier = Modifier.fillMaxWidth().focusRequester(focusRequester),
            )

            Text(stringResource(Res.string.create_date_label), style = MaterialTheme.typography.labelLarge)
            val formattedDate = state.date.formatMedium()
            val changeDateDescription = stringResource(Res.string.create_date_change, formattedDate)
            OutlinedButton(
                onClick = { showDatePicker = true },
                enabled = enabled,
                modifier = Modifier.semantics { contentDescription = changeDateDescription },
            ) {
                Text(formattedDate)
            }

            if (state.error == CreateGameError.SaveFailed) {
                Text(
                    stringResource(Res.string.create_error_save_failed),
                    color = MaterialTheme.colorScheme.error,
                    style = MaterialTheme.typography.bodyMedium,
                )
            }
        }
    }

    if (showDatePicker) {
        // No min or max date: past and future Games are both allowed (AC-9).
        val pickerState = rememberDatePickerState(
            initialSelectedDateMillis = state.date.toPickerMillis(),
            yearRange = PICKER_YEARS,
        )
        DatePickerDialog(
            onDismissRequest = { showDatePicker = false },
            confirmButton = {
                TextButton(onClick = {
                    pickerState.selectedDateMillis?.let { onEvent(CreateGameEvent.DateChanged(localDateFromPickerMillis(it))) }
                    showDatePicker = false
                }) { Text(stringResource(Res.string.action_ok)) }
            },
            dismissButton = {
                TextButton(onClick = { showDatePicker = false }) { Text(stringResource(Res.string.action_cancel)) }
            },
        ) {
            DatePicker(state = pickerState)
        }
    }
}

/** Every year a stored ISO date can sort correctly (see `GameEntity.date`); Material's default stops at 2100. */
private val PICKER_YEARS = 1..9999

@Preview
@Composable
private fun CreateGameScreenSavingPreview() = BingleTheme {
    CreateGameScreen(
        CreateGameUiState(date = LocalDate(2026, 12, 12), nickname = "Friday", nicknameLength = 6, isSaving = true),
        onEvent = {},
    )
}

@Preview
@Composable
private fun CreateGameScreenPreview() = BingleTheme {
    CreateGameScreen(CreateGameUiState(date = LocalDate(2026, 12, 12), nickname = "Friday", nicknameLength = 6), onEvent = {})
}

@Preview
@Composable
private fun CreateGameScreenRequiredErrorPreview() = BingleTheme {
    CreateGameScreen(CreateGameUiState(date = LocalDate(2026, 12, 12), error = CreateGameError.NicknameRequired), onEvent = {})
}

@Preview
@Composable
private fun EditGameScreenPreview() = BingleTheme {
    CreateGameScreen(
        CreateGameUiState(date = LocalDate(2026, 12, 5), nickname = "Bingo night", nicknameLength = 11),
        onEvent = {},
        isEditing = true,
    )
}

@Preview
@Composable
private fun CreateGameScreenSaveFailedPreview() = BingleTheme {
    CreateGameScreen(
        CreateGameUiState(date = LocalDate(2026, 12, 12), nickname = "Friday", nicknameLength = 6, error = CreateGameError.SaveFailed),
        onEvent = {},
    )
}
