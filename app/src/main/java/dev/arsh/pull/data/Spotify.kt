package dev.arsh.pull.data

import java.net.HttpURLConnection
import java.net.URL
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonElement
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.contentOrNull
import kotlinx.serialization.json.longOrNull

/**
 * Spotify streams are DRM-protected, so Pull can't save them directly. It reads the
 * public embed metadata and downloads the matching track from YouTube instead.
 */
object Spotify {

    private const val EMBED = "https://open.spotify.com/embed/track/"
    private const val UA =
        "Mozilla/5.0 (Linux; Android 14) AppleWebKit/537.36 (KHTML, like Gecko) " +
            "Chrome/122 Mobile Safari/537.36"

    private val nextData = Regex(
        """<script id="__NEXT_DATA__" type="application/json">(.*?)</script>""",
        RegexOption.DOT_MATCHES_ALL
    )

    suspend fun lookup(url: String): MediaInfo? = withContext(Dispatchers.IO) {
        val id = url.substringAfterLast('/').substringBefore('?')
        runCatching { fetch(EMBED + id) }.getOrNull()?.let(::parse)
    }

    /** Builds the YouTube search used to fetch the audio for this Spotify track. */
    fun query(info: MediaInfo): String =
        listOfNotNull(info.uploader?.takeIf { it.isNotBlank() }, info.title)
            .joinToString(" - ")

    internal fun parse(html: String): MediaInfo? {
        val blob = nextData.find(html)?.groupValues?.getOrNull(1) ?: return null
        val root = runCatching { Json.parseToJsonElement(blob) }.getOrNull() ?: return null
        val entity = root.obj("props", "pageProps", "state", "data", "entity") ?: return null
        val title = entity.str("name") ?: return null
        val artists = (entity["artists"] as? JsonArray)
            ?.mapNotNull { (it as? JsonObject)?.str("name") }
            .orEmpty()
        val image = (entity.obj("visualIdentity")?.get("image") as? JsonArray)
            ?.firstOrNull()
            ?.let { (it as? JsonObject)?.str("url") }

        return MediaInfo(
            title = title,
            uploader = artists.joinToString(", ").ifBlank { null },
            durationSeconds = ((entity.long("duration") ?: 0L) / 1000).toInt(),
            thumbnailUrl = image,
            source = "Spotify"
        )
    }

    private fun fetch(url: String): String {
        val connection = URL(url).openConnection() as HttpURLConnection
        connection.connectTimeout = 15_000
        connection.readTimeout = 15_000
        connection.instanceFollowRedirects = true
        connection.setRequestProperty("User-Agent", UA)
        connection.setRequestProperty("Accept-Language", "en")
        try {
            check(connection.responseCode in 200..299) { "HTTP ${connection.responseCode}" }
            return connection.inputStream.bufferedReader().use { it.readText() }
        } finally {
            connection.disconnect()
        }
    }

    private fun JsonElement.obj(vararg path: String): JsonObject? {
        var current: JsonElement = this
        for (key in path) current = (current as? JsonObject)?.get(key) ?: return null
        return current as? JsonObject
    }

    private fun JsonObject.str(key: String): String? =
        (this[key] as? JsonPrimitive)?.contentOrNull?.takeIf { it.isNotBlank() }

    private fun JsonObject.long(key: String): Long? =
        (this[key] as? JsonPrimitive)?.longOrNull
}
