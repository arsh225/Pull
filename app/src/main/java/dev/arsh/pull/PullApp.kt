package dev.arsh.pull

import android.app.Application
import dev.arsh.pull.data.DownloadRepository
import dev.arsh.pull.service.DownloadService

class PullApp : Application() {

    override fun onCreate() {
        super.onCreate()
        DownloadService.createChannel(this)
        DownloadRepository.get(this).warmUp()
    }
}
