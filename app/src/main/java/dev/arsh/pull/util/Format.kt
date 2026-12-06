package dev.arsh.pull.util

import java.util.Locale
import java.util.concurrent.TimeUnit

object Format {

    fun duration(seconds: Int): String {
        if (seconds <= 0) return "—"
        val total = seconds.toLong()
        val h = TimeUnit.SECONDS.toHours(total)
        val m = TimeUnit.SECONDS.toMinutes(total) % 60
        val s = total % 60
        return if (h > 0) String.format(Locale.US, "%d:%02d:%02d", h, m, s)
        else String.format(Locale.US, "%d:%02d", m, s)
    }

    fun bytes(bytes: Long): String {
        if (bytes <= 0) return "—"
        val units = arrayOf("B", "KB", "MB", "GB")
        var value = bytes.toDouble()
        var index = 0
        while (value >= 1024 && index < units.lastIndex) {
            value /= 1024
            index++
        }
        return if (index == 0) "${value.toInt()} ${units[index]}"
        else String.format(Locale.US, "%.1f %s", value, units[index])
    }

    fun eta(seconds: Long): String {
        if (seconds <= 0) return ""
        return if (seconds < 60) "${seconds}s left"
        else "${seconds / 60}m left"
    }

    fun fileName(title: String): String {
        val cleaned = title
            .replace(Regex("""[\\/:*?"<>|\p{Cntrl}]"""), " ")
            .replace(Regex("\\s+"), " ")
            .trim()
            .trim('.', ' ')
            .take(90)
            .trim()
        return cleaned.ifBlank { "Pull ${System.currentTimeMillis()}" }
    }

    fun stage(line: String?): String {
        val l = line.orEmpty()
        return when {
            l.contains("[Merger]") -> "Merging"
            l.contains("[ExtractAudio]") || l.contains("[ffmpeg]") -> "Converting"
            l.contains("[download]") && l.contains("Destination") -> "Starting"
            l.contains("[download]") -> "Downloading"
            l.contains("[youtube") || l.contains("[Instagram]") -> "Reading link"
            l.isBlank() -> "Preparing"
            else -> "Working"
        }
    }

    fun friendlyError(raw: String?): String {
        val clean = raw.orEmpty()
            .replace(Regex("\u001B\\[[;\\d]*m"), "")
            .lineSequence()
            .map { it.trim() }
            .filter { it.isNotBlank() }
            .lastOrNull { it.contains("ERROR:", ignoreCase = true) }
            ?.substringAfter("ERROR:", "")
            ?.trim()
            ?: raw.orEmpty().trim().take(200)

        val message = when {
            clean.isBlank() -> "The download stopped without a reason."
            clean.contains("Sign in", true) || clean.contains("login", true) ||
                clean.contains("cookies", true) || clean.contains("private", true) ->
                "This post needs a logged-in session. Add Instagram cookies in Settings."
            clean.contains("Unsupported URL", true) ->
                "That link isn't supported. Use a YouTube, Instagram, or Spotify link."
            clean.contains("Video unavailable", true) || clean.contains("not available", true) ->
                "This video is unavailable or has been removed."
            clean.contains("HTTP Error 429", true) || clean.contains("rate", true) ->
                "The source is rate-limiting requests. Try again in a little while."
            clean.contains("No space", true) || clean.contains("ENOSPC", true) ->
                "There isn't enough free space to save this file."
            clean.contains("Unable to download", true) || clean.contains("network", true) ->
                "The network dropped. Check your connection and try again."
            else -> clean
        }
        return message.take(180)
    }
}
