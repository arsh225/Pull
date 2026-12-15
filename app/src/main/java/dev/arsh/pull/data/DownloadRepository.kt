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

    @Volatile
    private var photoCancelled = false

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
        if (Urls.isInstagramPost(url)) {
            return withContext(Dispatchers.IO) { InstagramPhoto.lookup(url, cookiesFile) }
        }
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
            photoCancelled = false
            if (request.format != OutputFormat.PHOTO) {
                ensureEngine()
                if (_engine.value !is EngineState.Ready) {
                    _download.value = DownloadState.Failed("The download engine isn't ready.")
                    return
                }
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
                val items = if (resolved.format == OutputFormat.PHOTO) {
                    downloadPhotos(resolved, jobDir)
                } else {
                    listOf(downloadMedia(resolved, jobDir, processId))
                }
                if (photoCancelled) {
                    _download.value = DownloadState.Idle
                    return
                }
                items.forEach { historyStore.add(it) }
                _download.value = DownloadState.Succeeded(items.first())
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

    private suspend fun downloadMedia(request: PullRequest, dir: File, processId: String): HistoryItem {
        val ytRequest = buildRequest(request, dir)
        YoutubeDL.execute(ytRequest, processId) { progress, eta, line ->
            _download.value = DownloadState.Running(
                title = request.info?.title,
                format = request.format,
                percent = progress.coerceIn(0f, 100f),
                etaSeconds = eta,
                line = line
            )
        }
        val media = dir.walkTopDown()
            .filter { it.isFile }
            .filter { it.extension.lowercase() in MEDIA_EXTENSIONS }
            .maxByOrNull { it.length() }
            ?: error("The download finished, but no media file was found.")
        return publish(media, request)
    }

    /** Photo posts go through Instagram directly; carousels save every image. */
    private suspend fun downloadPhotos(request: PullRequest, dir: File): List<HistoryItem> {
        val post = withContext(Dispatchers.IO) { InstagramPhoto.fetch(request.url, cookiesFile) }
        val info = request.info ?: MediaInfo(post.title, post.uploader, 0, post.thumbnail, "Instagram")
        val files = withContext(Dispatchers.IO) {
            InstagramPhoto.download(
                post = post,
                dir = dir,
                onProgress = { percent ->
                    _download.value = DownloadState.Running(
                        title = info.title,
                        format = OutputFormat.PHOTO,
                        percent = percent,
                        etaSeconds = 0,
                        line = "[download] photo"
                    )
                },
                isCancelled = { photoCancelled }
            )
        }
        if (photoCancelled) return emptyList()
        return withContext(Dispatchers.IO) {
            files.mapIndexed { index, file ->
                val title = if (index == 0) post.title else "${post.title} ${index + 1}"
                publish(file, request, title = title, info = info)
            }
        }
    }

    private fun publish(
        file: File,
        request: PullRequest,
        title: String? = null,
        info: MediaInfo? = null
    ): HistoryItem {
        val meta = info ?: request.info
        val extension = file.extension.lowercase()
        val isImage = extension in IMAGE_EXTENSIONS
        val id = UUID.randomUUID().toString()
        val resolvedTitle = title
            ?: meta?.title?.takeIf { it.isNotBlank() }
            ?: file.nameWithoutExtension
        val displayName = "${Format.fileName(resolvedTitle)}.$extension"
        val published = MediaPublisher.publish(appContext, file, displayName, MediaPublisher.mimeFor(extension))
        return HistoryItem(
            id = id,
            title = resolvedTitle,
            uploader = meta?.uploader,
            source = meta?.source ?: Urls.source(request.url),
            format = extension.uppercase(),
            quality = qualityLabel(request),
            fileName = published.fileName,
            uri = published.uri.toString(),
            sizeBytes = published.sizeBytes,
            durationSeconds = meta?.durationSeconds ?: 0,
            thumbUrl = meta?.thumbnailUrl,
            thumbPath = if (!isImage && extension !in AUDIO_EXTENSIONS) {
                Thumbnailer.create(appContext, published.uri, id)
            } else null,
            createdAt = System.currentTimeMillis()
        )
    }

    fun cancel() {
        photoCancelled = true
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

            // Photo posts never reach yt-dlp; InstagramPhoto fetches them itself.
            OutputFormat.PHOTO -> Unit
        }
        return req
    }

    private fun qualityLabel(request: PullRequest): String = when (request.format) {
        OutputFormat.VIDEO -> request.quality
        OutputFormat.AUDIO -> "${request.quality} kbps"
        OutputFormat.PHOTO -> "Original"
    }

    private val MEDIA_EXTENSIONS =
        setOf("mp4", "mkv", "webm", "mp3", "m4a", "opus", "ogg", "jpg", "jpeg", "png", "webp")
    private val AUDIO_EXTENSIONS = setOf("mp3", "m4a", "opus", "ogg")
    private val IMAGE_EXTENSIONS = setOf("jpg", "jpeg", "png", "webp")
}
