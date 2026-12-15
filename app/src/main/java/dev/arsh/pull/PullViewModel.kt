package dev.arsh.pull

import android.app.Application
import android.net.Uri
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.yausername.youtubedl_android.YoutubeDL
import dev.arsh.pull.data.DownloadRepository
import dev.arsh.pull.data.DownloadState
import dev.arsh.pull.data.EngineState
import dev.arsh.pull.data.HistoryItem
import dev.arsh.pull.data.MediaInfo
import dev.arsh.pull.data.OutputFormat
import dev.arsh.pull.data.PullRequest
import dev.arsh.pull.service.DownloadService
import dev.arsh.pull.util.Urls
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

class PullViewModel(app: Application) : AndroidViewModel(app) {

    private val repo = DownloadRepository.get(app)

    private val _url = MutableStateFlow("")
    val url: StateFlow<String> = _url.asStateFlow()

    private val _format = MutableStateFlow(OutputFormat.VIDEO)
    val format: StateFlow<OutputFormat> = _format.asStateFlow()

    val photoSource: StateFlow<Boolean> = _url
        .map { Urls.normalize(it)?.let(Urls::isInstagramPost) == true }
        .stateIn(viewModelScope, SharingStarted.Eagerly, false)

    private val _videoQuality = MutableStateFlow("Best")
    private val _audioQuality = MutableStateFlow("320")

    val quality: StateFlow<String> =
        combine(_format, _videoQuality, _audioQuality) { format, video, audio ->
            when (format) {
                OutputFormat.VIDEO -> video
                OutputFormat.AUDIO -> audio
                OutputFormat.PHOTO -> "Original"
            }
        }.stateIn(viewModelScope, SharingStarted.Eagerly, "Best")

    private val _probe = MutableStateFlow<MediaInfo?>(null)
    val probe: StateFlow<MediaInfo?> = _probe.asStateFlow()

    private val _probing = MutableStateFlow(false)
    val probing: StateFlow<Boolean> = _probing.asStateFlow()

    private val _probeFailed = MutableStateFlow(false)
    val probeFailed: StateFlow<Boolean> = _probeFailed.asStateFlow()

    private val _cookies = MutableStateFlow(repo.hasCookies())
    val cookies: StateFlow<Boolean> = _cookies.asStateFlow()

    private val _version = MutableStateFlow<String?>(null)
    val version: StateFlow<String?> = _version.asStateFlow()

    private val _updating = MutableStateFlow(false)
    val updating: StateFlow<Boolean> = _updating.asStateFlow()

    private val _messages = MutableSharedFlow<String>(extraBufferCapacity = 4)
    val messages = _messages.asSharedFlow()

    val engine: StateFlow<EngineState> = repo.engine
    val download: StateFlow<DownloadState> = repo.download
    val history: StateFlow<List<HistoryItem>> = repo.history

    private var probeJob: Job? = null
    private var lastRequest: PullRequest? = null

    init {
        viewModelScope.launch {
            repo.engine.collect { state ->
                if (state is EngineState.Ready) _version.value = repo.engineVersion()
            }
        }
    }

    fun onUrlChange(value: String) {
        _url.value = value.take(600)
        scheduleProbe()
    }

    fun prefill(value: String) {
        _url.value = Urls.extract(value) ?: value.trim().take(600)
        scheduleProbe(immediate = true)
    }

    fun clearUrl() {
        _url.value = ""
        scheduleProbe()
    }

    private fun scheduleProbe(immediate: Boolean = false) {
        probeJob?.cancel()
        _probe.value = null
        _probeFailed.value = false
        _probing.value = false
        val normalized = Urls.normalize(_url.value)
        if (normalized == null) {
            if (_format.value == OutputFormat.PHOTO) _format.value = OutputFormat.VIDEO
            return
        }
        val photoPost = Urls.isInstagramPost(normalized)
        _format.value = when {
            photoPost -> OutputFormat.PHOTO
            _format.value == OutputFormat.PHOTO -> OutputFormat.VIDEO
            else -> _format.value
        }
        probeJob = viewModelScope.launch {
            if (!immediate) delay(650)
            _probing.value = true
            val info = repo.probe(normalized)
            _probing.value = false
            if (info != null) {
                _probe.value = info
            } else {
                _probeFailed.value = true
            }
        }
    }

    fun selectFormat(format: OutputFormat) {
        _format.value = format
    }

    fun selectQuality(quality: String) {
        when (_format.value) {
            OutputFormat.VIDEO -> _videoQuality.value = quality
            OutputFormat.AUDIO -> _audioQuality.value = quality
            OutputFormat.PHOTO -> Unit
        }
    }

    fun qualityOptions(): List<String> = when (_format.value) {
        OutputFormat.VIDEO -> listOf("Best", "1080p", "720p", "480p", "360p")
        OutputFormat.AUDIO -> listOf("320", "256", "192", "128")
        OutputFormat.PHOTO -> listOf("Original")
    }

    fun buildRequest(): PullRequest? {
        val normalized = Urls.normalize(_url.value)
        if (normalized == null) {
            message("That doesn't look like a YouTube, Instagram, or Spotify link.")
            return null
        }
        return PullRequest(normalized, _format.value, quality.value, _probe.value)
    }

    fun start(request: PullRequest) {
        lastRequest = request
        DownloadService.start(
            getApplication(),
            request.url,
            request.format,
            request.quality,
            request.info
        )
    }

    fun retry() {
        lastRequest?.let(::start)
    }

    fun cancel() {
        DownloadService.cancel(getApplication())
        repo.cancel()
    }

    fun dismiss() {
        repo.acknowledge()
    }

    fun open(item: HistoryItem) {
        if (!repo.open(item)) message("No app on this phone can open that file.")
    }

    fun share(item: HistoryItem) {
        if (!repo.share(item)) message("Couldn't share that file.")
    }

    fun deleteItem(item: HistoryItem) {
        viewModelScope.launch {
            val fileRemoved = repo.deleteItem(item)
            message(
                if (fileRemoved) "Removed from library and deleted the file."
                else "Entry removed. The file was already gone."
            )
        }
    }

    fun clearHistory() {
        viewModelScope.launch {
            repo.clearHistory()
            message("History cleared. Files are still in Downloads/Pull.")
        }
    }

    fun importCookies(uri: Uri) {
        viewModelScope.launch {
            val ok = repo.importCookies(uri)
            _cookies.value = repo.hasCookies()
            message(if (ok) "Cookies imported." else "That file couldn't be read as cookies.")
        }
    }

    fun removeCookies() {
        repo.removeCookies()
        _cookies.value = false
        message("Cookies removed.")
    }

    fun updateEngine() {
        if (_updating.value) return
        viewModelScope.launch {
            _updating.value = true
            val status = repo.updateEngine()
            _updating.value = false
            _version.value = repo.engineVersion()
            message(
                when (status) {
                    YoutubeDL.UpdateStatus.DONE -> "Extractor updated."
                    YoutubeDL.UpdateStatus.ALREADY_UP_TO_DATE -> "Extractor is already up to date."
                    null -> "Extractor update failed. Try again in a minute."
                }
            )
        }
    }

    fun retryEngine() {
        repo.retryEngine()
    }

    private fun message(text: String) {
        _messages.tryEmit(text)
    }

    override fun onCleared() {
        probeJob?.cancel()
        super.onCleared()
    }
}
