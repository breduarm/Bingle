package com.beam.bingle.ui.cards.importing

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.Image
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.Preview
import androidx.lifecycle.ViewModelStoreOwner
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.LocalViewModelStoreOwner
import bingle.sharedui.generated.resources.Res
import bingle.sharedui.generated.resources.action_cancel
import bingle.sharedui.generated.resources.action_close
import bingle.sharedui.generated.resources.action_discard
import bingle.sharedui.generated.resources.action_keep_reviewing
import bingle.sharedui.generated.resources.action_ok
import bingle.sharedui.generated.resources.action_save_anyway
import bingle.sharedui.generated.resources.action_skip_duplicates
import bingle.sharedui.generated.resources.action_try_again
import bingle.sharedui.generated.resources.card_tag_lucky
import bingle.sharedui.generated.resources.detail_cards_title
import bingle.sharedui.generated.resources.import_cant_read_body
import bingle.sharedui.generated.resources.import_cant_read_title
import bingle.sharedui.generated.resources.import_discard_body
import bingle.sharedui.generated.resources.import_discard_title
import bingle.sharedui.generated.resources.import_duplicates_body
import bingle.sharedui.generated.resources.import_duplicates_title
import bingle.sharedui.generated.resources.import_editor_title
import bingle.sharedui.generated.resources.import_fix_unreadable_body
import bingle.sharedui.generated.resources.import_fix_unreadable_title
import bingle.sharedui.generated.resources.import_no_cards_body
import bingle.sharedui.generated.resources.import_no_cards_title
import bingle.sharedui.generated.resources.import_nothing_to_save
import bingle.sharedui.generated.resources.import_processing_cards_found
import bingle.sharedui.generated.resources.import_processing_page
import bingle.sharedui.generated.resources.import_processing_title
import bingle.sharedui.generated.resources.import_review_title
import bingle.sharedui.generated.resources.import_save_all
import bingle.sharedui.generated.resources.import_save_failed_body
import bingle.sharedui.generated.resources.import_save_failed_title
import bingle.sharedui.generated.resources.import_summary_lucky
import bingle.sharedui.generated.resources.import_summary_regular
import bingle.sharedui.generated.resources.import_summary_to_check
import com.beam.bingle.core.model.BuiltInPattern
import com.beam.bingle.core.model.GameId
import com.beam.bingle.core.model.PatternName
import com.beam.bingle.feature.cards.importing.presentation.ImportCardUi
import com.beam.bingle.feature.cards.importing.presentation.ImportDialog
import com.beam.bingle.feature.cards.importing.presentation.ImportEffect
import com.beam.bingle.feature.cards.importing.presentation.ImportEvent
import com.beam.bingle.feature.cards.importing.presentation.ImportPages
import com.beam.bingle.feature.cards.importing.presentation.ImportSummaryUi
import com.beam.bingle.feature.cards.importing.presentation.ImportUiState
import com.beam.bingle.feature.cards.importing.presentation.ImportViewModel
import com.beam.bingle.feature.cards.presentation.RegularPatternNames
import com.beam.bingle.ui.cards.NameLuckyPatternDialog
import com.beam.bingle.ui.designsystem.BingleAlert
import com.beam.bingle.ui.designsystem.BingleAlertAction
import com.beam.bingle.ui.designsystem.BingleSizes
import com.beam.bingle.ui.designsystem.BingleSpacing
import com.beam.bingle.ui.designsystem.BingleTheme
import com.beam.bingle.ui.designsystem.patternName
import org.jetbrains.compose.resources.pluralStringResource
import org.jetbrains.compose.resources.stringResource
import org.koin.compose.viewmodel.koinViewModel
import org.koin.core.parameter.parametersOf

/** What "Save all" added, for the screen the import started from (spec 006 AC-39). */
internal data class ImportResult(val regular: Int, val lucky: Int, val incomplete: Int)

/** The regular built-ins' names as this app shows them, so a new lucky Pattern can take one (spec 014 AC-12). */
@Composable
internal fun regularPatternNames(): RegularPatternNames =
    RegularPatternNames(BuiltInPattern.entries.map { patternName(PatternName.BuiltIn(it)) })

/**
 * The import's ViewModel, kept by [owner]: the import screen's back stack entry, so the Card editor opened from the
 * review shares its Cards (AC-28). Made with the pages [token] handed over; they are gone if the app was ended meanwhile.
 */
@Composable
internal fun importViewModel(
    gameId: String,
    token: String,
    owner: ViewModelStoreOwner = checkNotNull(LocalViewModelStoreOwner.current) { "no ViewModelStoreOwner" },
): ImportViewModel {
    val names = regularPatternNames()
    return koinViewModel(viewModelStoreOwner = owner, key = "import:$token") {
        parametersOf(GameId(gameId), PendingImports.take(token) ?: ImportPages.Unavailable, names)
    }
}

