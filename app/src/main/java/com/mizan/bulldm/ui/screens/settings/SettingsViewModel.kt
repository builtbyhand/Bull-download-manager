package com.mizan.bulldm.ui.screens.settings

import android.content.Context
import androidx.datastore.preferences.core.Preferences
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.mizan.bulldm.R
import com.mizan.bulldm.core.database.HostLimitDao
import com.mizan.bulldm.core.datastore.SettingsRepository
import com.mizan.bulldm.core.model.AccentColor
import com.mizan.bulldm.core.model.AnimationMode
import com.mizan.bulldm.core.model.ThemeMode
import com.mizan.bulldm.core.storage.StorageManager
import com.mizan.bulldm.service.ScheduleAlarmManager
import dagger.hilt.android.lifecycle.HiltViewModel
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.receiveAsFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import java.time.DayOfWeek
import java.time.LocalTime
import java.time.format.DateTimeFormatter
import java.time.format.FormatStyle
import java.time.format.TextStyle
import java.util.Locale
import javax.inject.Inject

sealed interface SettingsEvent {
    data object ShowResetUndo : SettingsEvent
}

@HiltViewModel
class SettingsViewModel @Inject constructor(
    @param:ApplicationContext private val context: Context,
    private val settingsRepository: SettingsRepository,
    private val storageManager: StorageManager,
    private val hostLimitDao: HostLimitDao,
    private val scheduleAlarmManager: ScheduleAlarmManager,
) : ViewModel() {
    private val _events = Channel<SettingsEvent>(Channel.BUFFERED)
    val events = _events.receiveAsFlow()
    private var lastResetSnapshot: Preferences? = null
    val uiState: StateFlow<SettingsUiState> = combine(
        settingsRepository.settingsFlow,
        hostLimitDao.observeCount(),
    ) { settings, hostLimitsCount ->
            val locationName = settings.saveTreeUri?.let { uri ->
                if (storageManager.isTreeAccessible(uri)) {
                    storageManager.getTreeDisplayName(uri) ?: uri
                } else {
                    null
                }
            }
            val locale = Locale.getDefault()
            val languageName = locale.getDisplayLanguage(locale)
                .replaceFirstChar { ch -> if (ch.isLowerCase()) ch.titlecase(locale) else ch.toString() }
            val scheduleSummary = if (!settings.scheduleEnabled || settings.scheduleDays.isEmpty()) {
                context.getString(R.string.settings_schedule_off)
            } else {
                val tf = DateTimeFormatter.ofLocalizedTime(FormatStyle.SHORT).withLocale(locale)
                val startStr = LocalTime.of(settings.scheduleStartHour, settings.scheduleStartMinute).format(tf)
                val endStr = LocalTime.of(settings.scheduleEndHour, settings.scheduleEndMinute).format(tf)
                if (settings.scheduleDays.size == 7) {
                    context.getString(R.string.settings_schedule_every_day, startStr, endStr)
                } else {
                    val daysStr = DayOfWeek.entries
                        .filter { it in settings.scheduleDays }
                        .joinToString(", ") { it.getDisplayName(TextStyle.SHORT, locale) }
                    context.getString(R.string.settings_schedule_days, daysStr, startStr, endStr)
                }
            }
            SettingsUiState(
                simultaneousDownloads = settings.simultaneousDownloads,
                connectionsPerDownload = settings.connectionsPerDownload,
                speedLimitBytesPerSec = settings.speedLimitBytesPerSec,
                wifiOnly = settings.wifiOnly,
                resumeOnAppOpen = settings.resumeOnAppOpen,
                saveLocationName = locationName,
                detectCopiedLinks = settings.detectCopiedLinks,
                torrentUploadLimitBytesPerSec = settings.torrentUploadLimitBytesPerSec,
                themeMode = settings.themeMode,
                dynamicColor = settings.dynamicColor,
                accentColor = settings.accentColor,
                animationMode = settings.animationMode,
                hapticsEnabled = settings.hapticsEnabled,
                currentLanguageName = languageName,
                scheduleSummary = scheduleSummary,
                learnedHostLimitsCount = hostLimitsCount,
            )
        }
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5_000L),
            initialValue = SettingsUiState(),
        )

    fun onSimultaneousDownloadsChanged(count: Int) {
        viewModelScope.launch { settingsRepository.setSimultaneousDownloads(count) }
    }

    fun onConnectionsPerDownloadChanged(count: Int) {
        viewModelScope.launch { settingsRepository.setConnectionsPerDownload(count) }
    }

    fun onSpeedLimitChanged(limitBytesPerSec: Long) {
        viewModelScope.launch { settingsRepository.setSpeedLimitBytesPerSec(limitBytesPerSec) }
    }

    fun onWifiOnlyChanged(enabled: Boolean) {
        viewModelScope.launch { settingsRepository.setWifiOnly(enabled) }
    }

    fun onResumeOnAppOpenChanged(enabled: Boolean) {
        viewModelScope.launch { settingsRepository.setResumeOnAppOpen(enabled) }
    }

    fun onSaveTreeUriChanged(treeUri: String?) {
        viewModelScope.launch { settingsRepository.setSaveTreeUri(treeUri) }
    }

    fun onDetectCopiedLinksChanged(enabled: Boolean) {
        viewModelScope.launch { settingsRepository.setDetectCopiedLinks(enabled) }
    }

    fun onTorrentUploadLimitChanged(limitBytesPerSec: Long) {
        viewModelScope.launch { settingsRepository.setTorrentUploadLimitBytesPerSec(limitBytesPerSec) }
    }

    fun onShowIpWarningAgain() {
        viewModelScope.launch { settingsRepository.setShowTorrentIpWarning(true) }
    }

    fun onThemeModeSelected(mode: ThemeMode) {
        viewModelScope.launch { settingsRepository.setThemeMode(mode) }
    }

    fun onDynamicColorChanged(enabled: Boolean) {
        viewModelScope.launch { settingsRepository.setDynamicColor(enabled) }
    }

    fun onAccentColorSelected(accentColor: AccentColor) {
        viewModelScope.launch { settingsRepository.setAccentColor(accentColor) }
    }

    fun onAnimationModeSelected(mode: AnimationMode) {
        viewModelScope.launch { settingsRepository.setAnimationMode(mode) }
    }

    fun onHapticsEnabledChanged(enabled: Boolean) {
        viewModelScope.launch { settingsRepository.setHapticsEnabled(enabled) }
    }

    fun onResetHostLimits() {
        viewModelScope.launch { hostLimitDao.clearAll() }
    }

    fun onResetAllSettings() {
        viewModelScope.launch {
            lastResetSnapshot = settingsRepository.resetAllSettings()
            scheduleAlarmManager.rearmAlarms()
            _events.send(SettingsEvent.ShowResetUndo)
        }
    }

    fun onUndoResetAllSettings() {
        val snapshot = lastResetSnapshot ?: return
        lastResetSnapshot = null
        viewModelScope.launch {
            settingsRepository.restoreSettings(snapshot)
            scheduleAlarmManager.rearmAlarms()
        }
    }
}
