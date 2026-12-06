package com.mizan.bulldm.service

import android.Manifest
import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import androidx.core.content.ContextCompat
import com.mizan.bulldm.MainActivity
import com.mizan.bulldm.R
import com.mizan.bulldm.core.model.DownloadStatus
import com.mizan.bulldm.core.model.DownloadTask
import com.mizan.bulldm.core.model.LiveProgress
import com.mizan.bulldm.core.storage.StorageManager
import com.mizan.bulldm.core.util.Formatters
import dagger.hilt.android.qualifiers.ApplicationContext
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class NotificationHelper @Inject constructor(
    @param:ApplicationContext private val context: Context,
    private val storageManager: StorageManager,
) {
    companion object {
        const val CHANNEL_ACTIVE = "downloads_active"
        const val CHANNEL_COMPLETE = "downloads_complete"
        const val CHANNEL_ERROR = "downloads_error"

        const val SUMMARY_NOTIFICATION_ID = 1
        private const val GROUP_ACTIVE = "bulldm_active"
        private const val TIMEOUT_NOTIFICATION_ID = 2
        private const val BOOT_NOTIFICATION_ID = 3
        private const val SCHEDULE_READY_NOTIFICATION_ID = 4
        private const val MAX_PER_DOWNLOAD_NOTIFICATIONS = 5
    }

    private val notificationManager = NotificationManagerCompat.from(context)

    fun ensureChannels() {
        val manager = context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
        val channels = listOf(
            NotificationChannel(
                CHANNEL_ACTIVE,
                context.getString(R.string.channel_downloads_active),
                NotificationManager.IMPORTANCE_LOW,
            ).apply {
                setShowBadge(false)
            },
            NotificationChannel(
                CHANNEL_COMPLETE,
                context.getString(R.string.channel_downloads_complete),
                NotificationManager.IMPORTANCE_DEFAULT,
            ),
            NotificationChannel(
                CHANNEL_ERROR,
                context.getString(R.string.channel_downloads_error),
                NotificationManager.IMPORTANCE_DEFAULT,
            ),
        )
        manager.createNotificationChannels(channels)
    }

    fun buildSummaryNotification(
        activeTasks: List<DownloadTask>,
        liveProgress: Map<String, LiveProgress>,
    ): Notification {
        val count = activeTasks.size.coerceAtLeast(1)
        var totalSpeed = 0L
        var totalDone = 0L
        var totalKnown = 0L
        var hasUnknown = false

        activeTasks.forEach { task ->
            val live = liveProgress[task.id]
            totalSpeed += live?.speedBytesPerSec ?: 0L
            totalDone += live?.downloadedBytes ?: task.downloadedBytes
            val tTotal = live?.totalBytes ?: task.totalBytes
            if (tTotal > 0L) {
                totalKnown += tTotal
            } else {
                hasUnknown = true
            }
        }

        val speedStr = Formatters.formatSpeed(totalSpeed)
        val overallPercent = if (!hasUnknown && totalKnown > 0L) {
            ((totalDone * 100L) / totalKnown).toInt().coerceIn(0, 100)
        } else {
            -1
        }
        val text = if (overallPercent >= 0) {
            context.getString(R.string.notif_downloading_summary_text, speedStr, overallPercent)
        } else {
            context.getString(R.string.notif_downloading_summary_text_unknown, speedStr)
        }

        val pauseAllIntent = PendingIntent.getBroadcast(
            context,
            SUMMARY_NOTIFICATION_ID,
            Intent(context, NotificationActionReceiver::class.java).apply {
                action = NotificationActionReceiver.ACTION_PAUSE_ALL
            },
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
        )

        val builder = NotificationCompat.Builder(context, CHANNEL_ACTIVE)
            .setSmallIcon(R.drawable.ic_stat_download)
            .setContentTitle(
                context.resources.getQuantityString(
                    R.plurals.notif_downloading_summary_title,
                    count,
                    count,
                ),
            )
            .setContentText(text)
            .setContentIntent(openAppPendingIntent())
            .setOngoing(true)
            .setOnlyAlertOnce(true)
            .setGroup(GROUP_ACTIVE)
            .setGroupSummary(true)
            .addAction(0, context.getString(R.string.action_pause_all), pauseAllIntent)

        if (overallPercent >= 0) {
            builder.setProgress(100, overallPercent, false)
        } else {
            builder.setProgress(0, 0, true)
        }

        return builder.build()
    }

    fun updateActiveNotifications(
        activeTasks: List<DownloadTask>,
        liveProgress: Map<String, LiveProgress>,
        previouslyPostedIds: Set<Int>,
    ): Set<Int> {
        if (!canPostNotifications()) return emptySet()

        val summary = buildSummaryNotification(activeTasks, liveProgress)
        notifySafely(SUMMARY_NOTIFICATION_ID, summary)

        val running = activeTasks
            .filter {
                it.status == DownloadStatus.DOWNLOADING ||
                    it.status == DownloadStatus.CONNECTING ||
                    it.status == DownloadStatus.PROCESSING
            }
            .sortedByDescending { it.createdAt }
            .take(MAX_PER_DOWNLOAD_NOTIFICATIONS)

        val currentIds = mutableSetOf<Int>()
        running.forEach { task ->
            val notifId = notificationIdFor(task.id)
            currentIds.add(notifId)
            val live = liveProgress[task.id]
            val done = live?.downloadedBytes ?: task.downloadedBytes
            val total = live?.totalBytes ?: task.totalBytes
            val speed = live?.speedBytesPerSec ?: 0L

            val contentText = if (total > 0L) {
                val eta = Formatters.formatEta(context, (total - done).coerceAtLeast(0L), speed)
                context.getString(
                    R.string.notif_item_progress_known,
                    Formatters.formatBytes(done),
                    Formatters.formatBytes(total),
                    Formatters.formatSpeed(speed),
                    eta,
                )
            } else {
                context.getString(
                    R.string.notif_item_progress_unknown,
                    Formatters.formatBytes(done),
                    Formatters.formatSpeed(speed),
                )
            }

            val pauseIntent = PendingIntent.getBroadcast(
                context,
                notifId * 10 + 1,
                Intent(context, NotificationActionReceiver::class.java).apply {
                    action = NotificationActionReceiver.ACTION_PAUSE
                    putExtra(NotificationActionReceiver.EXTRA_DOWNLOAD_ID, task.id)
                },
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
            )

            val cancelIntent = PendingIntent.getBroadcast(
                context,
                notifId * 10 + 2,
                Intent(context, NotificationActionReceiver::class.java).apply {
                    action = NotificationActionReceiver.ACTION_CANCEL
                    putExtra(NotificationActionReceiver.EXTRA_DOWNLOAD_ID, task.id)
                },
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
            )

            val builder = NotificationCompat.Builder(context, CHANNEL_ACTIVE)
                .setSmallIcon(R.drawable.ic_stat_download)
                .setContentTitle(task.fileName)
                .setContentText(contentText)
                .setContentIntent(openAppPendingIntent())
                .setOngoing(true)
                .setOnlyAlertOnce(true)
                .setGroup(GROUP_ACTIVE)
                .addAction(0, context.getString(R.string.action_pause), pauseIntent)
                .addAction(0, context.getString(R.string.action_cancel), cancelIntent)

            if (total > 0L) {
                val pct = ((done * 100L) / total).toInt().coerceIn(0, 100)
                builder.setProgress(100, pct, false)
            } else {
                builder.setProgress(0, 0, true)
            }

            notifySafely(notifId, builder.build())
        }

        previouslyPostedIds.forEach { oldId ->
            if (oldId !in currentIds) {
                notificationManager.cancel(oldId)
            }
        }
        return currentIds
    }

    fun cancelActiveNotifications(postedIds: Set<Int>) {
        postedIds.forEach { notificationManager.cancel(it) }
        notificationManager.cancel(SUMMARY_NOTIFICATION_ID)
    }

    fun notifyCompleted(task: DownloadTask) {
        if (!canPostNotifications()) return
        val notifId = notificationIdFor(task.id)
        val shareUri = storageManager.getShareableUri(task.destinationType, task.destinationUri)

        val builder = NotificationCompat.Builder(context, CHANNEL_COMPLETE)
            .setSmallIcon(R.drawable.ic_stat_download)
            .setContentTitle(context.getString(R.string.notif_complete_title))
            .setContentText(task.fileName)
            .setAutoCancel(true)

        if (shareUri != null) {
            val viewIntent = Intent(Intent.ACTION_VIEW).apply {
                setDataAndType(shareUri, task.mimeType ?: "*/*")
                addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
            }
            val viewPending = PendingIntent.getActivity(
                context,
                notifId * 10 + 3,
                viewIntent,
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
            )
            builder.setContentIntent(viewPending)

            val shareIntent = Intent(Intent.ACTION_SEND).apply {
                type = task.mimeType ?: "*/*"
                putExtra(Intent.EXTRA_STREAM, shareUri)
                addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
            }
            val shareChooser = Intent.createChooser(shareIntent, task.fileName)
            val sharePending = PendingIntent.getActivity(
                context,
                notifId * 10 + 4,
                shareChooser,
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
            )
            builder.addAction(0, context.getString(R.string.action_share), sharePending)

            if (storageManager.outputExists(task.destinationType, task.destinationUri)) {
                val folderIntent = storageManager.buildShowInFolderIntents(task).firstOrNull()
                if (folderIntent != null) {
                    val showInFolderPending = PendingIntent.getActivity(
                        context,
                        notifId * 10 + 6,
                        folderIntent,
                        PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
                    )
                    builder.addAction(
                        R.drawable.ic_folder,
                        context.getString(R.string.action_show_in_folder),
                        showInFolderPending,
                    )
                }
            }
        } else {
            builder.setContentIntent(openAppPendingIntent())
        }

        notifySafely(notifId, builder.build())
    }

    fun notifyFailed(task: DownloadTask, reason: String) {
        if (!canPostNotifications()) return
        val notifId = notificationIdFor(task.id)

        val retryServiceIntent = Intent(context, DownloadService::class.java).apply {
            action = DownloadService.ACTION_RETRY
            putExtra(NotificationActionReceiver.EXTRA_DOWNLOAD_ID, task.id)
        }
        val retryPending = PendingIntent.getForegroundService(
            context,
            notifId * 10 + 5,
            retryServiceIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
        )

        val notification = NotificationCompat.Builder(context, CHANNEL_ERROR)
            .setSmallIcon(R.drawable.ic_stat_download)
            .setContentTitle(context.getString(R.string.notif_failed_title))
            .setContentText("${task.fileName} — $reason")
            .setStyle(NotificationCompat.BigTextStyle().bigText("${task.fileName}\n$reason"))
            .setContentIntent(openAppPendingIntent())
            .setAutoCancel(true)
            .addAction(0, context.getString(R.string.action_retry), retryPending)
            .build()

        notifySafely(notifId, notification)
    }

    fun notifyTimedOut() {
        if (!canPostNotifications()) return
        val notification = NotificationCompat.Builder(context, CHANNEL_ERROR)
            .setSmallIcon(R.drawable.ic_stat_download)
            .setContentTitle(context.getString(R.string.notif_timeout_title))
            .setContentIntent(openAppPendingIntent())
            .setAutoCancel(true)
            .build()
        notifySafely(TIMEOUT_NOTIFICATION_ID, notification)
    }

    fun notifyBootInterrupted(count: Int) {
        if (count <= 0 || !canPostNotifications()) return
        val title = context.resources.getQuantityString(
            R.plurals.notif_boot_interrupted,
            count,
            count,
        )
        val notification = NotificationCompat.Builder(context, CHANNEL_ERROR)
            .setSmallIcon(R.drawable.ic_stat_download)
            .setContentTitle(title)
            .setContentIntent(openAppPendingIntent())
            .setAutoCancel(true)
            .build()
        notifySafely(BOOT_NOTIFICATION_ID, notification)
    }

    fun notifyScheduledReady() {
        if (!canPostNotifications()) return
        val notification = NotificationCompat.Builder(context, CHANNEL_ERROR)
            .setSmallIcon(R.drawable.ic_stat_download)
            .setContentTitle(context.getString(R.string.notif_schedule_ready_title))
            .setContentIntent(openAppPendingIntent())
            .setAutoCancel(true)
            .build()
        notifySafely(SCHEDULE_READY_NOTIFICATION_ID, notification)
    }

    private fun openAppPendingIntent(): PendingIntent {
        val intent = Intent(context, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_SINGLE_TOP or Intent.FLAG_ACTIVITY_CLEAR_TOP
        }
        return PendingIntent.getActivity(
            context,
            0,
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
        )
    }

    private fun notificationIdFor(downloadId: String): Int {
        return (downloadId.hashCode() and 0x7FFFFFFF).coerceAtLeast(100)
    }

    private fun notifySafely(id: Int, notification: Notification) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU &&
            ContextCompat.checkSelfPermission(
                context,
                Manifest.permission.POST_NOTIFICATIONS,
            ) != PackageManager.PERMISSION_GRANTED
        ) {
            return
        }
        notificationManager.notify(id, notification)
    }

    private fun canPostNotifications(): Boolean {
        return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            ContextCompat.checkSelfPermission(
                context,
                Manifest.permission.POST_NOTIFICATIONS,
            ) == PackageManager.PERMISSION_GRANTED
        } else {
            notificationManager.areNotificationsEnabled()
        }
    }
}