/** Processing, then the review (spec 006 AC-10 to AC-40). */
@Composable
internal fun ImportRoute(
    gameId: String,
    token: String,
    onOpenCard: (key: Int) -> Unit,
    onClose: () -> Unit,
    onDone: (ImportResult) -> Unit,
) {
    val viewModel = importViewModel(gameId, token)
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val regions = remember(viewModel) { mutableMapOf<Int, ImageBitmap?>() }
    val currentOnClose by rememberUpdatedState(onClose)
    val currentOnDone by rememberUpdatedState(onDone)
    LaunchedEffect(viewModel) {
        viewModel.effects.collect { effect ->
            when (effect) {
                ImportEffect.Close -> currentOnClose()
                is ImportEffect.Done -> currentOnDone(ImportResult(effect.regular, effect.lucky, effect.incomplete))
            }
        }
    }
    ImportScreen(
        state = state,
        onEvent = viewModel::onEvent,
        onOpenCard = onOpenCard,
        // Made once per Card, not each time its row scrolls into view (Edge cases: 36 or more Cards stay smooth).
        regionOf = { key -> regions.getOrPut(key) { viewModel.regionImage(key)?.toImageBitmap() } },
    )
}

/** @param regionOf the part of its page a Card was found in (AC-25a), or null. */
@Composable
internal fun ImportScreen(
    state: ImportUiState,
    onEvent: (ImportEvent) -> Unit,
    onOpenCard: (key: Int) -> Unit,
    regionOf: (key: Int) -> ImageBitmap?,
) {
    // Every way out goes through Leave: processing stops (AC-11), a review with Cards asks first (AC-33).
    BackHandler { onEvent(ImportEvent.Leave) }
    when (state) {
        is ImportUiState.Processing -> ProcessingScreen(state, onCancel = { onEvent(ImportEvent.Cancel) })
        ImportUiState.CantRead -> MessageScreen(
            title = stringResource(Res.string.import_cant_read_title),
            body = stringResource(Res.string.import_cant_read_body),
            onBack = { onEvent(ImportEvent.Leave) },
        )
        ImportUiState.NoCards -> MessageScreen(
            title = stringResource(Res.string.import_no_cards_title),
            body = stringResource(Res.string.import_no_cards_body),
            onBack = { onEvent(ImportEvent.Leave) },
        )
        is ImportUiState.Review -> ReviewScreen(state, onEvent, onOpenCard, regionOf)
    }
}

/** AC-10: progress, Cards found so far, and "Cancel"; changes are announced (AC-46). */
@Composable
private fun ProcessingScreen(state: ImportUiState.Processing, onCancel: () -> Unit) {
    Scaffold { padding ->
        Column(
            Modifier.fillMaxSize().padding(padding).padding(BingleSpacing.large),
            verticalArrangement = Arrangement.spacedBy(BingleSpacing.medium, Alignment.CenterVertically),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Text(
                stringResource(Res.string.import_processing_title),
                style = MaterialTheme.typography.titleLarge,
                textAlign = TextAlign.Center,
                modifier = Modifier.semantics { heading() },
            )
            if (state.pageCount > 0) {
                LinearProgressIndicator(
                    progress = { state.page.toFloat() / state.pageCount },
                    modifier = Modifier.fillMaxWidth(),
                )
            } else {
                LinearProgressIndicator(Modifier.fillMaxWidth())
            }
            Column(
                Modifier.semantics(mergeDescendants = true) { liveRegion = LiveRegionMode.Polite },
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                if (state.pageCount > 1) {
                    Text(stringResource(Res.string.import_processing_page, maxOf(state.page, 1), state.pageCount))
                }
                Text(pluralStringResource(Res.plurals.import_processing_cards_found, state.cardsFound, state.cardsFound))
            }
            OutlinedButton(onClick = onCancel, modifier = Modifier.heightIn(min = BingleSizes.minTouchTarget)) {
                Text(stringResource(Res.string.action_cancel))
            }
        }
    }
}

