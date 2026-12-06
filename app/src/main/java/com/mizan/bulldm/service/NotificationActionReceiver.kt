package com.mizan.bulldm.service

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import com.mizan.bulldm.data.DownloadController
import dagger.hilt.android.AndroidEntryPoint
import javax.inject.Inject

@AndroidEntryPoint
class NotificationActionReceiver : BroadcastReceiver() {
    @Inject
    lateinit var downloadController: DownloadController

    override fun onReceive(context: Context, intent: Intent) {
        val downloadId = intent.getStringExtra(EXTRA_DOWNLOAD_ID)
        when (intent.action) {
            ACTION_PAUSE -> if (downloadId != null) downloadController.pause(downloadId)
            ACTION_CANCEL -> if (downloadId != null) downloadController.cancel(downloadId)
            ACTION_PAUSE_ALL -> downloadController.pauseAll()
        }
    }

    companion object {
        const val ACTION_PAUSE = "com.mizan.bulldm.action.PAUSE"
        const val ACTION_CANCEL = "com.mizan.bulldm.action.CANCEL"
        const val ACTION_PAUSE_ALL = "com.mizan.bulldm.action.PAUSE_ALL"
        const val EXTRA_DOWNLOAD_ID = "extra_download_id"
    }
}
