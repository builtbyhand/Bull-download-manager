package com.mizan.bulldm.service

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import com.mizan.bulldm.core.model.DownloadStatus
import com.mizan.bulldm.core.storage.StorageManager
import com.mizan.bulldm.data.DownloadController
import com.mizan.bulldm.data.DownloadRepository
import com.mizan.bulldm.di.IoDispatcher
import dagger.hilt.android.AndroidEntryPoint
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.launch
import javax.inject.Inject

@AndroidEntryPoint
class NotificationActionReceiver : BroadcastReceiver() {
    @Inject
    lateinit var downloadController: DownloadController

    @Inject
    lateinit var downloadRepository: DownloadRepository

    @Inject
    lateinit var storageManager: StorageManager

    @Inject
    @IoDispatcher
    lateinit var ioDispatcher: CoroutineDispatcher

    override fun onReceive(context: Context, intent: Intent) {
        val downloadId = intent.getStringExtra(EXTRA_DOWNLOAD_ID)
        when (intent.action) {
            ACTION_PAUSE -> if (downloadId != null) downloadController.pause(downloadId)
            ACTION_CANCEL -> if (downloadId != null) downloadController.cancel(downloadId)
            ACTION_PAUSE_ALL -> downloadController.pauseAll()
            ACTION_SHOW_IN_FOLDER -> if (downloadId != null) {
                val pendingResult = goAsync()
                CoroutineScope(ioDispatcher).launch {
                    try {
                        val task = downloadRepository.getById(downloadId)
                        if (task != null &&
                            task.status == DownloadStatus.COMPLETED &&
                            storageManager.outputExists(task.destinationType, task.destinationUri)
                        ) {
                            storageManager.launchShowInFolder(context, task, newTask = true)
                        }
                    } finally {
                        pendingResult.finish()
                    }
                }
            }
        }
    }

    companion object {
        const val ACTION_PAUSE = "com.mizan.bulldm.action.PAUSE"
        const val ACTION_CANCEL = "com.mizan.bulldm.action.CANCEL"
        const val ACTION_PAUSE_ALL = "com.mizan.bulldm.action.PAUSE_ALL"
        const val ACTION_SHOW_IN_FOLDER = "com.mizan.bulldm.action.SHOW_IN_FOLDER"
        const val EXTRA_DOWNLOAD_ID = "extra_download_id"
    }
}