/** AC-9 and AC-13: what went wrong, and back to the screen with "Add card" to choose again. */
@Composable
private fun MessageScreen(title: String, body: String, onBack: () -> Unit) {
    Scaffold { padding ->
        Column(
            Modifier.fillMaxSize().padding(padding).padding(BingleSpacing.large),
            verticalArrangement = Arrangement.spacedBy(BingleSpacing.medium, Alignment.CenterVertically),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Text(title, style = MaterialTheme.typography.titleLarge, textAlign = TextAlign.Center, modifier = Modifier.semantics { heading() })
            Text(body, style = MaterialTheme.typography.bodyLarge, textAlign = TextAlign.Center)
            Button(onClick = onBack, modifier = Modifier.heightIn(min = BingleSizes.primaryButton)) {
                Text(stringResource(Res.string.action_try_again))
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun ReviewScreen(
    state: ImportUiState.Review,
    onEvent: (ImportEvent) -> Unit,
    onOpenCard: (key: Int) -> Unit,
    regionOf: (key: Int) -> ImageBitmap?,
) {
    val count = state.regular.size + state.lucky.size
    val regularTitle = stringResource(Res.string.detail_cards_title)
    val luckyTitle = stringResource(Res.string.card_tag_lucky)
    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text(stringResource(Res.string.import_review_title)) },
                navigationIcon = {
                    TextButton(onClick = { onEvent(ImportEvent.Leave) }, enabled = !state.isSaving) {
                        Text(stringResource(Res.string.action_close))
                    }
                },
            )
        },
        // UX notes: "Save all" with the count, fixed at the bottom.
        bottomBar = {
            Surface {
                Button(
                    onClick = { onEvent(ImportEvent.SaveAll) },
                    enabled = state.canSaveAll && !state.isSaving,
                    modifier = Modifier.fillMaxWidth().navigationBarsPadding().padding(BingleSpacing.medium)
                        .heightIn(min = BingleSizes.primaryButton),
                ) { Text(stringResource(Res.string.import_save_all, count)) }
            }
        },
    ) { padding ->
        LazyColumn(
            Modifier.fillMaxSize().padding(padding),
            contentPadding = PaddingValues(vertical = BingleSpacing.medium),
            verticalArrangement = Arrangement.spacedBy(BingleSpacing.small),
        ) {
            item(key = "summary") { Summary(state.summary, Modifier.padding(horizontal = BingleSpacing.medium)) }
            // AC-34.
            if (!state.canSaveAll) {
                item(key = "empty") {
                    Text(
                        stringResource(Res.string.import_nothing_to_save),
                        style = MaterialTheme.typography.bodyLarge,
                        modifier = Modifier.padding(horizontal = BingleSpacing.medium),
                    )
                }
            }
            section("regular", regularTitle, state.regular, lucky = false, onEvent, onOpenCard, regionOf)
            section("lucky", luckyTitle, state.lucky, lucky = true, onEvent, onOpenCard, regionOf)
        }
    }
    ReviewDialogs(state, onEvent)
}

private fun androidx.compose.foundation.lazy.LazyListScope.section(
    key: String,
    title: String,
    cards: List<ImportCardUi>,
    lucky: Boolean,
    onEvent: (ImportEvent) -> Unit,
    onOpenCard: (key: Int) -> Unit,
    regionOf: (key: Int) -> ImageBitmap?,
) {
    if (cards.isEmpty()) return
    item(key = "$key-header") {
        Text(
            title,
            style = MaterialTheme.typography.titleMedium,
            modifier = Modifier.padding(horizontal = BingleSpacing.medium).padding(top = BingleSpacing.medium).semantics { heading() },
        )
    }
    items(cards, key = { it.key }) { card ->
        Column {
            ImportCardRow(card, lucky, onEvent, onClick = { onOpenCard(card.key) }, region = remember(card.key) { regionOf(card.key) })
            HorizontalDivider()
        }
    }
}

/** "30 cards, 2 lucky cards, 5 to check" (AC-25). */
@Composable
private fun Summary(summary: ImportSummaryUi, modifier: Modifier) {
    val parts = buildList {
        add(pluralStringResource(Res.plurals.import_summary_regular, summary.regular, summary.regular))
        add(pluralStringResource(Res.plurals.import_summary_lucky, summary.lucky, summary.lucky))
        if (summary.toCheck > 0) add(pluralStringResource(Res.plurals.import_summary_to_check, summary.toCheck, summary.toCheck))
    }
    Text(parts.joinToString(", "), style = MaterialTheme.typography.bodyLarge, modifier = modifier)
}

@Composable
private fun ImportCardRow(
    card: ImportCardUi,
    lucky: Boolean,
    onEvent: (ImportEvent) -> Unit,
    onClick: () -> Unit,
    region: ImageBitmap?,
) {
    val description = importCardDescription(card, lucky)
    val openLabel = stringResource(Res.string.import_editor_title)
    Row(
        Modifier.fillMaxWidth()
            .clickable(role = Role.Button, onClickLabel = openLabel, onClick = onClick)
            .padding(horizontal = BingleSpacing.medium, vertical = BingleSpacing.small),
        horizontalArrangement = Arrangement.spacedBy(BingleSpacing.medium),
    ) {
        Column(
            Modifier.weight(1f).clearAndSetSemantics { contentDescription = description },
            verticalArrangement = Arrangement.spacedBy(BingleSpacing.small),
        ) {
            ImportCardTitle(card, lucky)
            Row(horizontalArrangement = Arrangement.spacedBy(BingleSpacing.small)) {
                ImportCardGrid(card.cells, Modifier.width(BingleSizes.importPreview))
                region?.let {
                    // The source region (AC-25a), to compare with what was read.
                    Image(it, contentDescription = null, contentScale = ContentScale.Fit, modifier = Modifier.size(BingleSizes.importPreview))
                }
            }
            ImportCardFlags(card)
        }
        // The overflow menu holds the moves and "Remove from import" (AC-31, AC-31a, AC-32); also reachable by TalkBack.
        Box { ImportCardMenu(card, lucky, onEvent) }
    }
}

