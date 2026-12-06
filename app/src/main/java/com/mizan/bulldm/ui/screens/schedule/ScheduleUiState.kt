package com.mizan.bulldm.ui.screens.schedule

import java.time.DayOfWeek

data class ScheduleUiState(
    val enabled: Boolean = false,
    val startHour: Int = 2,
    val startMinute: Int = 0,
    val stopAtEnd: Boolean = true,
    val endHour: Int = 6,
    val endMinute: Int = 0,
    val days: Set<DayOfWeek> = DayOfWeek.entries.toSet(),
    val speedLimitBytesPerSec: Long = 0L,
    val wifiOnly: Boolean = false,
    val windowActive: Boolean = false,
    val canScheduleExactAlarms: Boolean = true,
)
