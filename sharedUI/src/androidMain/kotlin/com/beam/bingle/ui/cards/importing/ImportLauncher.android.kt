package com.beam.bingle.ui.cards.importing

import android.Manifest
import android.content.ActivityNotFoundException
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.provider.Settings
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.platform.LocalContext
import androidx.core.content.ContextCompat
import bingle.sharedui.generated.resources.Res
import bingle.sharedui.generated.resources.action_not_now
import bingle.sharedui.generated.resources.action_ok
import bingle.sharedui.generated.resources.action_open_settings
import bingle.sharedui.generated.resources.add_card_camera
import bingle.sharedui.generated.resources.import_camera_permission_body
import bingle.sharedui.generated.resources.import_camera_permission_title
import bingle.sharedui.generated.resources.import_camera_unavailable
import com.beam.bingle.feature.cards.importing.platform.AndroidImportPages
import com.beam.bingle.feature.cards.importing.presentation.ImportPages
import com.beam.bingle.ui.designsystem.BingleAlert
import com.beam.bingle.ui.designsystem.BingleAlertAction
import org.jetbrains.compose.resources.stringResource

/**
 * The system photo picker (several photos, in the order chosen; AC-5) and file picker limited to PDF (AC-6). Files are
 * read in place through the ContentResolver; nothing is copied (AC-41). "Camera" asks for the permission first; when it
 * is refused, a prompt says why it is needed and opens the app's settings (AC-8). Nothing else is asked.
 */
@Composable
internal actual fun rememberImportLauncher(onPages: (ImportPages) -> Unit, onCamera: () -> Unit): (ImportSourceKind) -> Unit {
    val context = LocalContext.current
    val resolver = context.applicationContext.contentResolver
    val currentOnPages by rememberUpdatedState(onPages)
    val currentOnCamera by rememberUpdatedState(onCamera)
    var explainCamera by rememberSaveable { mutableStateOf(false) }
    var noCamera by rememberSaveable { mutableStateOf(false) }

    val photos = rememberLauncherForActivityResult(ActivityResultContracts.PickMultipleVisualMedia()) { uris ->
        if (uris.isNotEmpty()) currentOnPages(AndroidImportPages.photos(resolver, uris))
    }
    val pdf = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        if (uri != null) currentOnPages(AndroidImportPages.pdf(resolver, uri))
    }
    val permission = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { granted ->
        if (granted) currentOnCamera() else explainCamera = true
    }

    if (explainCamera) {
        BingleAlert(
            title = stringResource(Res.string.import_camera_permission_title),
            body = stringResource(Res.string.import_camera_permission_body),
            actions = listOf(
                BingleAlertAction(stringResource(Res.string.action_open_settings)) {
                    explainCamera = false
                    val intent = Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS, Uri.fromParts("package", context.packageName, null))
                    // A device with no app settings screen: the prompt has already said where to allow it.
                    try {
                        context.startActivity(intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
                    } catch (e: ActivityNotFoundException) {
                        Unit
                    }
                },
                BingleAlertAction(stringResource(Res.string.action_not_now)) { explainCamera = false },
            ),
            onDismiss = { explainCamera = false },
        )
    }

    // The camera feature is optional in the manifest: a device without one is told, and keeps Photos and PDF.
    if (noCamera) {
        BingleAlert(
            title = stringResource(Res.string.add_card_camera),
            body = stringResource(Res.string.import_camera_unavailable),
            actions = listOf(BingleAlertAction(stringResource(Res.string.action_ok)) { noCamera = false }),
            onDismiss = { noCamera = false },
        )
    }

    return remember(photos, pdf, permission) {
        { kind ->
            when (kind) {
                ImportSourceKind.PHOTOS -> photos.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly))
                ImportSourceKind.PDF -> pdf.launch(arrayOf("application/pdf"))
                ImportSourceKind.CAMERA ->
                    if (!context.packageManager.hasSystemFeature(PackageManager.FEATURE_CAMERA_ANY)) {
                        noCamera = true
                    } else if (ContextCompat.checkSelfPermission(context, Manifest.permission.CAMERA) == PackageManager.PERMISSION_GRANTED) {
                        currentOnCamera()
                    } else {
                        permission.launch(Manifest.permission.CAMERA)
                    }
            }
        }
    }
}
