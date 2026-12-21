package com.beam.bingle.ui.cards.importing

import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.lifecycle.ViewModelStoreOwner
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.beam.bingle.core.model.GameId
import com.beam.bingle.feature.cards.presentation.CardEditorEffect
import com.beam.bingle.feature.cards.presentation.CardEditorViewModel
import com.beam.bingle.ui.cards.CardEditorScreen
import org.koin.compose.viewmodel.koinViewModel
import org.koin.core.parameter.parametersOf

/**
 * The Card editor on Card [key] of an import (spec 006 AC-28 to AC-30): "Done" changes the review list only.
 *
 * @param importOwner the import screen's back stack entry, which keeps the import's ViewModel and its Cards.
 */
@Composable
internal fun ImportCardEditorRoute(gameId: String, token: String, key: Int, importOwner: ViewModelStoreOwner, onClose: () -> Unit) {
    val import = importViewModel(gameId, token, importOwner)
    val names = regularPatternNames()
    val viewModel: CardEditorViewModel = koinViewModel(key = "importCardEditor:$token:$key") {
        parametersOf(GameId(gameId), import.session, key, names)
    }
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val region = remember(key) { import.regionImage(key)?.toImageBitmap() }
    val currentOnClose by rememberUpdatedState(onClose)
    LaunchedEffect(viewModel) {
        viewModel.effects.collect { effect ->
            when (effect) {
                CardEditorEffect.Close -> currentOnClose()
            }
        }
    }
    CardEditorScreen(state = state, onEvent = viewModel::onEvent, region = region)
}
