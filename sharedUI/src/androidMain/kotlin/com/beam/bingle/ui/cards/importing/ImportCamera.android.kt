package com.beam.bingle.ui.cards.importing

import android.graphics.Bitmap
import android.graphics.Matrix
import android.util.Size
import androidx.activity.compose.BackHandler
import androidx.camera.core.CameraSelector
import androidx.camera.core.ImageCapture
import androidx.camera.core.ImageCaptureException
import androidx.camera.core.ImageProxy
import androidx.camera.core.Preview
import androidx.camera.core.resolutionselector.AspectRatioStrategy
import androidx.camera.core.resolutionselector.ResolutionSelector
import androidx.camera.core.resolutionselector.ResolutionStrategy
import androidx.camera.lifecycle.ProcessCameraProvider
import androidx.camera.view.PreviewView
import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.viewinterop.AndroidView
import androidx.core.content.ContextCompat
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.viewmodel.compose.viewModel
import bingle.sharedui.generated.resources.Res
import bingle.sharedui.generated.resources.action_close
import bingle.sharedui.generated.resources.action_done
import bingle.sharedui.generated.resources.import_camera_add_page
import bingle.sharedui.generated.resources.import_camera_error
import bingle.sharedui.generated.resources.import_camera_pages
import bingle.sharedui.generated.resources.import_camera_photo_description
import bingle.sharedui.generated.resources.import_camera_retake
import bingle.sharedui.generated.resources.import_camera_take
import bingle.sharedui.generated.resources.import_camera_title
import bingle.sharedui.generated.resources.import_camera_unavailable
import com.beam.bingle.feature.cards.importing.platform.AndroidImportPages
import com.beam.bingle.feature.cards.importing.presentation.ImportPages
import com.beam.bingle.ui.designsystem.BingleSizes
import com.beam.bingle.ui.designsystem.BingleSpacing
import java.util.concurrent.Executors
import kotlin.math.max
import org.jetbrains.compose.resources.pluralStringResource
import org.jetbrains.compose.resources.stringResource

/** A camera page's long side: about what the reader uses (plan R4), so each page held costs little memory. */
private const val PAGE_LONG_SIDE = 2400

/** The pages taken so far and the one awaiting "Add another page" or "Done"; kept across rotation, never written out. */
internal class CameraPages : ViewModel() {
    val taken = mutableStateListOf<Bitmap>()
    var pending by mutableStateOf<Bitmap?>(null)
    var isTaking by mutableStateOf(false)
    var failed by mutableStateOf(false)

    /** The camera couldn't be opened: none on this device, or CameraX failed to start. */
    var unavailable by mutableStateOf(false)
}

