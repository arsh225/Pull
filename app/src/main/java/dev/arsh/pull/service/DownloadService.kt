package dev.arsh.pull.service

import android.annotation.SuppressLint
import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.app.Service
import android.content.Context
import android.content.Intent
import android.content.pm.ServiceInfo
import android.os.Build
import android.os.IBinder
import android.os.PowerManager
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import androidx.core.content.ContextCompat
import dev.arsh.pull.MainActivity
import dev.arsh.pull.R
import dev.arsh.pull.data.DownloadRepository
import dev.arsh.pull.data.DownloadState
import dev.arsh.pull.data.MediaInfo
import dev.arsh.pull.data.OutputFormat
import dev.arsh.pull.data.PullRequest
import dev.arsh.pull.util.Format
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.launch

class DownloadService : Service() {

    companion object {
        private const val ACTION_START = "dev.arsh.pull.START"
        private const val ACTION_CANCEL = "dev.arsh.pull.CANCEL"
        private const val EXTRA_URL = "url"
        private const val EXTRA_FORMAT = "format"
        private const val EXTRA_QUALITY = "quality"
        private const val EXTRA_TITLE = "title"
        private const val EXTRA_UPLOADER = "uploader"
        private const val EXTRA_DURATION = "duration"
        private const val EXTRA_THUMB = "thumb"
        private const val EXTRA_SOURCE = "source"

        const val CHANNEL_ID = "downloads"
        private const val PROGRESS_ID = 4101
        private const val DONE_ID = 4102
        private const val FAIL_ID = 4103

        fun start(
            context: Context,
            url: String,
            format: OutputFormat,
            quality: String,
            info: MediaInfo?
        ) {
            val intent = Intent(context, DownloadService::class.java).apply {
                action = ACTION_START
                putExtra(EXTRA_URL, url)
                putExtra(EXTRA_FORMAT, format.name)
                putExtra(EXTRA_QUALITY, quality)
                putExtra(EXTRA_TITLE, info?.title)
                putExtra(EXTRA_UPLOADER, info?.uploader)
                putExtra(EXTRA_DURATION, info?.durationSeconds ?: 0)
                putExtra(EXTRA_THUMB, info?.thumbnailUrl)
                putExtra(EXTRA_SOURCE, info?.source)
            }
            ContextCompat.startForegroundService(context, intent)
        }

        fun cancel(context: Context) {
            val intent = Intent(context, DownloadService::class.java).apply { action = ACTION_CANCEL }
            runCatching { context.startService(intent) }
        }

        fun createChannel(context: Context) {
            if (Build.VERSION.SDK_INT < Build.VERSION_CODES.O) return
            val channel = NotificationChannel(
                CHANNEL_ID,
                context.getString(R.string.channel_downloads),
                NotificationManager.IMPORTANCE_LOW
            ).apply {
                description = context.getString(R.string.channel_downloads_desc)
                setShowBadge(false)
            }
            context.getSystemService(NotificationManager::class.java)?.createNotificationChannel(channel)
        }
    }

    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
    private val repo by lazy { DownloadRepository.get(this) }
    private var running = false
    private var watcher: Job? = null
    private var wakeLock: PowerManager.WakeLock? = null

