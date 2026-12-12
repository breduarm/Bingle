package com.beam.bingle

import androidx.compose.runtime.Composable
import com.beam.bingle.ui.designsystem.BingleTheme
import com.beam.bingle.ui.navigation.BingleNavHost

@Composable
fun BingleApp() {
    BingleTheme {
        BingleNavHost()
    }
}
