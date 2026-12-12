package com.masakapa.app.data.local

import android.content.Context
import android.net.Uri
import android.webkit.MimeTypeMap
import java.io.File
import java.io.FileOutputStream

/**
 * Copies user-selected local images or videos from content:// URIs into app-internal
 * storage so attachments remain readable across app restarts without permission expiry.
 */
object LocalMediaStorage {
    data class SavedMedia(
        val filePath: String,
        val mediaType: String // "image" or "video"
    )

    fun copyUriToInternalStorage(
        context: Context,
        uri: Uri,
        prefix: String = "media"
    ): SavedMedia? {
        return runCatching {
            val resolver = context.contentResolver
            val mimeType = resolver.getType(uri).orEmpty()
            val mediaType = if (mimeType.startsWith("video/", ignoreCase = true)) "video" else "image"
            val ext = MimeTypeMap.getSingleton().getExtensionFromMimeType(mimeType)
                ?: if (mediaType == "video") "mp4" else "jpg"

            val mediaDir = File(context.filesDir, "masakapa_media").apply {
                if (!exists()) mkdirs()
            }
            val outFile = File(mediaDir, "${prefix}_${System.currentTimeMillis()}.$ext")
            resolver.openInputStream(uri)?.use { input ->
                FileOutputStream(outFile).use { output ->
                    input.copyTo(output)
                }
            } ?: return null

            SavedMedia(
                filePath = outFile.toURI().toString(),
                mediaType = mediaType
            )
        }.getOrNull()
    }
}