    override fun onBind(intent: Intent?): IBinder? = null

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        when (intent?.action) {
            ACTION_CANCEL -> {
                repo.cancel()
                finish()
                return START_NOT_STICKY
            }

            ACTION_START -> {
                if (running) return START_NOT_STICKY
                val request = intent.toRequest()
                if (request == null) {
                    finish()
                    return START_NOT_STICKY
                }
                running = true
                startForegroundNow(request, 0f, null)
                acquireWakeLock()
                watcher = scope.launch {
                    repo.download.collect { state ->
                        if (state is DownloadState.Running) updateProgress(request, state)
                    }
                }
                scope.launch {
                    try {
                        repo.download(request)
                        when (val state = repo.download.value) {
                            is DownloadState.Succeeded -> notifyDone(state.item.fileName)
                            is DownloadState.Failed -> notifyFailed(state.message)
                            else -> Unit
                        }
                    } finally {
                        watcher?.cancel()
                        releaseWakeLock()
                        running = false
                        finish()
                    }
                }
            }
        }
        return START_NOT_STICKY
    }

    private fun Intent.toRequest(): PullRequest? {
        val url = getStringExtra(EXTRA_URL) ?: return null
        val format = runCatching { OutputFormat.valueOf(getStringExtra(EXTRA_FORMAT) ?: "") }
            .getOrDefault(OutputFormat.VIDEO)
        val quality = getStringExtra(EXTRA_QUALITY) ?: "Best"
        val title = getStringExtra(EXTRA_TITLE)
        val info = title?.let {
            MediaInfo(
                title = it,
                uploader = getStringExtra(EXTRA_UPLOADER),
                durationSeconds = getIntExtra(EXTRA_DURATION, 0),
                thumbnailUrl = getStringExtra(EXTRA_THUMB),
                source = getStringExtra(EXTRA_SOURCE) ?: "Link"
            )
        }
        return PullRequest(url, format, quality, info)
    }

    private fun startForegroundNow(request: PullRequest, percent: Float, line: String?) {
        val notification = progressNotification(request, percent, line)
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.UPSIDE_DOWN_CAKE) {
            startForeground(PROGRESS_ID, notification, ServiceInfo.FOREGROUND_SERVICE_TYPE_DATA_SYNC)
        } else {
            startForeground(PROGRESS_ID, notification)
        }
    }

    private fun updateProgress(request: PullRequest, state: DownloadState.Running) {
        val manager = getSystemService(NotificationManager::class.java) ?: return
        runCatching { manager.notify(PROGRESS_ID, progressNotification(request, state.percent, state.line)) }
    }

    private fun progressNotification(
        request: PullRequest,
        percent: Float,
        line: String?
    ): Notification {
        val title = request.info?.title?.takeIf { it.isNotBlank() }
            ?: "Pulling ${request.format.label.lowercase()}…"
        val stage = Format.stage(line)
        val detail = if (percent > 0f) {
            "${percent.toInt()}% · $stage"
        } else stage

        val cancelIntent = PendingIntent.getService(
            this,
            1,
            Intent(this, DownloadService::class.java).setAction(ACTION_CANCEL),
            PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT
        )
        val openIntent = PendingIntent.getActivity(
            this,
            2,
            Intent(this, MainActivity::class.java),
            PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT
        )

        return NotificationCompat.Builder(this, CHANNEL_ID)
            .setSmallIcon(R.drawable.ic_notification)
            .setContentTitle(title)
            .setContentText(detail)
            .setProgress(100, percent.toInt().coerceIn(0, 100), percent <= 0f)
            .setOngoing(true)
            .setOnlyAlertOnce(true)
            .setSilent(true)
            .setContentIntent(openIntent)
            .addAction(R.drawable.ic_notification, "Cancel", cancelIntent)
            .setForegroundServiceBehavior(NotificationCompat.FOREGROUND_SERVICE_IMMEDIATE)
            .build()
    }

    @SuppressLint("MissingPermission")
    private fun notifyDone(fileName: String) {
        if (!NotificationManagerCompat.from(this).areNotificationsEnabled()) return
        val openIntent = PendingIntent.getActivity(
            this,
            3,
            Intent(this, MainActivity::class.java),
            PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT
        )
        val notification = NotificationCompat.Builder(this, CHANNEL_ID)
            .setSmallIcon(R.drawable.ic_notification)
            .setContentTitle("Saved to Downloads/Pull")
            .setContentText(fileName)
            .setStyle(NotificationCompat.BigTextStyle().bigText(fileName))
            .setAutoCancel(true)
            .setContentIntent(openIntent)
            .build()
        NotificationManagerCompat.from(this).notify(DONE_ID, notification)
    }

    @SuppressLint("MissingPermission")
    private fun notifyFailed(message: String) {
        if (!NotificationManagerCompat.from(this).areNotificationsEnabled()) return
        val openIntent = PendingIntent.getActivity(
            this,
            4,
            Intent(this, MainActivity::class.java),
            PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT
        )
        val notification = NotificationCompat.Builder(this, CHANNEL_ID)
            .setSmallIcon(R.drawable.ic_notification)
            .setContentTitle("Pull failed")
            .setContentText(message)
            .setStyle(NotificationCompat.BigTextStyle().bigText(message))
            .setAutoCancel(true)
            .setContentIntent(openIntent)
            .build()
        NotificationManagerCompat.from(this).notify(FAIL_ID, notification)
    }

    private fun acquireWakeLock() {
        runCatching {
            val power = getSystemService(PowerManager::class.java) ?: return
            wakeLock = power.newWakeLock(PowerManager.PARTIAL_WAKE_LOCK, "Pull:download").apply {
                setReferenceCounted(false)
                acquire(2 * 60 * 60 * 1000L)
            }
        }
    }

    private fun releaseWakeLock() {
        runCatching { wakeLock?.takeIf { it.isHeld }?.release() }
        wakeLock = null
    }

    private fun finish() {
        stopForeground(STOP_FOREGROUND_REMOVE)
        stopSelf()
    }

    override fun onDestroy() {
        if (repo.download.value is DownloadState.Running) repo.cancel()
        watcher?.cancel()
        releaseWakeLock()
        scope.cancel()
        super.onDestroy()
    }
}
