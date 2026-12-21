package com.beam.bingle.ui.cards.importing

import android.graphics.Bitmap
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import com.beam.bingle.feature.cards.importing.presentation.ImportImage

internal actual fun ImportImage.toImageBitmap(): ImageBitmap {
    val colors = IntArray(width * height) { index ->
        val gray = pixels[index].toInt() and 0xFF
        (0xFF shl 24) or (gray shl 16) or (gray shl 8) or gray
    }
    return Bitmap.createBitmap(colors, width, height, Bitmap.Config.ARGB_8888).asImageBitmap()
}
