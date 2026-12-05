package com.mizan.bulldm.service

import android.content.Intent
import android.content.pm.ServiceInfo
import android.os.Build
import android.os.PowerManager
import androidx.lifecycle.LifecycleService
import androidx.lifecycle.lifecycleScope
import com.mizan.bulldm.R
import com.mizan.bulldm.core.model.DownloadStatus
import com.mizan.bulldm.data.DownloadController
import com.mizan.bulldm.data.DownloadRepository
import com.mizan.bulldm.engine.DownloadScheduler
import com.mizan.bulldm.engine.EngineEvent
import dagger.hilt.android.AndroidEntryPoint
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import kotlinx.coroutines.runBlocking
import javax.inject.Inject

@AndroidEntryPoint
class DownloadService : LifecycleService() {
    @Inject
    lateinit var scheduler: DownloadScheduler

    @Inject
    lateinit var repository: DownloadRepository

    @Inject
    lateinit var controller: DownloadController

    @Inject
    lateinit var notificationHelper: NotificationHelper

    private var wakeLock: PowerManager.WakeLock? = null
    private var postedNotificationIds: Set<Int> = emptySet()
    private var lastNotificationUpdateAt = 0L
    private var observerJob: Job? = null

    override fun onCreate() {
        super.onCreate()
        isRunning = true
        notificationHelper.ensureChannels()

        val initialSummary = notificationHelper.buildSummaryNotification(emptyList(), emptyMap())
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            startForeground(
                NotificationHelper.SUMMARY_NOTIFICATION_ID,
                initialSummary,
                ServiceInfo.FOREGROUND_SERVICE_TYPE_DATA_SYNC,
            )
        } else {
            startForeground(NotificationHelper.SUMMARY_NOTIFICATION_ID, initialSummary)
        }

        val pm = getSystemService(POWER_SERVICE) as PowerManager
        wakeLock = pm.newWakeLock(PowerManager.PARTIAL_WAKE_LOCK, "BullDM:download").apply {
            setReferenceCounted(false)
        }

        startObserving()
    }

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        super.onStartCommand(intent, flags, startId)
        if (intent?.action == ACTION_RETRY) {
            val id = intent.getStringExtra(NotificationActionReceiver.EXTRA_DOWNLOAD_ID)
            if (id != null) {
                controller.retry(id)
            }
        } else {
            scheduler.kick()
        }
        return START_NOT_STICKY
    }

    override fun onTimeout(startId: Int, fgsType: Int) {
        val message = getString(R.string.notif_timeout_paused_message)
        runBlocking {
            scheduler.pauseAll(message)
        }
        releaseWakeLock()
        notificationHelper.cancelActiveNotifications(postedNotificationIds)
        notificationHelper.notifyTimedOut()
        stopForeground(STOP_FOREGROUND_REMOVE)
        stopSelf()
    }

    override fun onDestroy() {
        isRunning = false
        observerJob?.cancel()
        releaseWakeLock()
        notificationHelper.cancelActiveNotifications(postedNotificationIds)
        super.onDestroy()
    }

    private fun startObserving() {
        observerJob = lifecycleScope.launch {
            launch {
                scheduler.isTransferring.collectLatest { transferring ->
                    if (transferring) acquireWakeLock() else releaseWakeLock()
                }
            }

            launch {
                scheduler.events.collect { event ->
                    when (event) {
                        is EngineEvent.Completed -> notificationHelper.notifyCompleted(event.task)
                        is EngineEvent.Failed -> notificationHelper.notifyFailed(event.task, event.reason)
                    }
                }
            }

            launch {
                while (true) {
                    val allTasks = repository.observeAll().first()
                    val pending = allTasks.filter { it.status in pendingStatuses }
                    if (pending.isEmpty() && !scheduler.hasPendingWork()) {
                        stopForeground(STOP_FOREGROUND_REMOVE)
                        stopSelf()
                        break
                    }

                    val now = System.currentTimeMillis()
                    if (now - lastNotificationUpdateAt >= 1_000L) {
                        lastNotificationUpdateAt = now
                        postedNotificationIds = notificationHelper.updateActiveNotifications(
                            activeTasks = pending,
                            liveProgress = scheduler.liveProgress.value,
                            previouslyPostedIds = postedNotificationIds,
                        )
                    }
                    delay(1_000L)
                }
            }
        }
    }

    private fun acquireWakeLock() {
        val lock = wakeLock ?: return
        if (!lock.isHeld) {
            lock.acquire(10 * 60 * 1000L)
        }
    }

    private fun releaseWakeLock() {
        val lock = wakeLock ?: return
        if (lock.isHeld) {
            runCatching { lock.release() }
        }
    }

    companion object {
        const val ACTION_START_OR_KICK = "com.mizan.bulldm.service.START_OR_KICK"
        const val ACTION_RETRY = "com.mizan.bulldm.service.RETRY"

        @Volatile
        var isRunning: Boolean = false
            private set

        private val pendingStatuses = setOf(
            DownloadStatus.QUEUED,
            DownloadStatus.CONNECTING,
            DownloadStatus.DOWNLOADING,
            DownloadStatus.WAITING_NETWORK,
            DownloadStatus.WAITING_WIFI,
            DownloadStatus.PROCESSING,
        )
    }
}
