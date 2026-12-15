package dev.arsh.pull.data

import android.util.Log
import dev.arsh.pull.util.Format
import dev.arsh.pull.util.Urls
import java.io.File
import java.math.BigInteger
import java.net.HttpURLConnection
import java.net.URL
import org.json.JSONObject

/**
 * yt-dlp's Instagram extractor only understands videos, so photo posts are read
 * straight from the web media endpoint with the imported cookies.
 */
object InstagramPhoto {

    private const val TAG = "Pull"
    private const val MEDIA_API = "https://www.instagram.com/api/v1/media"
    private const val APP_ID = "936619743392459"
    private const val USER_AGENT =
        "Mozilla/5.0 (Macintosh; Intel Mac OS X 10_15_7) AppleWebKit/537.36 " +
            "(KHTML, like Gecko) Chrome/131.0.0.0 Safari/537.36"
    private const val ALPHABET =
        "ABCDEFGHIJKLMNOPQRSTUVWXYZabcdefghijklmnopqrstuvwxyz0123456789-_"

    data class Post(
        val title: String,
        val uploader: String?,
        val images: List<String>,
        val thumbnail: String?
    )

    fun lookup(url: String, cookies: File): MediaInfo? = runCatching {
        val post = fetch(url, cookies)
        MediaInfo(
            title = post.title,
            uploader = post.uploader,
            durationSeconds = 0,
            thumbnailUrl = post.thumbnail,
            source = "Instagram"
        )
    }.onFailure { Log.w(TAG, "instagram photo lookup failed: ${it.message}") }.getOrNull()

    fun fetch(url: String, cookies: File): Post {
        val shortcode = Urls.instagramShortcode(url)
            ?: error("That link isn't an Instagram post.")
        val cookieHeader = cookieHeader(cookies)
        if (cookieHeader.isBlank()) {
            error("Instagram photo posts need a logged-in session. Add Instagram cookies in Settings.")
        }

        val body = request("$MEDIA_API/${mediaId(shortcode)}/info/", cookieHeader)
        val item = JSONObject(body).optJSONArray("items")?.optJSONObject(0)
            ?: error("Instagram sent an empty post. Check the post and your cookies.")

        val carousel = item.optJSONArray("carousel_media")
        val nodes = if (carousel == null) listOf(item)
        else (0 until carousel.length()).mapNotNull { carousel.optJSONObject(it) }

        val images = nodes.mapNotNull { node ->
            if (node.has("video_versions")) null
            else node.optJSONObject("image_versions2")
                ?.optJSONArray("candidates")
                ?.optJSONObject(0)
                ?.optString("url")
                ?.takeIf { it.isNotBlank() }
        }
        if (images.isEmpty()) error("That Instagram post is a video. Pick MP4 instead.")

        val caption = item.optJSONObject("caption")?.optString("text").orEmpty().trim()
        val username = item.optJSONObject("user")?.optString("username")?.takeIf { it.isNotBlank() }
        val title = caption.lineSequence().firstOrNull { it.isNotBlank() }?.take(160)
            ?: username?.let { "Instagram photo by @$it" }
            ?: "Instagram post $shortcode"

        return Post(title, username, images, images.first())
    }

    fun download(
        post: Post,
        dir: File,
        onProgress: (Float) -> Unit,
        isCancelled: () -> Boolean
    ): List<File> {
        val files = mutableListOf<File>()
        post.images.forEachIndexed { index, source ->
            if (isCancelled()) return files
            onProgress(index * 100f / post.images.size)
            val temp = File(dir, "photo_${index + 1}.img")
            downloadFile(source, temp)
            val base = Format.fileName(post.title).take(84)
            val name = if (index == 0) base else "$base ${index + 1}"
            val target = File(dir, "$name.${extensionOf(temp)}")
            if (!temp.renameTo(target)) error("Couldn't save the Instagram photo.")
            files += target
            onProgress((index + 1) * 100f / post.images.size)
        }
        if (files.isEmpty() && !isCancelled()) error("Instagram didn't return any photos.")
        return files
    }

