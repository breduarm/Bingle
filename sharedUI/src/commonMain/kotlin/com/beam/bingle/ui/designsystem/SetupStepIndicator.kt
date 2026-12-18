package com.beam.bingle.ui.designsystem

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import bingle.sharedui.generated.resources.Res
import bingle.sharedui.generated.resources.setup_step_cards
import bingle.sharedui.generated.resources.setup_step_description
import bingle.sharedui.generated.resources.setup_step_game
import bingle.sharedui.generated.resources.setup_step_lucky
import bingle.sharedui.generated.resources.setup_step_patterns
import bingle.sharedui.generated.resources.setup_step_progress
import org.jetbrains.compose.resources.StringResource
import org.jetbrains.compose.resources.stringResource

/** The four steps of a new Game's setup (spec 012, spec 014 AC-1), in order. */
enum class SetupStepUi(val number: Int, internal val title: StringResource) {
    Game(1, Res.string.setup_step_game),
    Cards(2, Res.string.setup_step_cards),
    LuckyCards(3, Res.string.setup_step_lucky),
    Patterns(4, Res.string.setup_step_patterns),
}

/**
 * "Step 2 of 4 · Cards" with a bar per step; the steps up to this one are filled (spec 012 AC-5). TalkBack reads it as
 * one heading: "Step 2 of 4, Cards".
 */
@Composable
fun SetupStepIndicator(step: SetupStepUi, modifier: Modifier = Modifier) {
    val total = SetupStepUi.entries.size
    val title = stringResource(step.title)
    val description = stringResource(Res.string.setup_step_description, step.number, total, title)
    Column(
        modifier.fillMaxWidth().clearAndSetSemantics {
            heading()
            contentDescription = description
        },
        verticalArrangement = Arrangement.spacedBy(BingleSpacing.small),
    ) {
        Row(horizontalArrangement = Arrangement.spacedBy(BingleSpacing.small)) {
            SetupStepUi.entries.forEach { each ->
                // Filled up to and including this step: done steps and the current one, apart from those still to do.
                val color = if (each.number <= step.number) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.surfaceVariant
                Box(Modifier.weight(1f).height(BAR_HEIGHT).background(color, RoundedCornerShape(BAR_HEIGHT)))
            }
        }
        Text(
            stringResource(Res.string.setup_step_progress, step.number, total),
            style = MaterialTheme.typography.labelLarge,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        Text(title, style = MaterialTheme.typography.titleLarge)
    }
}

private val BAR_HEIGHT = 6.dp

@Preview
@Composable
private fun SetupStepIndicatorPreview() = BingleTheme {
    Column(verticalArrangement = Arrangement.spacedBy(BingleSpacing.large)) {
        SetupStepUi.entries.forEach { SetupStepIndicator(it) }
    }
}
