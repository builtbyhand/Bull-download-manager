package com.mizan.bulldm.core.util

import android.content.Context
import com.mizan.bulldm.R
import java.text.DateFormat
import java.text.NumberFormat
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.util.Date
import java.util.Locale
import kotlin.math.max
import kotlin.math.round

object Formatters {
    fun formatBytes(bytes: Long): String {
        val safeBytes = max(0L, bytes)
        if (safeBytes < 1024L) {
            val num = NumberFormat.getIntegerInstance(Locale.getDefault()).format(safeBytes)
            return "$num B"
        }
        val units = arrayOf("KB", "MB", "GB", "TB")
        var value = safeBytes / 1024.0
        var unitIndex = 0
        var rounded = round(value * 10.0) / 10.0
        while (rounded >= 1024.0 && unitIndex < units.lastIndex) {
            value /= 1024.0
            unitIndex++
            rounded = round(value * 10.0) / 10.0
        }
        return String.format(Locale.getDefault(), "%.1f %s", rounded, units[unitIndex])
    }

    fun formatSpeed(bytesPerSecond: Long): String {
        return "${formatBytes(bytesPerSecond)}/s"
    }

    fun formatEta(context: Context, remainingBytes: Long, bytesPerSecond: Long): String {
        if (remainingBytes < 0L || bytesPerSecond < 1024L) {
            return context.getString(R.string.eta_unknown)
        }
        val totalSeconds = remainingBytes / bytesPerSecond
        if (totalSeconds < 60L) {
            return context.getString(R.string.eta_seconds, totalSeconds.toInt())
        }
        val totalMinutes = totalSeconds / 60L
        val hours = totalMinutes / 60L
        val minutes = totalMinutes % 60L
        return if (hours == 0L) {
            context.getString(R.string.eta_minutes, minutes.toInt())
        } else {
            context.getString(R.string.eta_hours_minutes, hours.toInt(), minutes.toInt())
        }
    }

    fun formatDate(
        context: Context,
        epochMs: Long,
        nowMs: Long = System.currentTimeMillis(),
        zoneId: ZoneId = ZoneId.systemDefault(),
    ): String {
        val targetDateTime = Instant.ofEpochMilli(epochMs).atZone(zoneId)
        val today = Instant.ofEpochMilli(nowMs).atZone(zoneId).toLocalDate()
        val targetDate: LocalDate = targetDateTime.toLocalDate()
        val timeText = targetDateTime.format(
            DateTimeFormatter.ofPattern("HH:mm", Locale.getDefault()),
        )

        return when (targetDate) {
            today -> context.getString(R.string.date_today, timeText)
            today.minusDays(1) -> context.getString(R.string.date_yesterday, timeText)
            else -> DateFormat.getDateInstance(DateFormat.MEDIUM, Locale.getDefault())
                .format(Date(epochMs))
        }
    }
}
