package dev.arsh.pull.data

import kotlinx.serialization.Serializable

enum class OutputFormat(val label: String, val extension: String, val mime: String) {
    VIDEO("MP4", "mp4", "video/mp4"),
    AUDIO("MP3", "mp3", "audio/mpeg"),
    PHOTO("JPG", "jpg", "image/jpeg");

    companion object {
        fun fromLabel(label: String): OutputFormat =
            entries.firstOrNull { it.label == label } ?: VIDEO
    }
}

@Serializable
data class HistoryItem(
    val id: String,
    val title: String,
    val uploader: String? = null,
    val source: String = "Link",
    val format: String = "MP4",
    val quality: String = "",
    val fileName: String,
    val uri: String,
    val sizeBytes: Long = 0,
    val durationSeconds: Int = 0,
    val thumbUrl: String? = null,
    val thumbPath: String? = null,
    val createdAt: Long
) {
    val isAudio: Boolean get() = format == "MP3" || format == "M4A"
    val isImage: Boolean get() = format in setOf("JPG", "JPEG", "PNG", "WEBP")
}

data class MediaInfo(
    val title: String,
    val uploader: String?,
    val durationSeconds: Int,
    val thumbnailUrl: String?,
    val source: String
)

data class PullRequest(
    val url: String,
    val format: OutputFormat,
    val quality: String,
    val info: MediaInfo?
)

sealed interface DownloadState {
    data object Idle : DownloadState
    data class Running(
        val title: String?,
        val format: OutputFormat,
        val percent: Float,
        val etaSeconds: Long,
        val line: String?
    ) : DownloadState

    data class Succeeded(val item: HistoryItem) : DownloadState
    data class Failed(val message: String) : DownloadState
}

sealed interface EngineState {
    data object Preparing : EngineState
    data object Ready : EngineState
    data class Error(val message: String) : EngineState
}
