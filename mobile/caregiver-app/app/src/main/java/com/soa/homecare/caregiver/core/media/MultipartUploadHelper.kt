package com.soa.homecare.caregiver.core.media

import android.content.Context
import android.net.Uri
import android.webkit.MimeTypeMap
import okhttp3.MediaType.Companion.toMediaTypeOrNull
import okhttp3.MultipartBody
import okhttp3.RequestBody.Companion.asRequestBody
import java.io.File
import java.io.FileOutputStream

object MultipartUploadHelper {
    fun buildImagePart(
        context: Context,
        uriString: String,
        partName: String = "file"
    ): Pair<MultipartBody.Part, File> {
        val uri = Uri.parse(uriString)
        val resolver = context.contentResolver
        val mimeType = resolver.getType(uri)
            ?: MimeTypeMap.getSingleton().getMimeTypeFromExtension(
                MimeTypeMap.getFileExtensionFromUrl(uriString)?.lowercase()
            )
            ?: "image/jpeg"

        val ext = when {
            mimeType.contains("png") -> "png"
            mimeType.contains("webp") -> "webp"
            else -> "jpg"
        }

        val tempFile = File.createTempFile("upload_", ".$ext", context.cacheDir)
        if (uri.scheme.equals("file", ignoreCase = true) && uri.path != null) {
            File(uri.path!!).inputStream().use { input ->
                FileOutputStream(tempFile).use { output -> input.copyTo(output) }
            }
        } else {
            resolver.openInputStream(uri)?.use { input ->
                FileOutputStream(tempFile).use { output -> input.copyTo(output) }
            } ?: run {
                tempFile.delete()
                throw IllegalStateException("Không thể đọc dữ liệu ảnh từ URI: $uriString")
            }
        }

        val mediaType = mimeType.toMediaTypeOrNull() ?: "image/jpeg".toMediaTypeOrNull()!!
        val requestBody = tempFile.asRequestBody(mediaType)
        val part = MultipartBody.Part.createFormData(partName, tempFile.name, requestBody)
        return part to tempFile
    }
}