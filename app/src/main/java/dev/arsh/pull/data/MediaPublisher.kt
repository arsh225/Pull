package dev.arsh.pull.data

import android.content.ContentValues
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.os.Environment
import android.provider.MediaStore
import java.io.File

object MediaPublisher {

    data class Published(val uri: Uri, val fileName: String, val sizeBytes: Long)

    fun publish(context: Context, file: File, displayName: String, mime: String): Published {
        val resolver = context.contentResolver
        val collection = MediaStore.Downloads.EXTERNAL_CONTENT_URI
        var attempt = 0
        while (true) {
            val name = if (attempt == 0) displayName else suffixed(displayName, attempt)
            val values = ContentValues().apply {
                put(MediaStore.MediaColumns.DISPLAY_NAME, name)
                put(MediaStore.MediaColumns.MIME_TYPE, mime)
                put(MediaStore.MediaColumns.RELATIVE_PATH, "${Environment.DIRECTORY_DOWNLOADS}/Pull")
            }
            // Insert as final; the pending-to-final update can trip a MediaStore _data conflict.
            val uri = try {
                resolver.insert(collection, values)
            } catch (e: android.database.sqlite.SQLiteConstraintException) {
                if (attempt++ < 5) continue else throw e
            } ?: error("Couldn't create the file in Downloads/Pull.")

            try {
                resolver.openOutputStream(uri)?.use { output ->
                    file.inputStream().use { input -> input.copyTo(output) }
                } ?: error("Couldn't open the new file for writing.")
                // MediaStore may auto-rename on collision; report what actually landed.
                val finalName = resolver.query(
                    uri,
                    arrayOf(MediaStore.MediaColumns.DISPLAY_NAME),
                    null,
                    null,
                    null
                )?.use { cursor ->
                    if (cursor.moveToFirst()) cursor.getString(0) else name
                } ?: name
                return Published(uri, finalName, file.length())
            } catch (t: Throwable) {
                runCatching { resolver.delete(uri, null, null) }
                throw t
            }
        }
    }

    private fun suffixed(displayName: String, index: Int): String {
        val dot = displayName.lastIndexOf('.')
        return if (dot > 0) {
            "${displayName.substring(0, dot)} ($index)${displayName.substring(dot)}"
        } else {
            "$displayName ($index)"
        }
    }

    fun delete(context: Context, uriString: String): Boolean = runCatching {
        context.contentResolver.delete(Uri.parse(uriString), null, null) > 0
    }.getOrDefault(false)

    fun open(context: Context, item: HistoryItem): Boolean = runCatching {
        val uri = Uri.parse(item.uri)
        val mime = mimeFor(item.format)
        val intent = Intent(Intent.ACTION_VIEW).apply {
            setDataAndType(uri, mime)
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        context.startActivity(intent)
        true
    }.getOrDefault(false)

    fun share(context: Context, item: HistoryItem): Boolean = runCatching {
        val uri = Uri.parse(item.uri)
        val send = Intent(Intent.ACTION_SEND).apply {
            type = mimeFor(item.format)
            putExtra(Intent.EXTRA_STREAM, uri)
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
        }
        val chooser = Intent.createChooser(send, "Share ${item.fileName}").apply {
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        context.startActivity(chooser)
        true
    }.getOrDefault(false)

    fun mimeFor(format: String): String = when (format.uppercase()) {
        "MP3" -> "audio/mpeg"
        "M4A" -> "audio/mp4"
        "MKV" -> "video/x-matroska"
        "WEBM" -> "video/webm"
        "JPG", "JPEG" -> "image/jpeg"
        "PNG" -> "image/png"
        "WEBP" -> "image/webp"
        else -> "video/mp4"
    }
}
