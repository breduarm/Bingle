package com.beam.bingle.ui.settings

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.ListItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.tooling.preview.Preview
import bingle.sharedui.generated.resources.Res
import bingle.sharedui.generated.resources.settings_patterns
import bingle.sharedui.generated.resources.settings_patterns_body
import bingle.sharedui.generated.resources.settings_title
import com.beam.bingle.ui.designsystem.BingleTheme
import org.jetbrains.compose.resources.stringResource

/** Settings (spec 005 AC-2): one "Patterns" entry for now. UI only, with no ViewModel. Back returns to Home. */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SettingsScreen(onOpenPatterns: () -> Unit) {
    Scaffold(topBar = { TopAppBar(title = { Text(stringResource(Res.string.settings_title)) }) }) { padding ->
        Column(Modifier.fillMaxSize().padding(padding)) {
            ListItem(
                headlineContent = { Text(stringResource(Res.string.settings_patterns)) },
                supportingContent = { Text(stringResource(Res.string.settings_patterns_body)) },
                modifier = Modifier.clickable(role = Role.Button, onClick = onOpenPatterns),
            )
            HorizontalDivider()
        }
    }
}

@Preview
@Composable
private fun SettingsPreview() = BingleTheme { SettingsScreen(onOpenPatterns = {}) }
