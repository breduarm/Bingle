package com.beam.bingle.ui.patterns

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExtendedFloatingActionButton
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.ListItem
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.tooling.preview.Preview
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import bingle.sharedui.generated.resources.Res
import bingle.sharedui.generated.resources.action_new_lucky_pattern
import bingle.sharedui.generated.resources.card_tag_lucky
import bingle.sharedui.generated.resources.pattern_cell_count
import bingle.sharedui.generated.resources.patterns_empty_body
import bingle.sharedui.generated.resources.patterns_empty_title
import bingle.sharedui.generated.resources.patterns_error
import bingle.sharedui.generated.resources.patterns_new
import bingle.sharedui.generated.resources.patterns_section_builtin
import bingle.sharedui.generated.resources.patterns_section_custom
import bingle.sharedui.generated.resources.patterns_tag_builtin
import bingle.sharedui.generated.resources.patterns_title
import bingle.sharedui.generated.resources.picker_preview_description
import com.beam.bingle.core.model.BuiltInPattern
import com.beam.bingle.core.model.PatternName
import com.beam.bingle.feature.patterns.presentation.PatternLibraryUiState
import com.beam.bingle.feature.patterns.presentation.PatternLibraryViewModel
import com.beam.bingle.feature.patterns.presentation.PatternRowUi
import com.beam.bingle.ui.designsystem.BingleSizes
import com.beam.bingle.ui.designsystem.BingleSpacing
import com.beam.bingle.ui.designsystem.BingleTag
import com.beam.bingle.ui.designsystem.BingleTheme
import com.beam.bingle.ui.designsystem.CenteredMessage
import com.beam.bingle.ui.designsystem.PatternPreview
import com.beam.bingle.ui.designsystem.patternName
import org.jetbrains.compose.resources.pluralStringResource
import org.jetbrains.compose.resources.stringResource
import org.koin.compose.viewmodel.koinViewModel

@Composable
fun PatternLibraryRoute(
    onNewPattern: () -> Unit,
    onOpenPattern: (patternId: String) -> Unit,
    onNewLuckyPattern: () -> Unit,
    viewModel: PatternLibraryViewModel = koinViewModel(),
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    PatternLibraryScreen(state, onNewPattern, onOpenPattern, onNewLuckyPattern)
}

/**
 * Built-ins first, then the user's own by name, or an empty state (spec 005 AC-3 to AC-7). Then the "Lucky numbers"
 * section: the lucky built-ins, the user's lucky Patterns and "New lucky pattern" (spec 014 AC-30).
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun PatternLibraryScreen(
    state: PatternLibraryUiState,
    onNewPattern: () -> Unit,
    onOpenPattern: (patternId: String) -> Unit,
    onNewLuckyPattern: () -> Unit = {},
) {
    Scaffold(
        topBar = { TopAppBar(title = { Text(stringResource(Res.string.patterns_title)) }) },
        // Always offered once the screen has settled, after a read error too (AC-5).
        floatingActionButton = {
            if (state !is PatternLibraryUiState.Loading) {
                ExtendedFloatingActionButton(onClick = onNewPattern) { Text(stringResource(Res.string.patterns_new)) }
            }
        },
    ) { padding ->
        val modifier = Modifier.fillMaxSize().padding(padding)
        when (state) {
            PatternLibraryUiState.Loading -> Box(modifier) // Local reads are near-instant: no spinner to flash.
            PatternLibraryUiState.Error -> CenteredMessage(stringResource(Res.string.patterns_error), modifier)
            is PatternLibraryUiState.Content -> LazyColumn(modifier, contentPadding = PaddingValues(bottom = BingleSpacing.fabClearance)) {
                item(key = "header:builtin") { SectionHeader(stringResource(Res.string.patterns_section_builtin)) }
                items(state.builtIns, key = { "builtin:${it.id}" }) { row -> PatternRow(row, onClick = null) }
                item(key = "header:custom") { SectionHeader(stringResource(Res.string.patterns_section_custom)) }
                if (state.custom.isEmpty()) {
                    item(key = "empty") { EmptyCustom() }
                } else {
                    items(state.custom, key = { "custom:${it.id}" }) { row -> PatternRow(row, onClick = { onOpenPattern(row.id) }) }
                }
                item(key = "header:lucky") { SectionHeader(stringResource(Res.string.card_tag_lucky)) }
                items(state.luckyBuiltIns, key = { "luckyBuiltin:${it.id}" }) { row -> PatternRow(row, onClick = null) }
                items(state.lucky, key = { "lucky:${it.id}" }) { row -> PatternRow(row, onClick = { onOpenPattern(row.id) }) }
                item(key = "newLucky") {
                    OutlinedButton(
                        onClick = onNewLuckyPattern,
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = BingleSpacing.medium, vertical = BingleSpacing.small)
                            .heightIn(min = BingleSizes.minTouchTarget),
                    ) { Text(stringResource(Res.string.action_new_lucky_pattern)) }
                }
            }
        }
    }
}

@Composable
private fun SectionHeader(text: String) {
    Text(
        text,
        style = MaterialTheme.typography.titleSmall,
        color = MaterialTheme.colorScheme.primary,
        modifier = Modifier
            .padding(start = BingleSpacing.medium, end = BingleSpacing.medium, top = BingleSpacing.large, bottom = BingleSpacing.small)
            .semantics { heading() },
    )
}

/** A built-in has no [onClick]: it can't be edited or deleted (AC-6). */
@Composable
private fun PatternRow(row: PatternRowUi, onClick: (() -> Unit)?) {
    val name = patternName(row.name)
    ListItem(
        leadingContent = { PatternPreview(row.cells.toSet(), stringResource(Res.string.picker_preview_description, name)) },
        headlineContent = { Text(name) }, // wraps: a long name is never cut short (spec 011 AC-16a)
        supportingContent = { Text(pluralStringResource(Res.plurals.pattern_cell_count, row.cellCount, row.cellCount)) },
        trailingContent = if (row.isBuiltIn) {
            { BingleTag(stringResource(Res.string.patterns_tag_builtin)) }
        } else {
            null
        },
        modifier = if (onClick != null) Modifier.clickable(role = Role.Button, onClick = onClick) else Modifier,
    )
    HorizontalDivider()
}

