package com.mizan.bulldm.engine

import com.mizan.bulldm.core.model.AppSettings
import java.time.DayOfWeek
import java.time.LocalTime
import java.time.ZonedDateTime

object ScheduleWindowCalculator {
    fun isWithinWindow(settings: AppSettings, now: ZonedDateTime = ZonedDateTime.now()): Boolean {
        if (!settings.scheduleEnabled || settings.scheduleDays.isEmpty()) return false
        val start = LocalTime.of(settings.scheduleStartHour, settings.scheduleStartMinute)
        val end = LocalTime.of(settings.scheduleEndHour, settings.scheduleEndMinute)
        if (start == end) return false

        val localTime = now.toLocalTime()
        return if (start.isBefore(end)) {
            now.dayOfWeek in settings.scheduleDays && !localTime.isBefore(start) && localTime.isBefore(end)
        } else {
            val todayStartsWindow = now.dayOfWeek in settings.scheduleDays && !localTime.isBefore(start)
            val yesterdayContinues = now.minusDays(1).dayOfWeek in settings.scheduleDays && localTime.isBefore(end)
            todayStartsWindow || yesterdayContinues
        }
    }

    fun nextWindowStart(
        settings: AppSettings,
        now: ZonedDateTime = ZonedDateTime.now(),
    ): ZonedDateTime? {
        if (!settings.scheduleEnabled || settings.scheduleDays.isEmpty()) return null
        val start = LocalTime.of(settings.scheduleStartHour, settings.scheduleStartMinute)
        val end = LocalTime.of(settings.scheduleEndHour, settings.scheduleEndMinute)
        if (start == end) return null

        val baseDate = now.toLocalDate()
        for (offset in 0L..7L) {
            val date = baseDate.plusDays(offset)
            if (date.dayOfWeek in settings.scheduleDays) {
                val candidate = date.atTime(start).atZone(now.zone)
                if (candidate.isAfter(now)) {
                    return candidate
                }
            }
        }
        return null
    }

    fun nextWindowEnd(
        settings: AppSettings,
        now: ZonedDateTime = ZonedDateTime.now(),
    ): ZonedDateTime? {
        if (!settings.scheduleEnabled || settings.scheduleDays.isEmpty()) return null
        val start = LocalTime.of(settings.scheduleStartHour, settings.scheduleStartMinute)
        val end = LocalTime.of(settings.scheduleEndHour, settings.scheduleEndMinute)
        if (start == end) return null

        val localTime = now.toLocalTime()
        if (isWithinWindow(settings, now)) {
            val endDate = if (start.isBefore(end)) {
                now.toLocalDate()
            } else if (!localTime.isBefore(start)) {
                now.toLocalDate().plusDays(1)
            } else {
                now.toLocalDate()
            }
            return endDate.atTime(end).atZone(now.zone)
        }

        val nextStart = nextWindowStart(settings, now) ?: return null
        val endDate = if (start.isBefore(end)) {
            nextStart.toLocalDate()
        } else {
            nextStart.toLocalDate().plusDays(1)
        }
        return endDate.atTime(end).atZone(now.zone)
    }
}
