package com.soa.homecare.caregiver.core.media

import android.content.Context
import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.platform.LocalContext
import androidx.core.content.FileProvider
import java.io.File

object CameraCaptureHelper {

    fun createTempImageUri(
        context: Context,
        folderName: String = "captured_photos",
        filePrefix: String = "photo"
    ): Uri {
        val imagesDir = File(context.cacheDir, folderName).apply { mkdirs() }
        val file = File(imagesDir, "${filePrefix}_${System.currentTimeMillis()}.jpg")
        return FileProvider.getUriForFile(
            context,
            "${context.packageName}.fileprovider",
            file
        )
    }
}

class CameraCaptureController internal constructor(
    private val launchAction: () -> Unit
) {
    fun launch() = launchAction()
}

@Composable
fun rememberCameraCaptureController(
    folderName: String = "captured_photos",
    filePrefix: String = "photo",
    onUriPrepared: ((Uri) -> Unit)? = null,
    onCaptured: (uri: Uri?) -> Unit
): CameraCaptureController {
    val context = LocalContext.current
    var pendingUri by remember { mutableStateOf<Uri?>(null) }

    val launcher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.TakePicture()
    ) { isSuccess ->
        val resultUri = if (isSuccess) pendingUri else null
        pendingUri = null
        onCaptured(resultUri)
    }

    return remember(context, folderName, filePrefix, launcher) {
        CameraCaptureController {
            val uri = CameraCaptureHelper.createTempImageUri(
                context = context,
                folderName = folderName,
                filePrefix = filePrefix
            )
            pendingUri = uri
            onUriPrepared?.invoke(uri)
            launcher.launch(uri)
        }
    }
}