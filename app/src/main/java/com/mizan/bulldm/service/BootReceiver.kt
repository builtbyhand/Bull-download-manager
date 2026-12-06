package com.mizan.bulldm.service

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import com.mizan.bulldm.core.model.DownloadStatus
import com.mizan.bulldm.data.DownloadRepository
import com.mizan.bulldm.di.IoDispatcher
import dagger.hilt.android.AndroidEntryPoint
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch
import javax.inject.Inject

@AndroidEntryPoint
class BootReceiver : BroadcastReceiver() {
    @Inject
    lateinit var repository: DownloadRepository

    @Inject
    lateinit var notificationHelper: NotificationHelper

    @Inject
    lateinit var scheduleAlarmManager: ScheduleAlarmManager

    @Inject
    @IoDispatcher
    lateinit var ioDispatcher: CoroutineDispatcher

    override fun onReceive(context: Context, intent: Intent) {
        if (intent.action != Intent.ACTION_BOOT_COMPLETED) return

        val pendingResult = goAsync()
        CoroutineScope(SupervisorJob() + ioDispatcher).launch {
            try {
                notificationHelper.ensureChannels()
                val interruptedCount = repository.updateStatusesBulk(
                    oldStatuses = listOf(
                        DownloadStatus.QUEUED,
                        DownloadStatus.CONNECTING,
                        DownloadStatus.DOWNLOADING,
                        DownloadStatus.WAITING_NETWORK,
                        DownloadStatus.WAITING_WIFI,
                        DownloadStatus.PROCESSING,
                    ),
                    newStatus = DownloadStatus.PAUSED,
                )
                if (interruptedCount > 0) {
                    notificationHelper.notifyBootInterrupted(interruptedCount)
                }
                scheduleAlarmManager.rearmAlarms()
            } finally {
                pendingResult.finish()
            }
        }
    }
}
