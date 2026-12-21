package com.beam.bingle.ui.cards

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.tooling.preview.Preview
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import bingle.sharedui.generated.resources.Res
import bingle.sharedui.generated.resources.action_add_card
import bingle.sharedui.generated.resources.action_add_lucky_card
import bingle.sharedui.generated.resources.action_back
import bingle.sharedui.generated.resources.action_next
import bingle.sharedui.generated.resources.action_skip_for_now
import bingle.sharedui.generated.resources.setup_cards_body
import bingle.sharedui.generated.resources.setup_cards_title
import bingle.sharedui.generated.resources.setup_lucky_body
import bingle.sharedui.generated.resources.setup_lucky_title
import com.beam.bingle.core.model.CardKind
import com.beam.bingle.core.model.GameId
import com.beam.bingle.feature.cards.presentation.CardListUiState
import com.beam.bingle.feature.cards.presentation.CardListViewModel
import com.beam.bingle.feature.cards.presentation.CardRow
import com.beam.bingle.ui.cards.importing.AddCardMenu
import com.beam.bingle.ui.cards.importing.ImportResult
import com.beam.bingle.ui.cards.importing.ImportResultEffect
import com.beam.bingle.ui.cards.importing.ImportSourceKind
import com.beam.bingle.ui.designsystem.BingleSizes
import com.beam.bingle.ui.designsystem.BingleSpacing
import com.beam.bingle.ui.designsystem.BingleTheme
import com.beam.bingle.ui.designsystem.SetupStepIndicator
import com.beam.bingle.ui.designsystem.SetupStepUi
import org.jetbrains.compose.resources.stringResource
import org.koin.compose.viewmodel.koinViewModel
import org.koin.core.parameter.parametersOf

/**
 * Setup step 2 (spec 012 AC-6 to AC-8): the Game's Cards, as in Game detail, with "Next" or "Skip for now".
 * "Add card" also imports (spec 006 AC-1), and what an import added is said here (AC-39).
 */
@Composable
internal fun SetupCardsRoute(
    gameId: String,
    onAddCard: () -> Unit,
    onImport: (ImportSourceKind) -> Unit,
    onOpenCard: (cardId: String) -> Unit,
    onNext: () -> Unit,
    onBack: () -> Unit,
    importResult: ImportResult?,
    onImportResultShown: () -> Unit,
    viewModel: CardListViewModel = koinViewModel(key = "cards:$gameId") { parametersOf(GameId(gameId)) },
) {
    val cards by viewModel.uiState.collectAsStateWithLifecycle()
    SetupCardsScreen(cards, onAddCard, onOpenCard, onNext, onBack, onImport = onImport, importResult = importResult, onImportResultShown = onImportResultShown)
}

