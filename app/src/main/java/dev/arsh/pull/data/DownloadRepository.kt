package dev.arsh.pull.data

import android.content.Context
import android.net.Uri
import android.util.Log
import com.yausername.ffmpeg.FFmpeg
import com.yausername.youtubedl_android.YoutubeDL
import com.yausername.youtubedl_android.YoutubeDLRequest
import dev.arsh.pull.util.Format
import dev.arsh.pull.util.Urls
import java.io.File
import java.util.UUID
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext

class DownloadRepository private constructor(private val appContext: Context) {

    companion object {
        private const val TAG = "Pull"

        @Volatile
        private var instance: DownloadRepository? = null

        fun get(context: Context): DownloadRepository =
            instance ?: synchronized(this) {
                instance ?: DownloadRepository(context.applicationContext).also { instance = it }
            }
    }

    private val historyStore = HistoryStore(appContext)
    private val engineMutex = Mutex()
    private val downloadMutex = Mutex()
    private val cookiesFile = File(appContext.filesDir, "cookies.txt")

    private val _engine = MutableStateFlow<EngineState>(EngineState.Preparing)
    private val _download = MutableStateFlow<DownloadState>(DownloadState.Idle)

    @Volatile
    private var initialized = false

    @Volatile
    private var activeProcessId: String? = null

    val engine: StateFlow<EngineState> = _engine.asStateFlow()
    val download: StateFlow<DownloadState> = _download.asStateFlow()
    val history: StateFlow<List<HistoryItem>> = historyStore.items
    val historyLoaded: StateFlow<Boolean> = historyStore.loaded

    fun warmUp() {
        Thread {
            runCatching { kotlinx.coroutines.runBlocking { historyStore.load() } }
            runCatching { kotlinx.coroutines.runBlocking { ensureEngine() } }
            maybeRefreshExtractor()
        }.start()
    }

    /** yt-dlp breaks as sites change; refresh weekly so first pulls keep working. */
    private fun maybeRefreshExtractor() {
        if (_engine.value !is EngineState.Ready) return
        val prefs = appContext.getSharedPreferences("engine", Context.MODE_PRIVATE)
        val now = System.currentTimeMillis()
        if (now - prefs.getLong("extractorCheckedAt", 0L) < 7L * 24 * 60 * 60 * 1000) return
        prefs.edit().putLong("extractorCheckedAt", now).apply()
        runCatching { kotlinx.coroutines.runBlocking { updateEngine() } }
    }

    suspend fun ensureEngine(force: Boolean = false) {
        engineMutex.withLock {
            if (initialized && !force) return
            initialized = false
            _engine.value = EngineState.Preparing
            runCatching {
                withContext(Dispatchers.IO) {
                    YoutubeDL.init(appContext)
                    FFmpeg.getInstance().init(appContext)
                }
            }.onSuccess {
                initialized = true
                _engine.value = EngineState.Ready
            }.onFailure {
                Log.e(TAG, "engine init failed", it)
                _engine.value = EngineState.Error(it.message ?: "The download engine didn't start.")
            }
        }
    }

    fun retryEngine() {
        Thread {
            runCatching { kotlinx.coroutines.runBlocking { ensureEngine(force = true) } }
        }.start()
    }

    suspend fun probe(url: String): MediaInfo? {
        if (Urls.isSpotify(url)) return Spotify.lookup(url)
        ensureEngine()
        if (_engine.value !is EngineState.Ready) return null
        return withContext(Dispatchers.IO) {
            runCatching { YoutubeDL.getInfo(url) }
                .onFailure { Log.w(TAG, "probe failed: ${it.message}") }
                .getOrNull()
                ?.let { info ->
                    MediaInfo(
                        title = info.title ?: info.fulltitle ?: "Untitled",
                        uploader = info.uploader,
                        durationSeconds = info.duration,
                        thumbnailUrl = info.thumbnail,
                        source = Urls.source(url)
                    )
                }
        }
    }

