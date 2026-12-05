package dev.arsh.pull.data

import android.content.Context
import android.graphics.Bitmap
import android.media.MediaMetadataRetriever
import android.net.Uri
import java.io.File
import java.io.FileOutputStream

object Thumbnailer {

    fun create(context: Context, uri: Uri, id: String): String? = runCatching {
        val retriever = MediaMetadataRetriever()
        try {
            retriever.setDataSource(context, uri)
            val durationMs = retriever
                .extractMetadata(MediaMetadataRetriever.METADATA_KEY_DURATION)
                ?.toLongOrNull() ?: 0L
            // Videos often open on a black frame; take a later frame when possible.
            val candidates = listOf(durationMs / 10, 1_000L, 0L).distinct()
            var frame: Bitmap? = null
            for (at in candidates) {
                val candidate = retriever.getFrameAtTime(
                    at * 1_000,
                    MediaMetadataRetriever.OPTION_CLOSEST
                ) ?: continue
                if (isNotBlack(candidate)) {
                    frame = candidate
                    break
                }
                candidate.recycle()
            }
            val chosen = frame
                ?: retriever.getFrameAtTime(0, MediaMetadataRetriever.OPTION_CLOSEST)
                ?: return null
            val scaled = scale(chosen)
            val file = File(context.filesDir, "thumbs/$id.jpg")
            file.parentFile?.mkdirs()
            FileOutputStream(file).use { out ->
                scaled.compress(Bitmap.CompressFormat.JPEG, 86, out)
            }
            if (scaled !== chosen) scaled.recycle()
            chosen.recycle()
            file.absolutePath
        } finally {
            retriever.release()
        }
    }.getOrNull()

    fun delete(path: String?) {
        if (!path.isNullOrBlank()) runCatching { File(path).delete() }
    }

    private fun isNotBlack(bitmap: Bitmap): Boolean {
        var sum = 0L
        var count = 0
        var x = 0
        while (x < bitmap.width) {
            var y = 0
            while (y < bitmap.height) {
                val pixel = bitmap.getPixel(x, y)
                sum += ((pixel shr 16 and 0xFF) + (pixel shr 8 and 0xFF) + (pixel and 0xFF)) / 3
                count++
                y += 16
            }
            x += 16
        }
        return count > 0 && sum / count > 12
    }

    private fun scale(source: Bitmap): Bitmap {
        val maxWidth = 640
        if (source.width <= maxWidth) return source
        val height = (source.height * (maxWidth.toFloat() / source.width)).toInt().coerceAtLeast(1)
        return Bitmap.createScaledBitmap(source, maxWidth, height, true)
    }
}
