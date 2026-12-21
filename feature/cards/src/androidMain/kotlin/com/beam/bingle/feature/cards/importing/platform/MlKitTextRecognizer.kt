package com.beam.bingle.feature.cards.importing.platform

import com.beam.bingle.core.common.DispatcherProvider
import com.beam.bingle.feature.cards.importing.domain.Box
import com.beam.bingle.feature.cards.importing.domain.GrayImage
import com.beam.bingle.feature.cards.importing.domain.TextPiece
import com.beam.bingle.feature.cards.importing.domain.UnreadableSourceException
import com.google.mlkit.vision.common.InputImage
import com.google.mlkit.vision.text.Text
import com.google.mlkit.vision.text.TextRecognition
import com.google.mlkit.vision.text.latin.TextRecognizerOptions
import kotlinx.coroutines.suspendCancellableCoroutine
import kotlinx.coroutines.withContext
import kotlin.coroutines.resume
import kotlin.coroutines.resumeWithException

/**
 * Google's on-device text recognizer, ML Kit, with the Latin model bundled in the app so it works offline from the first
 * launch (ADR-0006). ML Kit already gives one element per word. Hold one for the app's life, or [close] it when done.
 */
internal class MlKitTextRecognizer(private val dispatchers: DispatcherProvider) : TextRecognizer, AutoCloseable {
    // Made on first read, so building the app graph loads no model.
    private val lazyClient = lazy { TextRecognition.getClient(TextRecognizerOptions.DEFAULT_OPTIONS) }
    private val client by lazyClient

    override suspend fun read(image: GrayImage): List<TextPiece> {
        val bitmap = withContext(dispatchers.default) { bitmapOf(image) }
        val task = try {
            client.process(InputImage.fromBitmap(bitmap, 0))
        } catch (e: IllegalStateException) {
            // The client was closed: map it at the boundary (docs/standards/kotlin.md).
            bitmap.recycle()
            throw UnreadableSourceException("ML Kit is closed", e)
        }
        // ML Kit reads the bitmap until the task ends, even when this coroutine is cancelled first.
        task.addOnCompleteListener { bitmap.recycle() }
        val text = suspendCancellableCoroutine { continuation ->
            task.addOnSuccessListener { continuation.resume(it) }
                .addOnFailureListener { continuation.resumeWithException(UnreadableSourceException("ML Kit could not read the page", it)) }
        }
        return words(text)
    }

    override fun close() {
        if (lazyClient.isInitialized()) client.close()
    }

    private fun words(text: Text): List<TextPiece> = text.textBlocks.flatMap { block ->
        block.lines.flatMap { line ->
            line.elements.mapNotNull { element ->
                val box = element.boundingBox ?: return@mapNotNull null
                TextPiece(
                    text = element.text,
                    box = Box(box.left.toFloat(), box.top.toFloat(), box.right.toFloat(), box.bottom.toFloat()),
                    confidence = element.confidence,
                )
            }
        }
    }
}
