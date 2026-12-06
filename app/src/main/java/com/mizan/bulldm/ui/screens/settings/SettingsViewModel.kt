package com.mizan.bulldm.ui.screens.settings

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.mizan.bulldm.core.datastore.SettingsRepository
import com.mizan.bulldm.core.model.AccentColor
import com.mizan.bulldm.core.model.ThemeMode
import com.mizan.bulldm.core.storage.StorageManager
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import java.util.Locale
import javax.inject.Inject

@HiltViewModel
class SettingsViewModel @Inject constructor(
    private val settingsRepository: SettingsRepository,
    private val storageManager: StorageManager,
) : ViewModel() {
    val uiState: StateFlow<SettingsUiState> = settingsRepository.settingsFlow
        .map { settings ->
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
                currentLanguageName = languageName,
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
}