    suspend fun download(request: PullRequest) {
        downloadMutex.withLock {
            ensureEngine()
            if (_engine.value !is EngineState.Ready) {
                _download.value = DownloadState.Failed("The download engine isn't ready.")
                return
            }

            val jobDir = File(appContext.cacheDir, "jobs/${UUID.randomUUID()}").apply { mkdirs() }
            val processId = "pull-${UUID.randomUUID()}"
            activeProcessId = processId
            _download.value = DownloadState.Running(
                title = request.info?.title,
                format = request.format,
                percent = 0f,
                etaSeconds = 0,
                line = null
            )

            try {
                val resolved = if (Urls.isSpotify(request.url) && request.info == null) {
                    request.copy(info = Spotify.lookup(request.url))
                } else request
                val ytRequest = buildRequest(resolved, jobDir)
                YoutubeDL.execute(ytRequest, processId) { progress, eta, line ->
                    _download.value = DownloadState.Running(
                        title = resolved.info?.title,
                        format = resolved.format,
                        percent = progress.coerceIn(0f, 100f),
                        etaSeconds = eta,
                        line = line
                    )
                }

                val media = jobDir.walkTopDown()
                    .filter { it.isFile }
                    .filter { it.extension.lowercase() in MEDIA_EXTENSIONS }
                    .maxByOrNull { it.length() }
                    ?: error("The download finished, but no media file was found.")

                val extension = media.extension.lowercase()
                val format = if (extension in AUDIO_EXTENSIONS) OutputFormat.AUDIO else OutputFormat.VIDEO
                val title = resolved.info?.title?.takeIf { it.isNotBlank() }
                    ?: media.nameWithoutExtension
                val displayName = "${Format.fileName(title)}.$extension"
                val mime = MediaPublisher.mimeFor(extension)
                val published = MediaPublisher.publish(appContext, media, displayName, mime)
                val id = UUID.randomUUID().toString()
                val thumbPath = if (format == OutputFormat.VIDEO) {
                    Thumbnailer.create(appContext, published.uri, id)
                } else null

                val item = HistoryItem(
                    id = id,
                    title = title,
                    uploader = resolved.info?.uploader,
                    source = resolved.info?.source ?: Urls.source(resolved.url),
                    format = extension.uppercase(),
                    quality = qualityLabel(resolved),
                    fileName = published.fileName,
                    uri = published.uri.toString(),
                    sizeBytes = published.sizeBytes,
                    durationSeconds = resolved.info?.durationSeconds ?: 0,
                    thumbUrl = resolved.info?.thumbnailUrl,
                    thumbPath = thumbPath,
                    createdAt = System.currentTimeMillis()
                )
                historyStore.add(item)
                _download.value = DownloadState.Succeeded(item)
            } catch (e: YoutubeDL.CanceledException) {
                _download.value = DownloadState.Idle
            } catch (e: CancellationException) {
                _download.value = DownloadState.Idle
                throw e
            } catch (e: Exception) {
                Log.e(TAG, "download failed", e)
                _download.value = DownloadState.Failed(Format.friendlyError(e.message))
            } finally {
                activeProcessId = null
                runCatching { jobDir.deleteRecursively() }
            }
        }
    }

    fun cancel() {
        activeProcessId?.let { runCatching { YoutubeDL.destroyProcessById(it) } }
        _download.value = DownloadState.Idle
    }

    fun acknowledge() {
        if (_download.value is DownloadState.Succeeded || _download.value is DownloadState.Failed) {
            _download.value = DownloadState.Idle
        }
    }

    fun engineVersion(): String? = runCatching { YoutubeDL.version(appContext) }.getOrNull()

    suspend fun updateEngine(): YoutubeDL.UpdateStatus? {
        ensureEngine()
        return withContext(Dispatchers.IO) {
            runCatching {
                YoutubeDL.updateYoutubeDL(appContext, YoutubeDL.UpdateChannel.STABLE)
            }.onFailure { Log.w(TAG, "extractor update failed", it) }.getOrNull()
        }
    }

    fun hasCookies(): Boolean = cookiesFile.exists() && cookiesFile.length() > 0

    suspend fun importCookies(uri: Uri): Boolean = withContext(Dispatchers.IO) {
        runCatching {
            appContext.contentResolver.openInputStream(uri)?.use { input ->
                cookiesFile.outputStream().use { output -> input.copyTo(output) }
            } ?: error("Couldn't read that file.")
            cookiesFile.length() > 0
        }.onFailure { Log.w(TAG, "cookie import failed", it) }.getOrDefault(false)
    }

    fun removeCookies() {
        runCatching { cookiesFile.delete() }
    }

    suspend fun deleteItem(item: HistoryItem): Boolean {
        val deleted = MediaPublisher.delete(appContext, item.uri)
        Thumbnailer.delete(item.thumbPath)
        historyStore.remove(item.id)
        return deleted
    }

    suspend fun clearHistory() {
        historyStore.clear()
    }

    fun open(item: HistoryItem): Boolean = MediaPublisher.open(appContext, item)

    fun share(item: HistoryItem): Boolean = MediaPublisher.share(appContext, item)

    private fun buildRequest(request: PullRequest, dir: File): YoutubeDLRequest {
        val target = if (Urls.isSpotify(request.url)) {
            val info = request.info ?: error("Couldn't read that Spotify track.")
            "ytsearch1:${Spotify.query(info)}"
        } else {
            request.url
        }
        val req = YoutubeDLRequest(target)
        req.addOption("--no-playlist")
        req.addOption("--newline")
        req.addOption("--no-mtime")
        req.addOption("-o", File(dir, "%(title).80B.%(ext)s").absolutePath)
        if (hasCookies()) req.addOption("--cookies", cookiesFile.absolutePath)

        when (request.format) {
            OutputFormat.VIDEO -> {
                val height = request.quality.filter { it.isDigit() }.toIntOrNull()
                val format = if (height == null) {
                    "bv*[ext=mp4]+ba[ext=m4a]/b[ext=mp4]/bv*+ba/b"
                } else {
                    "bv*[height<=$height][ext=mp4]+ba[ext=m4a]/" +
                        "b[height<=$height][ext=mp4]/bv*[height<=$height]+ba/b[height<=$height]/b"
                }
                req.addOption("-f", format)
                req.addOption("--merge-output-format", "mp4")
            }

            OutputFormat.AUDIO -> {
                req.addOption("-f", "ba/b")
                req.addOption("-x")
                req.addOption("--audio-format", "mp3")
                req.addOption("--audio-quality", "${request.quality}K")
            }
        }
        return req
    }

    private fun qualityLabel(request: PullRequest): String = when (request.format) {
        OutputFormat.VIDEO -> request.quality
        OutputFormat.AUDIO -> "${request.quality} kbps"
    }

    private val MEDIA_EXTENSIONS = setOf("mp4", "mkv", "webm", "mp3", "m4a", "opus", "ogg")
    private val AUDIO_EXTENSIONS = setOf("mp3", "m4a", "opus", "ogg")
}
