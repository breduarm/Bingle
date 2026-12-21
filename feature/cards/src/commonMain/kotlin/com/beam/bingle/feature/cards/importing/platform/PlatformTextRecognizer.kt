package com.beam.bingle.feature.cards.importing.platform

import com.beam.bingle.core.common.DispatcherProvider

/** The platform's recognizer (ADR-0006): ML Kit on Android, Vision on iOS. One for the app's life. */
internal expect fun platformTextRecognizer(dispatchers: DispatcherProvider): TextRecognizer
