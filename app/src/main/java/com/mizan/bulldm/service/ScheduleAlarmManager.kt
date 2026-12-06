package com.mizan.bulldm.service

import android.app.AlarmManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.os.Build
import com.mizan.bulldm.core.datastore.SettingsRepository
import com.mizan.bulldm.engine.ScheduleWindowCalculator
import dagger.hilt.android.qualifiers.ApplicationContext
import java.time.ZonedDateTime
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class ScheduleAlarmManager @Inject constructor(
    @param:ApplicationContext private val context: Context,
    private val settingsRepository: SettingsRepository,
) {
    private val alarmManager: AlarmManager
        get() = context.getSystemService(Context.ALARM_SERVICE) as AlarmManager

    fun canScheduleExactAlarms(): Boolean {
        return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            alarmManager.canScheduleExactAlarms()
        } else {
            true
        }
    }

    suspend fun rearmAlarms() {
        cancelAlarm(REQUEST_START, ScheduleAlarmReceiver.ACTION_WINDOW_START)
        cancelAlarm(REQUEST_END, ScheduleAlarmReceiver.ACTION_WINDOW_END)

        val settings = settingsRepository.getSettings()
        if (!settings.scheduleEnabled || settings.scheduleDays.isEmpty()) {
            if (settings.scheduleWindowActive) {
                settingsRepository.setScheduleWindowActive(false)
            }
            return
        }

        val now = ZonedDateTime.now()
        val inWindow = ScheduleWindowCalculator.isWithinWindow(settings, now)
        if (settings.scheduleWindowActive != inWindow) {
            settingsRepository.setScheduleWindowActive(inWindow)
        }

        ScheduleWindowCalculator.nextWindowStart(settings, now)?.let { startAt ->
            scheduleAlarm(
                requestCode = REQUEST_START,
                action = ScheduleAlarmReceiver.ACTION_WINDOW_START,
                triggerAtMillis = startAt.toInstant().toEpochMilli(),
            )
        }

        ScheduleWindowCalculator.nextWindowEnd(settings, now)?.let { endAt ->
            scheduleAlarm(
                requestCode = REQUEST_END,
                action = ScheduleAlarmReceiver.ACTION_WINDOW_END,
                triggerAtMillis = endAt.toInstant().toEpochMilli(),
            )
        }
    }

    private fun scheduleAlarm(requestCode: Int, action: String, triggerAtMillis: Long) {
        val pending = buildPendingIntent(requestCode, action)
        if (canScheduleExactAlarms()) {
            alarmManager.setExactAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, triggerAtMillis, pending)
        } else {
            alarmManager.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, triggerAtMillis, pending)
        }
    }

    private fun cancelAlarm(requestCode: Int, action: String) {
        alarmManager.cancel(buildPendingIntent(requestCode, action))
    }

    private fun buildPendingIntent(requestCode: Int, action: String): PendingIntent {
        val intent = Intent(context, ScheduleAlarmReceiver::class.java).apply {
            this.action = action
        }
        return PendingIntent.getBroadcast(
            context,
            requestCode,
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
        )
    }

    companion object {
        private const val REQUEST_START = 7001
        private const val REQUEST_END = 7002
    }
}