    private fun request(url: String, cookieHeader: String): String {
        val conn = open(url)
        conn.setRequestProperty("X-IG-App-ID", APP_ID)
        conn.setRequestProperty("X-ASBD-ID", "359341")
        conn.setRequestProperty("X-IG-WWW-Claim", "0")
        conn.setRequestProperty("X-IG-Max-Touch-Points", "0")
        conn.setRequestProperty("X-Requested-With", "XMLHttpRequest")
        // Instagram serves the web shell unless the request looks like its own API call.
        conn.setRequestProperty("Origin", "https://www.instagram.com")
        conn.setRequestProperty("Sec-Fetch-Dest", "empty")
        conn.setRequestProperty("Sec-Fetch-Mode", "cors")
        conn.setRequestProperty("Sec-Fetch-Site", "same-site")
        conn.setRequestProperty("Cookie", cookieHeader)
        csrfToken(cookieHeader)?.let { conn.setRequestProperty("X-CSRFToken", it) }
        return try {
            val code = conn.responseCode
            val text = (if (code in 200..299) conn.inputStream else conn.errorStream)
                ?.bufferedReader()?.use { it.readText() }.orEmpty()
            if (code !in 200..299) {
                if (code == 401 || code == 403 ||
                    text.contains("require_login") || text.contains("login_required")
                ) {
                    error("Instagram needs a fresh login. Re-import cookies in Settings.")
                }
                error("Instagram returned HTTP $code.")
            }
            if (!text.trimStart().startsWith("{")) {
                error("Instagram sent a login page instead of the post. Re-import cookies in Settings.")
            }
            text
        } finally {
            conn.disconnect()
        }
    }

    private fun downloadFile(url: String, target: File) {
        val conn = open(url)
        try {
            val code = conn.responseCode
            if (code !in 200..299) error("Instagram returned HTTP $code for the photo.")
            conn.inputStream.use { input -> target.outputStream().use { input.copyTo(it) } }
        } finally {
            conn.disconnect()
        }
    }

    private fun open(url: String): HttpURLConnection {
        val conn = URL(url).openConnection() as HttpURLConnection
        conn.instanceFollowRedirects = true
        conn.connectTimeout = 15_000
        conn.readTimeout = 30_000
        conn.setRequestProperty("User-Agent", USER_AGENT)
        conn.setRequestProperty("Accept", "*/*")
        conn.setRequestProperty("Referer", "https://www.instagram.com/")
        return conn
    }

    /** Netscape cookies.txt, including #HttpOnly_ lines where sessionid lives. */
    internal fun cookieHeader(cookies: File): String =
        if (!cookies.exists()) ""
        else runCatching { cookieHeader(cookies.readText()) }.getOrDefault("")

    internal fun cookieHeader(content: String): String = content.lineSequence()
        .map { it.trim().removePrefix("#HttpOnly_") }
        .filter { it.isNotBlank() && !it.startsWith("#") }
        .mapNotNull { line ->
            val parts = line.split('\t')
            if (parts.size < 7 || !parts[0].trimEnd('.').endsWith("instagram.com")) return@mapNotNull null
            "${parts[5]}=${parts[6]}"
        }
        .joinToString("; ")

    private fun csrfToken(cookieHeader: String): String? = cookieHeader.split("; ")
        .firstOrNull { it.startsWith("csrftoken=") }
        ?.substringAfter('=')

    /** Instagram shortcodes are base64url numbers. */
    internal fun mediaId(shortcode: String): String {
        val code = if (shortcode.length > 28) shortcode.dropLast(28) else shortcode
        var value = BigInteger.ZERO
        for (char in code) {
            val digit = ALPHABET.indexOf(char)
            require(digit >= 0) { "That isn't a valid Instagram post id." }
            value = value.multiply(BigInteger.valueOf(64)).add(BigInteger.valueOf(digit.toLong()))
        }
        return value.toString()
    }

    private fun extensionOf(file: File): String {
        val head = ByteArray(12)
        file.inputStream().use { it.read(head) }
        return when {
            head.size < 2 -> "jpg"
            head[0] == 0xFF.toByte() && head[1] == 0xD8.toByte() -> "jpg"
            head[0] == 0x89.toByte() && head[1] == 'P'.code.toByte() -> "png"
            head.size >= 12 && head[0] == 'R'.code.toByte() &&
                head[8] == 'W'.code.toByte() && head[9] == 'E'.code.toByte() -> "webp"
            else -> "jpg"
        }
    }
}
