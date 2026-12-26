package com.ferg.awfulapp.util

import android.content.ContentResolver
import android.content.Context
import android.content.Intent
import android.graphics.BitmapFactory
import android.net.Uri
import android.provider.OpenableColumns
import com.ferg.awfulapp.R
import com.ferg.awfulapp.constants.Constants
import java.io.IOException
import timber.log.Timber.Forest.w
import androidx.core.net.toUri

object AttachmentUtils {
    data class ImageSelection(val uri: String?, val filename: String, val error: String? = null)

    internal fun getOpenableFileName(contentResolver: ContentResolver, uri: Uri): String? =
        contentResolver.query(uri, arrayOf(OpenableColumns.DISPLAY_NAME), null, null, null)
            ?.use { cursor ->
                if (cursor.moveToFirst()) cursor.getString(0)?.let { java.io.File(it).name } else null
            }

    private fun getOpenableFileSize(context: Context, uri: Uri): Long? =
        context.contentResolver.query(uri, arrayOf(OpenableColumns.SIZE), null, null, null)
            ?.use { cursor ->
                if (cursor.moveToFirst() && !cursor.isNull(0)) {
                    cursor.getLong(0).takeIf { it >= 0 }
                } else {
                    null
                }
            }

    @Throws(IOException::class)
    private fun isUriLargerThan(context: Context, uri: Uri): Boolean {
        val maxBytes = Constants.ATTACHMENT_MAX_BYTES.toLong()
        val fileSize = getOpenableFileSize(context, uri)
        if (fileSize != null) {
            return fileSize > maxBytes
        }
        val input = context.contentResolver.openInputStream(uri) ?: throw IOException("Unable to open selected file")
        input.use { stream ->
            val buffer = ByteArray(DEFAULT_BUFFER_SIZE)
            var totalBytes = 0L
            while (true) {
                val bytesRead = stream.read(buffer)
                if (bytesRead < 0) return false
                totalBytes += bytesRead
                if (totalBytes > maxBytes) return true
            }
        }
    }

    @Throws(IOException::class)
    private fun getImageDimensions(context: Context, uri: Uri): Pair<Int, Int> {
        val input = context.contentResolver.openInputStream(uri) ?: throw IOException("Unable to open selected image")
        val options = BitmapFactory.Options().apply { inJustDecodeBounds = true }
        input.use { BitmapFactory.decodeStream(it, null, options) }
        return options.outWidth to options.outHeight
    }

    @Throws(IOException::class)
    fun prepareImageAttachment(context: Context, uri: Uri, allowedExtensions: Set<String>): ImageSelection {
        val filename = getOpenableFileName(context.contentResolver, uri) ?: uri.lastPathSegment?.substringAfterLast('/') ?: "attachment"
        if (isUriLargerThan(context, uri)) {
            return ImageSelection(null, filename, context.getString(R.string.file_too_big, filename))
        }
        val (width, height) = getImageDimensions(context, uri)
        val error = when {
            filename.substringAfterLast('.', "").lowercase() !in allowedExtensions -> context.getString(R.string.file_wrong_filetype, filename)
            width > Constants.ATTACHMENT_MAX_WIDTH || height > Constants.ATTACHMENT_MAX_HEIGHT -> context.getString(R.string.file_resolution_too_big, filename, width, height)
            else -> null
        }
        if (error != null) {
            return ImageSelection(null, filename, error)
        }
        context.contentResolver.takePersistableUriPermission(uri, Intent.FLAG_GRANT_READ_URI_PERMISSION)
        return ImageSelection(uri.toString(), filename)
    }

    fun releaseReadPermission(context: Context, oldReference: String?, newReference: String?) {
        if (oldReference == null || oldReference == newReference) { return }
        val uri = oldReference.toUri()
        if (uri.scheme == ContentResolver.SCHEME_CONTENT) {
            try {
                context.contentResolver.releasePersistableUriPermission(uri, Intent.FLAG_GRANT_READ_URI_PERMISSION)
            } catch (e: SecurityException) {
                w(e, "Unable to release attachment URI permission")
            }
        }
    }

    fun getAttachmentName(context: Context, reference: String): String {
        val uri = reference.toUri()
        if (uri.scheme != ContentResolver.SCHEME_CONTENT) {
            return reference.substringAfterLast("/")
        }
        return try {
            getOpenableFileName(context.contentResolver, uri) ?: uri.lastPathSegment?.substringAfterLast('/') ?: "attachment"
        } catch (e: SecurityException) {
            w(e, "Unable to read attachment name")
            uri.lastPathSegment?.substringAfterLast('/') ?: "attachment"
        }
    }
}
