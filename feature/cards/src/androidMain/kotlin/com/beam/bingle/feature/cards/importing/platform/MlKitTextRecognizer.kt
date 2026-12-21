package com.beam.bingle.feature.cards.importing.platform

import com.beam.bingle.core.common.DispatcherProvider
import com.beam.bingle.feature.cards.importing.domain.Box
import com.beam.bingle.feature.cards.importing.domain.GrayImage
import com.beam.bingle.feature.cards.importing.domain.TextPiece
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
    private val client = TextRecognition.getClient(TextRecognizerOptions.DEFAULT_OPTIONS)

    override suspend fun read(image: GrayImage): List<TextPiece> {
        val bitmap = withContext(dispatchers.default) { bitmapOf(image) }
        val task = try {
            client.process(InputImage.fromBitmap(bitmap, 0))
        } catch (e: IllegalStateException) {
            bitmap.recycle()
            throw e
        }
        // ML Kit reads the bitmap until the task ends, even when this coroutine is cancelled first.
        task.addOnCompleteListener { bitmap.recycle() }
        val text = suspendCancellableCoroutine { continuation ->
            task.addOnSuccessListener { continuation.resume(it) }
                .addOnFailureListener { continuation.resumeWithException(it) }
        }
        return words(text)
    }

    override fun close() = client.close()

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