/** Setup step 3 (spec 014 AC-3 to AC-5): the Game's lucky Cards, with "Next" or "Skip for now". */
@Composable
internal fun SetupLuckyCardsRoute(
    gameId: String,
    onAddCard: () -> Unit,
    onImport: (ImportSourceKind) -> Unit,
    onOpenCard: (cardId: String) -> Unit,
    onNext: () -> Unit,
    onBack: () -> Unit,
    importResult: ImportResult?,
    onImportResultShown: () -> Unit,
    viewModel: CardListViewModel = koinViewModel(key = "luckyCards:$gameId") { parametersOf(GameId(gameId), CardKind.LUCKY_NUMBERS) },
) {
    val cards by viewModel.uiState.collectAsStateWithLifecycle()
    SetupCardsScreen(
        cards, onAddCard, onOpenCard, onNext, onBack,
        lucky = true, onImport = onImport, importResult = importResult, onImportResultShown = onImportResultShown,
    )
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun SetupCardsScreen(
    cards: CardListUiState,
    onAddCard: () -> Unit,
    onOpenCard: (cardId: String) -> Unit,
    onNext: () -> Unit,
    onBack: () -> Unit,
    lucky: Boolean = false,
    onImport: (ImportSourceKind) -> Unit = {},
    importResult: ImportResult? = null,
    onImportResultShown: () -> Unit = {},
) {
    val snackbarHostState = remember { SnackbarHostState() }
    ImportResultEffect(importResult, snackbarHostState, onImportResultShown)
    Scaffold(
        snackbarHost = { SnackbarHost(snackbarHostState) },
        topBar = {
            TopAppBar(
                title = {},
                // Back reopens step 1 (AC-9); the system back does the same.
                navigationIcon = { TextButton(onClick = onBack) { Text(stringResource(Res.string.action_back)) } },
            )
        },
        // "Add card" is the step's main action (UX notes), as on Game detail: by hand or imported (spec 006 AC-1).
        floatingActionButton = {
            AddCardMenu(
                label = stringResource(if (lucky) Res.string.action_add_lucky_card else Res.string.action_add_card),
                onManual = onAddCard,
                onImport = onImport,
                fab = true,
            )
        },
        bottomBar = {
            Surface {
                val modifier = Modifier.fillMaxWidth().navigationBarsPadding().padding(BingleSpacing.medium).heightIn(min = BingleSizes.primaryButton)
                // AC-7, AC-8: always possible to go on; only with no Card does it say the Cards can come later.
                if (cards is CardListUiState.Empty) {
                    OutlinedButton(onClick = onNext, modifier = modifier) { Text(stringResource(Res.string.action_skip_for_now)) }
                } else {
                    Button(onClick = onNext, modifier = modifier) { Text(stringResource(Res.string.action_next)) }
                }
            }
        },
    ) { padding ->
        LazyColumn(
            Modifier.fillMaxSize().padding(padding),
            contentPadding = PaddingValues(top = BingleSpacing.small, bottom = BingleSpacing.fabClearance),
        ) {
            item(key = "step") {
                Column(
                    Modifier.padding(horizontal = BingleSpacing.medium).padding(bottom = BingleSpacing.medium),
                    verticalArrangement = Arrangement.spacedBy(BingleSpacing.small),
                ) {
                    SetupStepIndicator(if (lucky) SetupStepUi.LuckyCards else SetupStepUi.Cards)
                    Text(
                        stringResource(if (lucky) Res.string.setup_lucky_title else Res.string.setup_cards_title),
                        style = MaterialTheme.typography.titleMedium,
                    )
                    Text(
                        stringResource(if (lucky) Res.string.setup_lucky_body else Res.string.setup_cards_body),
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }
            cardListSection(cards, onOpenCard, lucky = lucky)
        }
    }
}

@Preview
@Composable
private fun SetupCardsEmptyPreview() = BingleTheme {
    SetupCardsScreen(CardListUiState.Empty, onAddCard = {}, onOpenCard = {}, onNext = {}, onBack = {})
}

@Preview
@Composable
private fun SetupCardsLoadingPreview() = BingleTheme {
    SetupCardsScreen(CardListUiState.Loading, onAddCard = {}, onOpenCard = {}, onNext = {}, onBack = {})
}

@Preview
@Composable
private fun SetupCardsErrorPreview() = BingleTheme {
    SetupCardsScreen(CardListUiState.Error, onAddCard = {}, onOpenCard = {}, onNext = {}, onBack = {})
}

@Preview
@Composable
private fun SetupCardsPreview() = BingleTheme {
    SetupCardsScreen(
        CardListUiState.Content(
            listOf(
                CardRow("a", label = null, number = 1, isDraft = false, isLuckyNumbers = false),
                CardRow("b", label = null, number = 2, isDraft = true, isLuckyNumbers = false),
            ),
        ),
        onAddCard = {}, onOpenCard = {}, onNext = {}, onBack = {},
    )
}

@Preview
@Composable
private fun SetupLuckyCardsEmptyPreview() = BingleTheme {
    SetupCardsScreen(CardListUiState.Empty, onAddCard = {}, onOpenCard = {}, onNext = {}, onBack = {}, lucky = true)
}

@Preview
@Composable
private fun SetupLuckyCardsPreview() = BingleTheme {
    SetupCardsScreen(
        CardListUiState.Content(
            listOf(
                CardRow("a", label = null, number = 1, isDraft = false, isLuckyNumbers = true, shape = setOf(2, 7, 10, 11, 13, 14, 17, 22)),
                CardRow("b", label = "Gold 7", number = 2, isDraft = true, isLuckyNumbers = true, shape = setOf(0, 6, 18, 24)),
            ),
        ),
        onAddCard = {}, onOpenCard = {}, onNext = {}, onBack = {}, lucky = true,
    )
}
