package dev.arsh.pull.util

import java.net.URI

object Urls {

    private val urlInText = Regex("""https?://[^\s<>"']+""", RegexOption.IGNORE_CASE)

    fun extract(text: String): String? {
        val match = urlInText.find(text) ?: return null
        return match.value.trimEnd('.', ',', ')', ']', '}', '"', '\'', '!', '?')
    }

    /** Returns a clean, canonical URL, or null when the link isn't a supported video page. */
    fun normalize(raw: String): String? {
        var input = raw.trim()
        if (input.isEmpty()) return null
        if (!input.startsWith("http://", true) && !input.startsWith("https://", true)) {
            input = "https://$input"
        }
        val uri = runCatching { URI(input) }.getOrNull() ?: return null
        val host = uri.host?.lowercase() ?: return null
        val path = uri.path.orEmpty()

        return when {
            host == "youtu.be" || host.endsWith(".youtu.be") -> {
                val id = path.trim('/').substringBefore('/')
                id.takeIf { it.isNotBlank() }?.let { "https://www.youtube.com/watch?v=$it" }
            }

            host == "youtube.com" || host.endsWith(".youtube.com") -> when {
                path.startsWith("/shorts/") -> {
                    val id = path.removePrefix("/shorts/").trim('/').substringBefore('/')
                    id.takeIf { it.isNotBlank() }?.let { "https://www.youtube.com/watch?v=$it" }
                }
                path.startsWith("/live/") -> {
                    val id = path.removePrefix("/live/").trim('/').substringBefore('/')
                    id.takeIf { it.isNotBlank() }?.let { "https://www.youtube.com/watch?v=$it" }
                }
                path.startsWith("/watch") -> query(uri.rawQuery, "v")
                    ?.takeIf { it.isNotBlank() }
                    ?.let { "https://www.youtube.com/watch?v=$it" }
                else -> null
            }

            host == "instagram.com" || host.endsWith(".instagram.com") -> {
                val segments = path.trim('/').split('/').filter { it.isNotBlank() }
                val kind = segments.getOrNull(0)
                val id = segments.getOrNull(1)
                val supported = kind in setOf("reel", "reels", "p", "tv")
                if (supported && !id.isNullOrBlank() && id != "audio") {
                    "https://www.instagram.com/$kind/$id/"
                } else null
            }

            else -> null
        }
    }

    fun isSupported(raw: String): Boolean = normalize(raw) != null

    fun source(url: String): String = when {
        url.contains("youtu", ignoreCase = true) -> "YouTube"
        url.contains("instagram", ignoreCase = true) -> "Instagram"
        else -> "Link"
    }

    private fun query(raw: String?, key: String): String? {
        if (raw.isNullOrBlank()) return null
        return raw.split('&').firstOrNull { part ->
            part.substringBefore('=').equals(key, ignoreCase = true)
        }?.substringAfter('=', "")?.let { decode(it) }
    }

    private fun decode(value: String): String = runCatching {
        java.net.URLDecoder.decode(value, "UTF-8")
    }.getOrDefault(value)
}
