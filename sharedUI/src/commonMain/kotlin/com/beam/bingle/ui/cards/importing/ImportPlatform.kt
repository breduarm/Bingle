package com.beam.bingle.ui.cards.importing

import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.ImageBitmap
import com.beam.bingle.feature.cards.importing.presentation.ImportImage
import com.beam.bingle.feature.cards.importing.presentation.ImportPages

/** Where an import's pages come from (spec 006 AC-1, AC-4 to AC-6). */
internal enum class ImportSourceKind { CAMERA, PHOTOS, PDF }

/**
 * Starts an import from a source: the platform's photo or PDF picker hands its pages to [onPages] (AC-5, AC-6), and
 * "Camera" asks for the camera permission, then calls [onCamera] (AC-4), or explains how to allow it (AC-8).
 * A picker closed without a choice does nothing.
 */
@Composable
internal expect fun rememberImportLauncher(onPages: (ImportPages) -> Unit, onCamera: () -> Unit): (ImportSourceKind) -> Unit

/** The platform camera for an import (AC-4): pages taken in order, held in memory only (AC-41). */
@Composable
internal expect fun ImportCameraScreen(onDone: (ImportPages) -> Unit, onClose: () -> Unit)

/** A gray region of a page, to show beside its Card (AC-25a). */
internal expect fun ImportImage.toImageBitmap(): ImageBitmap
