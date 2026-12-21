package com.beam.bingle.feature.cards.importing.platform

import com.beam.bingle.core.common.DispatcherProvider
import com.beam.bingle.feature.cards.importing.domain.Box
import com.beam.bingle.feature.cards.importing.domain.GrayImage
import com.beam.bingle.feature.cards.importing.domain.TextPiece
import com.beam.bingle.feature.cards.importing.domain.UnreadableSourceException
import kotlinx.cinterop.ExperimentalForeignApi
import kotlinx.cinterop.ObjCObjectVar
import kotlinx.cinterop.alloc
import kotlinx.cinterop.memScoped
import kotlinx.cinterop.ptr
import kotlinx.cinterop.useContents
import kotlinx.cinterop.value
import kotlinx.coroutines.withContext
import platform.CoreGraphics.CGImageRelease
import platform.Foundation.NSError
import platform.Foundation.NSMakeRange
import platform.Vision.VNImageRequestHandler
import platform.Vision.VNRecognizeTextRequest
import platform.Vision.VNRecognizedText
import platform.Vision.VNRecognizedTextObservation
import platform.Vision.VNRequestTextRecognitionLevelAccurate

/**
 * Apple's on-device text recognizer, Vision (ADR-0006). Language correction is off: card print is numbers, and correction
 * turns them into words. Each recognized line is split into words, each with its own box.
 */
@OptIn(ExperimentalForeignApi::class)
internal class VisionTextRecognizer(private val dispatchers: DispatcherProvider) : TextRecognizer {
    override suspend fun read(image: GrayImage): List<TextPiece> = withContext(dispatchers.default) {
        val cgImage = cgImage(image)
        try {
            val request = VNRecognizeTextRequest().apply {
                recognitionLevel = VNRequestTextRecognitionLevelAccurate
                usesLanguageCorrection = false
            }
            val handler = VNImageRequestHandler(cGImage = cgImage, options = emptyMap<Any?, Any?>())
            memScoped {
                val error = alloc<ObjCObjectVar<NSError?>>()
                val done = handler.performRequests(listOf(request), error = error.ptr)
                if (!done) throw UnreadableSourceException("Vision could not read the page: ${error.value?.localizedDescription}")
            }
            request.results.orEmpty().filterIsInstance<VNRecognizedTextObservation>().flatMap { line ->
                words(line, image.width.toFloat(), image.height.toFloat())
            }
        } finally {
            CGImageRelease(cgImage)
        }
    }

    private fun words(line: VNRecognizedTextObservation, width: Float, height: Float): List<TextPiece> {
        val text = line.topCandidates(1u).firstOrNull() as? VNRecognizedText ?: return emptyList()
        val string = text.string
        return Regex("\\S+").findAll(string).mapNotNull { word ->
            val range = NSMakeRange(word.range.first.toULong(), (word.range.last - word.range.first + 1).toULong())
            val box = text.boundingBoxForRange(range, error = null) ?: return@mapNotNull null
            // Vision's boxes are 0 to 1, origin bottom left.
            box.boundingBox.useContents {
                TextPiece(
                    text = word.value,
                    box = Box(
                        left = (origin.x * width).toFloat(),
                        top = ((1 - origin.y - size.height) * height).toFloat(),
                        right = ((origin.x + size.width) * width).toFloat(),
                        bottom = ((1 - origin.y) * height).toFloat(),
                    ),
                    confidence = text.confidence,
                )
            }
        }.toList()
    }
}
