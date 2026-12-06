package com.mizan.bulldm.ui.screens.schedule

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.mizan.bulldm.core.datastore.SettingsRepository
import com.mizan.bulldm.service.ScheduleAlarmManager
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import java.time.DayOfWeek
import javax.inject.Inject

@HiltViewModel
class ScheduleViewModel @Inject constructor(
    private val settingsRepository: SettingsRepository,
    private val scheduleAlarmManager: ScheduleAlarmManager,
) : ViewModel() {
    private val exactAlarmAllowed = MutableStateFlow(scheduleAlarmManager.canScheduleExactAlarms())

    val uiState: StateFlow<ScheduleUiState> = combine(
        settingsRepository.settingsFlow,
        exactAlarmAllowed,
    ) { settings, canExact ->
        ScheduleUiState(
            enabled = settings.scheduleEnabled,
            startHour = settings.scheduleStartHour,
            startMinute = settings.scheduleStartMinute,
            stopAtEnd = settings.scheduleStopAtEnd,
            endHour = settings.scheduleEndHour,
            endMinute = settings.scheduleEndMinute,
            days = settings.scheduleDays,
            speedLimitBytesPerSec = settings.scheduleSpeedLimitBytesPerSec,
            wifiOnly = settings.scheduleWifiOnly,
            windowActive = settings.scheduleWindowActive,
            canScheduleExactAlarms = canExact,
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000L),
        initialValue = ScheduleUiState(canScheduleExactAlarms = exactAlarmAllowed.value),
    )

    fun refreshExactAlarmPermission() {
        exactAlarmAllowed.value = scheduleAlarmManager.canScheduleExactAlarms()
        viewModelScope.launch {
            scheduleAlarmManager.rearmAlarms()
        }
    }

    fun onEnabledChanged(enabled: Boolean) {
        viewModelScope.launch {
            settingsRepository.setScheduleEnabled(enabled)
            scheduleAlarmManager.rearmAlarms()
        }
    }

    fun onStartTimeChanged(hour: Int, minute: Int) {
        viewModelScope.launch {
            settingsRepository.setScheduleStartTime(hour, minute)
            scheduleAlarmManager.rearmAlarms()
        }
    }

    fun onStopAtEndChanged(stopAtEnd: Boolean) {
        viewModelScope.launch {
            settingsRepository.setScheduleStopAtEnd(stopAtEnd)
            scheduleAlarmManager.rearmAlarms()
        }
    }

    fun onEndTimeChanged(hour: Int, minute: Int) {
        viewModelScope.launch {
            settingsRepository.setScheduleEndTime(hour, minute)
            scheduleAlarmManager.rearmAlarms()
        }
    }

    fun onToggleDay(day: DayOfWeek) {
        viewModelScope.launch {
            val current = uiState.value.days
            val updated = if (day in current) {
                if (current.size > 1) current - day else current
            } else {
                current + day
            }
            settingsRepository.setScheduleDays(updated)
            scheduleAlarmManager.rearmAlarms()
        }
    }

    fun onSpeedLimitChanged(limitBytesPerSec: Long) {
        viewModelScope.launch {
            settingsRepository.setScheduleSpeedLimitBytesPerSec(limitBytesPerSec)
            scheduleAlarmManager.rearmAlarms()
        }
    }

    fun onWifiOnlyChanged(wifiOnly: Boolean) {
        viewModelScope.launch {
            settingsRepository.setScheduleWifiOnly(wifiOnly)
            scheduleAlarmManager.rearmAlarms()
        }
    }
}
