package com.beam.bingle.ui.navigation

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.safeContentPadding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.rememberNavController
import bingle.sharedui.generated.resources.Res
import bingle.sharedui.generated.resources.app_name
import kotlinx.serialization.Serializable
import org.jetbrains.compose.resources.stringResource

/** App-level routes. Features expose screens; only this layer navigates between them. */
@Serializable
internal data object Home

@Composable
fun BingleNavHost() {
    val navController = rememberNavController()
    NavHost(navController = navController, startDestination = Home) {
        // Placeholder until spec 001 adds the Home screen.
        composable<Home> { AppPlaceholder() }
    }
}

@Composable
private fun AppPlaceholder() {
    Surface(modifier = Modifier.fillMaxSize()) {
        Box(modifier = Modifier.safeContentPadding(), contentAlignment = Alignment.Center) {
            Text(text = stringResource(Res.string.app_name), style = MaterialTheme.typography.headlineMedium)
        }
    }
}
