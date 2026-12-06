package com.mizan.bulldm.service

import android.app.AlarmManager
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import androidx.core.content.ContextCompat
import com.mizan.bulldm.core.datastore.SettingsRepository
import com.mizan.bulldm.data.DownloadRepository
import com.mizan.bulldm.di.IoDispatcher
import com.mizan.bulldm.engine.DownloadScheduler
import dagger.hilt.android.AndroidEntryPoint
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch
import javax.inject.Inject

@AndroidEntryPoint
class ScheduleAlarmReceiver : BroadcastReceiver() {
    @Inject
    lateinit var repository: DownloadRepository

    @Inject
    lateinit var settingsRepository: SettingsRepository

    @Inject
    lateinit var scheduler: DownloadScheduler

    @Inject
    lateinit var scheduleAlarmManager: ScheduleAlarmManager

    @Inject
    lateinit var notificationHelper: NotificationHelper

    @Inject
    @IoDispatcher
    lateinit var ioDispatcher: CoroutineDispatcher

    override fun onReceive(context: Context, intent: Intent) {
        val action = intent.action ?: return
        val pendingResult = goAsync()
        CoroutineScope(SupervisorJob() + ioDispatcher).launch {
            try {
                when (action) {
                    ACTION_WINDOW_START -> handleWindowStart(context)
                    ACTION_WINDOW_END -> handleWindowEnd()
                    Intent.ACTION_TIMEZONE_CHANGED,
                    Intent.ACTION_TIME_CHANGED,
                    AlarmManager.ACTION_SCHEDULE_EXACT_ALARM_PERMISSION_STATE_CHANGED -> {
                        scheduleAlarmManager.rearmAlarms()
                    }
                }
            } finally {
                pendingResult.finish()
            }
        }
    }

    private suspend fun handleWindowStart(context: Context) {
        val settings = settingsRepository.getSettings()
        if (!settings.scheduleEnabled) {
            scheduleAlarmManager.rearmAlarms()
            return
        }
        settingsRepository.setScheduleWindowActive(true)
        val moved = repository.startScheduledDownloads()
        if (moved > 0) {
            val serviceIntent = Intent(context, DownloadService::class.java).apply {
                action = DownloadService.ACTION_START_OR_KICK
            }
            try {
                ContextCompat.startForegroundService(context, serviceIntent)
                scheduler.kick()
            } catch (_: Exception) {
                // Background foreground-service start may be denied when exact alarm isn't granted.
                notificationHelper.notifyScheduledReady()
            }
        }
        scheduleAlarmManager.rearmAlarms()
    }

    private suspend fun handleWindowEnd() {
        val settings = settingsRepository.getSettings()
        settingsRepository.setScheduleWindowActive(false)
        if (settings.scheduleStopAtEnd) {
            scheduler.pauseForScheduleEnd()
        } else {
            repository.clearStartedBySchedule()
        }
        scheduleAlarmManager.rearmAlarms()
    }

    companion object {
        const val ACTION_WINDOW_START = "com.mizan.bulldm.action.SCHEDULE_WINDOW_START"
        const val ACTION_WINDOW_END = "com.mizan.bulldm.action.SCHEDULE_WINDOW_END"
    }
}
