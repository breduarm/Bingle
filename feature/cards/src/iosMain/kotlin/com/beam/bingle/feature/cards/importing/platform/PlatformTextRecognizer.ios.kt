package com.beam.bingle.feature.cards.importing.platform

import com.beam.bingle.core.common.DispatcherProvider

internal actual fun platformTextRecognizer(dispatchers: DispatcherProvider): TextRecognizer = VisionTextRecognizer(dispatchers)
