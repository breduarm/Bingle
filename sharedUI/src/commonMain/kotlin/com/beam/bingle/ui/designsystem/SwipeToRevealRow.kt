package com.beam.bingle.ui.designsystem

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.AnchoredDraggableState
import androidx.compose.foundation.gestures.DraggableAnchors
import androidx.compose.foundation.gestures.Orientation
import androidx.compose.foundation.gestures.anchoredDraggable
import androidx.compose.foundation.gestures.animateTo
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.width
import androidx.compose.material3.Icon
import androidx.compose.material3.ListItem
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.semantics.CustomAccessibilityAction
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.customActions
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.LayoutDirection
import bingle.sharedui.generated.resources.Res
import bingle.sharedui.generated.resources.action_delete
import bingle.sharedui.generated.resources.ic_delete
import kotlin.math.roundToInt
import org.jetbrains.compose.resources.painterResource
import org.jetbrains.compose.resources.stringResource

private enum class RevealValue { Closed, Open }

/**
 * A list row that a swipe toward the start slides open to reveal a "Delete" button at its end (spec 009 AC-3).
 * The swipe stops at the button: it never deletes by itself, however far or fast it goes. Tapping the button calls
 * [onDelete] at once (AC-5b).
 *
 * The screen holds which row is open, so at most one is (AC-4): [isOpen] drives the row, and [onOpenChange] reports
 * a swipe. While open, a tap on [content] closes the row instead of calling [onClick]; so does a tap on another row while one is open. Layout direction is followed,
 * so in a right-to-left layout the swipe and the button flip sides. A screen reader gets "Delete" as a custom action.
 */
@Composable
internal fun SwipeToRevealRow(
    isOpen: Boolean,
    onOpenChange: (Boolean) -> Unit,
    onClick: () -> Unit,
    onDelete: () -> Unit,
    modifier: Modifier = Modifier,
    content: @Composable () -> Unit,
) {
    val buttonWidthPx = with(LocalDensity.current) { BingleSizes.swipeActionWidth.toPx() }
    val isRtl = LocalLayoutDirection.current == LayoutDirection.Rtl
    val state = remember(buttonWidthPx) {
        AnchoredDraggableState(
            initialValue = if (isOpen) RevealValue.Open else RevealValue.Closed,
            // Logical offsets: negative moves the content toward the start. `Modifier.offset` mirrors it in RTL.
            anchors = DraggableAnchors {
                RevealValue.Closed at 0f
                RevealValue.Open at -buttonWidthPx
            },
        )
    }
    // The screen decides: follow it (another row opened, the list scrolled, or a tap closed this one).
    LaunchedEffect(state, isOpen) {
        val target = if (isOpen) RevealValue.Open else RevealValue.Closed
        if (state.settledValue != target) state.animateTo(target)
    }
    // A swipe that settles is reported, so the screen can close any other open row.
    val currentOnOpenChange by rememberUpdatedState(onOpenChange)
    LaunchedEffect(state) {
        snapshotFlow { state.settledValue }.collect { currentOnOpenChange(it == RevealValue.Open) }
    }
    val deleteLabel = stringResource(Res.string.action_delete)
    // Any state but fully closed counts as showing: mid-drag or settling too, so a tap then never opens the Game (AC-4).
    val isShowing = isOpen || state.currentValue != RevealValue.Closed || state.offset != 0f
    Box(modifier.fillMaxWidth()) {
        // Behind the content; uncovered as the content slides. A screen reader uses the custom action instead.
        Box(Modifier.matchParentSize(), contentAlignment = Alignment.CenterEnd) {
            Column(
                Modifier
                    .width(BingleSizes.swipeActionWidth)
                    .fillMaxHeight()
                    .background(MaterialTheme.colorScheme.error)
                    .clickable(role = Role.Button, onClick = onDelete)
                    .clearAndSetSemantics {},
                verticalArrangement = Arrangement.Center,
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                Icon(painterResource(Res.drawable.ic_delete), contentDescription = null, tint = MaterialTheme.colorScheme.onError)
                Text(deleteLabel, color = MaterialTheme.colorScheme.onError, style = MaterialTheme.typography.labelLarge, maxLines = 1)
            }
        }
        Box(
            Modifier
                .offset { IntOffset(state.requireOffset().roundToInt(), 0) }
                // A drag's delta is physical: flip it in RTL so "toward the start" is always negative. Explicit on
                // purpose, so the direction doesn't depend on which overload reverses for RTL by default.
                .anchoredDraggable(state = state, reverseDirection = isRtl, orientation = Orientation.Horizontal)
                .background(MaterialTheme.colorScheme.surface)
                .clickable(role = Role.Button) { if (isShowing) onOpenChange(false) else onClick() }
                // On the node TalkBack focuses (the clickable merges the row), so "Delete" is in its actions.
                .semantics { customActions = listOf(CustomAccessibilityAction(deleteLabel) { onDelete(); true }) },
        ) {
            content()
        }
    }
}

@Preview
@Composable
private fun SwipeToRevealRowOpenPreview() = BingleTheme {
    SwipeToRevealRow(isOpen = true, onOpenChange = {}, onClick = {}, onDelete = {}) {
        ListItem(headlineContent = { Text("Friday at St. Mary's") }, supportingContent = { Text("Dec 12, 2026") })
    }
}

/** Spec 009: in a right-to-left layout the button sits on the left and the row slides right. */
@Preview
@Composable
private fun SwipeToRevealRowOpenRtlPreview() = BingleTheme {
    CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl) {
        SwipeToRevealRow(isOpen = true, onOpenChange = {}, onClick = {}, onDelete = {}) {
            ListItem(headlineContent = { Text("Friday at St. Mary's") }, supportingContent = { Text("Dec 12, 2026") })
        }
    }
}
