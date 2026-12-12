package com.masakapa.app.data.local

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.net.Uri
import android.util.Base64
import android.webkit.MimeTypeMap
import java.io.ByteArrayOutputStream
import java.io.File
import java.io.FileOutputStream
import kotlin.math.max
import kotlin.math.roundToInt

/**
 * Copies user-selected local images or videos from content:// URIs into app-internal
 * storage so attachments remain readable across app restarts, and encodes/decodes
 * compact JPEG data URIs so recipe photos & avatars sync across devices via Firestore.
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

    /**
     * Converts a local `file://` or `content://` image URI into a compact `data:image/jpeg;base64,...`
     * string (bounded by [maxDimensionPx] and [maxBytes]) so it syncs cleanly inside a Firestore document.
     * Leaves `local:` presets, `http(s)://` URLs, and existing `data:image/` strings untouched.
     */
    fun encodeImageForCloudSync(
        context: Context,
        uriOrKey: String,
        maxDimensionPx: Int = 560,
        maxBytes: Int = 48_000
    ): String {
        val trimmed = uriOrKey.trim()
        if (trimmed.isEmpty() ||
            trimmed.startsWith("local:", ignoreCase = true) ||
            trimmed.startsWith("http://", ignoreCase = true) ||
            trimmed.startsWith("https://", ignoreCase = true) ||
            trimmed.startsWith("data:image/", ignoreCase = true)
        ) {
            return trimmed
        }
        if (!trimmed.startsWith("file://", ignoreCase = true) &&
            !trimmed.startsWith("content://", ignoreCase = true)
        ) {
            return trimmed
        }

        return runCatching {
            val parsedUri = Uri.parse(trimmed)
            val boundsOpts = BitmapFactory.Options().apply { inJustDecodeBounds = true }
            openUriStream(context, parsedUri)?.use { BitmapFactory.decodeStream(it, null, boundsOpts) }
            if (boundsOpts.outWidth <= 0 || boundsOpts.outHeight <= 0) return@runCatching ""

            var sampleSize = 1
            val largestSide = max(boundsOpts.outWidth, boundsOpts.outHeight)
            while (largestSide / sampleSize > maxDimensionPx * 2) {
                sampleSize *= 2
            }

            val decodeOpts = BitmapFactory.Options().apply { inSampleSize = sampleSize }
            val decoded = openUriStream(context, parsedUri)?.use {
                BitmapFactory.decodeStream(it, null, decodeOpts)
            } ?: return@runCatching ""

            val maxDecodedSide = max(decoded.width, decoded.height)
            val scaled = if (maxDecodedSide > maxDimensionPx) {
                val ratio = maxDimensionPx.toFloat() / maxDecodedSide.toFloat()
                val targetW = (decoded.width * ratio).roundToInt().coerceAtLeast(1)
                val targetH = (decoded.height * ratio).roundToInt().coerceAtLeast(1)
                Bitmap.createScaledBitmap(decoded, targetW, targetH, true).also {
                    if (it !== decoded) decoded.recycle()
                }
            } else {
                decoded
            }

            val qualities = intArrayOf(72, 56, 42, 30)
            var compressedBytes = ByteArray(0)
            for (q in qualities) {
                val out = ByteArrayOutputStream()
                scaled.compress(Bitmap.CompressFormat.JPEG, q, out)
                compressedBytes = out.toByteArray()
                if (compressedBytes.size <= maxBytes) break
            }
            scaled.recycle()

            if (compressedBytes.isEmpty()) ""
            else "data:image/jpeg;base64," + Base64.encodeToString(compressedBytes, Base64.NO_WRAP)
        }.getOrDefault("")
    }

    fun decodeBase64DataUri(dataUri: String): Bitmap? {
        if (!dataUri.startsWith("data:image/", ignoreCase = true)) return null
        val commaIdx = dataUri.indexOf(',')
        if (commaIdx < 0 || commaIdx >= dataUri.lastIndex) return null
        return runCatching {
            val base64Part = dataUri.substring(commaIdx + 1)
            val bytes = Base64.decode(base64Part, Base64.DEFAULT)
            BitmapFactory.decodeByteArray(bytes, 0, bytes.size)
        }.getOrNull()
    }

    private fun openUriStream(context: Context, uri: Uri) =
        if (uri.scheme.equals("file", ignoreCase = true)) {
            uri.path?.let { File(it).inputStream() }
        } else {
            context.contentResolver.openInputStream(uri)
        }
}