/**
 * CameraX, back camera (AC-4): take a photo, then "Retake", "Add another page" or "Done". The photos are held in memory
 * only and never added to the gallery (AC-41); "Done" hands every page, in the order taken, to the import.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal actual fun ImportCameraScreen(onDone: (ImportPages) -> Unit, onClose: () -> Unit) {
    val pages: CameraPages = viewModel { CameraPages() }
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current
    val capture = remember {
        // About the page size the reader uses (plan R4), not the sensor's largest: a 50 MP photo would cost 200 MB.
        val resolution = ResolutionSelector.Builder()
            .setAspectRatioStrategy(AspectRatioStrategy.RATIO_4_3_FALLBACK_AUTO_STRATEGY)
            .setResolutionStrategy(ResolutionStrategy(Size(PAGE_LONG_SIDE, PAGE_LONG_SIDE * 3 / 4), ResolutionStrategy.FALLBACK_RULE_CLOSEST_HIGHER_THEN_LOWER))
            .build()
        ImageCapture.Builder().setCaptureMode(ImageCapture.CAPTURE_MODE_MAXIMIZE_QUALITY).setResolutionSelector(resolution).build()
    }
    val previewView = remember { PreviewView(context) }
    // Photos are decoded and turned off the main thread, so the shutter never freezes.
    val worker = remember { Executors.newSingleThreadExecutor() }
    DisposableEffect(worker) { onDispose { worker.shutdown() } }
    BackHandler(onBack = onClose)

    DisposableEffect(lifecycleOwner) {
        var disposed = false
        val future = ProcessCameraProvider.getInstance(context)
        future.addListener(
            {
                // Closed before CameraX was ready: never bind a leaving screen.
                if (disposed || lifecycleOwner.lifecycle.currentState == Lifecycle.State.DESTROYED) return@addListener
                try {
                    val provider = future.get()
                    val camera = listOf(CameraSelector.DEFAULT_BACK_CAMERA, CameraSelector.DEFAULT_FRONT_CAMERA).firstOrNull { provider.hasCamera(it) }
                    if (camera == null) {
                        pages.unavailable = true
                        return@addListener
                    }
                    val preview = Preview.Builder().build().also { it.surfaceProvider = previewView.surfaceProvider }
                    provider.unbindAll()
                    provider.bindToLifecycle(lifecycleOwner, camera, preview, capture)
                } catch (e: Exception) {
                    // ExecutionException, CameraInfoUnavailableException, IllegalStateException or
                    // IllegalArgumentException: no camera to use, said on screen. Not logged: no logger (tech debt #7).
                    pages.unavailable = true
                }
            },
            ContextCompat.getMainExecutor(context),
        )
        onDispose {
            disposed = true
            if (future.isDone) runCatching { future.get().unbindAll() }
        }
    }

    fun take() {
        if (pages.isTaking) return
        pages.isTaking = true
        pages.failed = false
        val main = ContextCompat.getMainExecutor(context)
        capture.takePicture(
            worker,
            object : ImageCapture.OnImageCapturedCallback() {
                override fun onCaptureSuccess(image: ImageProxy) {
                    val page = runCatching { image.use { upright(it) } }.getOrNull()
                    main.execute {
                        pages.pending = page
                        pages.failed = page == null
                        pages.isTaking = false
                    }
                }

                override fun onError(exception: ImageCaptureException) {
                    main.execute {
                        pages.isTaking = false
                        pages.failed = true
                    }
                }
            },
        )
    }

    fun finish(withPending: Boolean) {
        val all = pages.taken.toList() + listOfNotNull(pages.pending.takeIf { withPending })
        pages.taken.clear()
        pages.pending = null
        if (all.isNotEmpty()) onDone(AndroidImportPages.camera(all))
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = {
                    val count = pages.taken.size
                    Text(if (count == 0) stringResource(Res.string.import_camera_title) else pluralStringResource(Res.plurals.import_camera_pages, count, count))
                },
                navigationIcon = { TextButton(onClick = onClose) { Text(stringResource(Res.string.action_close)) } },
                actions = {
                    // Pages already taken can go to processing without another one.
                    if (pages.pending == null && pages.taken.isNotEmpty()) {
                        TextButton(onClick = { finish(withPending = false) }) { Text(stringResource(Res.string.action_done)) }
                    }
                },
            )
        },
        bottomBar = {
            Surface {
                val buttonModifier = Modifier.fillMaxWidth().heightIn(min = BingleSizes.primaryButton)
                Column(
                    Modifier.fillMaxWidth().navigationBarsPadding().padding(BingleSpacing.medium),
                    verticalArrangement = Arrangement.spacedBy(BingleSpacing.small),
                ) {
                    when {
                        pages.unavailable -> Text(stringResource(Res.string.import_camera_unavailable), color = MaterialTheme.colorScheme.error, modifier = Modifier.semantics { liveRegion = LiveRegionMode.Polite })
                        pages.failed -> Text(stringResource(Res.string.import_camera_error), color = MaterialTheme.colorScheme.error, modifier = Modifier.semantics { liveRegion = LiveRegionMode.Polite })
                    }
                    val pending = pages.pending
                    if (pending == null) {
                        Button(onClick = ::take, enabled = !pages.isTaking && !pages.unavailable, modifier = buttonModifier) {
                            Text(stringResource(Res.string.import_camera_take))
                        }
                    } else {
                        Button(onClick = { finish(withPending = true) }, modifier = buttonModifier) { Text(stringResource(Res.string.action_done)) }
                        Row(horizontalArrangement = Arrangement.spacedBy(BingleSpacing.small)) {
                            OutlinedButton(onClick = { pages.pending = null }, modifier = Modifier.weight(1f).heightIn(min = BingleSizes.minTouchTarget)) {
                                Text(stringResource(Res.string.import_camera_retake))
                            }
                            OutlinedButton(
                                onClick = {
                                    pages.taken += pending
                                    pages.pending = null
                                },
                                modifier = Modifier.weight(1f).heightIn(min = BingleSizes.minTouchTarget),
                            ) { Text(stringResource(Res.string.import_camera_add_page)) }
                        }
                    }
                }
            }
        },
    ) { padding ->
        Box(Modifier.fillMaxSize().padding(padding), contentAlignment = Alignment.Center) {
            val pending = pages.pending
            if (pending != null) {
                Image(
                    pending.asImageBitmap(),
                    contentDescription = stringResource(Res.string.import_camera_photo_description),
                    contentScale = ContentScale.Fit,
                    modifier = Modifier.fillMaxSize(),
                )
            } else {
                AndroidView(factory = { previewView }, modifier = Modifier.fillMaxSize())
            }
        }
    }
}

/** The photo turned upright and scaled to at most [PAGE_LONG_SIDE] on its long side. */
private fun upright(image: ImageProxy): Bitmap {
    val source = image.toBitmap()
    val scale = minOf(1f, PAGE_LONG_SIDE.toFloat() / max(source.width, source.height))
    val degrees = image.imageInfo.rotationDegrees
    if (scale == 1f && degrees == 0) return source.copy(Bitmap.Config.RGB_565, false).also { source.recycle() }
    val matrix = Matrix().apply {
        postScale(scale, scale)
        postRotate(degrees.toFloat())
    }
    val turned = Bitmap.createBitmap(source, 0, 0, source.width, source.height, matrix, true)
    if (turned !== source) source.recycle()
    // Half the memory per page held; the reader uses gray only.
    val small = turned.copy(Bitmap.Config.RGB_565, false)
    turned.recycle()
    return small
}