/** Explains what a custom Pattern is for (AC-4); the "New pattern" button stays below it. */
@Composable
private fun EmptyCustom() {
    Column(
        Modifier.fillMaxWidth().padding(BingleSpacing.large),
        verticalArrangement = Arrangement.spacedBy(BingleSpacing.small),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Text(stringResource(Res.string.patterns_empty_title), style = MaterialTheme.typography.titleMedium, textAlign = TextAlign.Center)
        Text(stringResource(Res.string.patterns_empty_body), style = MaterialTheme.typography.bodyMedium, textAlign = TextAlign.Center)
    }
}

// Previews. The states are built by hand: the rules that produce them live in the ViewModel.

private val previewBuiltIns = listOf(
    PatternRowUi("single_line", PatternName.BuiltIn(BuiltInPattern.SINGLE_LINE), listOf(0, 1, 2, 3, 4), 5, isBuiltIn = true),
    PatternRowUi("four_corners", PatternName.BuiltIn(BuiltInPattern.FOUR_CORNERS), listOf(0, 4, 20, 24), 4, isBuiltIn = true),
    PatternRowUi("x", PatternName.BuiltIn(BuiltInPattern.X), listOf(0, 4, 6, 8, 12, 16, 18, 20, 24), 9, isBuiltIn = true),
    PatternRowUi("blackout", PatternName.BuiltIn(BuiltInPattern.BLACKOUT), (0 until 25).toList(), 25, isBuiltIn = true),
)

@Preview
@Composable
private fun PatternLibraryContentPreview() = BingleTheme {
    PatternLibraryScreen(
        PatternLibraryUiState.Content(
            previewBuiltIns,
            listOf(
                PatternRowUi("t", PatternName.Custom("Letter T"), listOf(0, 1, 2, 3, 4, 7, 12, 17, 22), 9, isBuiltIn = false),
                PatternRowUi("p", PatternName.Custom("Postage stamp, top left and a long name"), listOf(0, 1, 5, 6), 4, isBuiltIn = false),
            ),
            luckyBuiltIns = listOf(
                PatternRowUi("lucky_plus", PatternName.Custom("+"), listOf(2, 7, 10, 11, 13, 14, 17, 22), 8, isBuiltIn = true, isLucky = true),
            ),
            lucky = listOf(
                PatternRowUi("l", PatternName.Custom("Corners and center"), listOf(0, 4, 12, 20, 24), 5, isBuiltIn = false, isLucky = true),
            ),
        ),
        onNewPattern = {},
        onOpenPattern = {},
    )
}

@Preview
@Composable
private fun PatternLibraryEmptyPreview() = BingleTheme {
    PatternLibraryScreen(PatternLibraryUiState.Content(previewBuiltIns, emptyList()), onNewPattern = {}, onOpenPattern = {})
}

@Preview
@Composable
private fun PatternLibraryErrorPreview() = BingleTheme {
    PatternLibraryScreen(PatternLibraryUiState.Error, onNewPattern = {}, onOpenPattern = {})
}