@Composable
private fun ImportCardTitle(card: ImportCardUi, lucky: Boolean) {
    Text(
        importCardName(card, lucky),
        style = MaterialTheme.typography.titleSmall,
        maxLines = 1,
        overflow = TextOverflow.Ellipsis,
    )
    Text(
        importCardPlace(card),
        style = MaterialTheme.typography.bodySmall,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
    )
}

@Composable
private fun ReviewDialogs(state: ImportUiState.Review, onEvent: (ImportEvent) -> Unit) {
    val keepReviewing = BingleAlertAction(stringResource(Res.string.action_keep_reviewing)) { onEvent(ImportEvent.KeepReviewing) }
    when (val dialog = state.dialog) {
        null -> Unit
        // AC-33.
        is ImportDialog.ConfirmDiscard -> BingleAlert(
            title = pluralStringResource(Res.plurals.import_discard_title, dialog.count, dialog.count),
            body = stringResource(Res.string.import_discard_body),
            actions = listOf(
                BingleAlertAction(stringResource(Res.string.action_discard), destructive = true) { onEvent(ImportEvent.Discard) },
                keepReviewing,
            ),
            onDismiss = keepReviewing.onClick,
        )
        // AC-38.
        is ImportDialog.Duplicates -> BingleAlert(
            title = stringResource(Res.string.import_duplicates_title),
            body = pluralStringResource(Res.plurals.import_duplicates_body, dialog.count, dialog.count),
            actions = listOf(
                BingleAlertAction(stringResource(Res.string.action_save_anyway)) { onEvent(ImportEvent.SaveAnyway) },
                BingleAlertAction(stringResource(Res.string.action_skip_duplicates)) { onEvent(ImportEvent.SkipDuplicates) },
                keepReviewing,
            ),
            onDismiss = keepReviewing.onClick,
        )
        // AC-31: cancelling leaves the Card regular.
        is ImportDialog.NameLuckyPattern -> NameLuckyPatternDialog(
            name = dialog.name,
            problem = dialog.problem,
            onNameChange = { onEvent(ImportEvent.PatternNameChanged(it)) },
            onConfirm = { onEvent(ImportEvent.ConfirmPatternName) },
            onDismiss = keepReviewing.onClick,
            dismissLabel = keepReviewing.label,
        )
        // AC-31, Q17.
        is ImportDialog.FixUnreadable -> BingleAlert(
            title = stringResource(Res.string.import_fix_unreadable_title),
            body = pluralStringResource(Res.plurals.import_fix_unreadable_body, dialog.count, dialog.count),
            actions = listOf(BingleAlertAction(stringResource(Res.string.action_ok)) { onEvent(ImportEvent.KeepReviewing) }),
            onDismiss = { onEvent(ImportEvent.KeepReviewing) },
        )
    }
    // AC-40: nothing was saved; the review stays as it was.
    if (state.saveFailed) {
        BingleAlert(
            title = stringResource(Res.string.import_save_failed_title),
            body = stringResource(Res.string.import_save_failed_body),
            actions = listOf(BingleAlertAction(stringResource(Res.string.action_ok)) { onEvent(ImportEvent.ErrorShown) }),
            onDismiss = { onEvent(ImportEvent.ErrorShown) },
        )
    }
}

// Previews. The states are built by hand: the rules that produce them live in the shared ViewModel.

@Preview
@Composable
private fun ProcessingPreview() = BingleTheme {
    ImportScreen(ImportUiState.Processing(page = 3, pageCount = 8, cardsFound = 12), onEvent = {}, onOpenCard = {}, regionOf = { null })
}

@Preview
@Composable
private fun NoCardsPreview() = BingleTheme {
    ImportScreen(ImportUiState.NoCards, onEvent = {}, onOpenCard = {}, regionOf = { null })
}

@Preview
@Composable
private fun ReviewPreview() = BingleTheme {
    ImportScreen(previewReview(), onEvent = {}, onOpenCard = {}, regionOf = { null })
}

@Preview
@Composable
private fun ReviewDuplicatesPreview() = BingleTheme {
    ImportScreen(previewReview().copy(dialog = ImportDialog.Duplicates(2)), onEvent = {}, onOpenCard = {}, regionOf = { null })
}
