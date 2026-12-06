package com.mizan.bulldm.core.datastore

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.longPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.mizan.bulldm.core.model.AccentColor
import com.mizan.bulldm.core.model.AppSettings
import com.mizan.bulldm.core.model.SortOrder
import com.mizan.bulldm.core.model.ThemeMode
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import javax.inject.Inject
import javax.inject.Singleton

private val Context.settingsDataStore: DataStore<Preferences> by preferencesDataStore(name = "bull_settings")

@Singleton
class SettingsRepository @Inject constructor(
    @param:ApplicationContext private val context: Context,
) {
    private object Keys {
        val SIMULTANEOUS_DOWNLOADS = intPreferencesKey("simultaneous_downloads")
        val CONNECTIONS_PER_DOWNLOAD = intPreferencesKey("connections_per_download")
        val SPEED_LIMIT_BYTES_PER_SEC = longPreferencesKey("speed_limit_bytes_per_sec")
        val WIFI_ONLY = booleanPreferencesKey("wifi_only")
        val RESUME_ON_APP_OPEN = booleanPreferencesKey("resume_on_app_open")
        val SAVE_TREE_URI = stringPreferencesKey("save_tree_uri")
        val DETECT_COPIED_LINKS = booleanPreferencesKey("detect_copied_links")
        val TORRENT_UPLOAD_LIMIT_BYTES_PER_SEC = longPreferencesKey("torrent_upload_limit_bytes_per_sec")
        val SHOW_TORRENT_IP_WARNING = booleanPreferencesKey("show_torrent_ip_warning")
        val THEME_MODE = stringPreferencesKey("theme_mode")
        val DYNAMIC_COLOR = booleanPreferencesKey("dynamic_color")
        val ACCENT_COLOR = stringPreferencesKey("accent_color")
        val SORT_ORDER = stringPreferencesKey("sort_order")
        val NOTIFICATIONS_DENIED_PROMPT_SHOWN = booleanPreferencesKey("notifications_denied_prompt_shown")
    }

    val settingsFlow: Flow<AppSettings> = context.settingsDataStore.data.map { prefs ->
        AppSettings(
            simultaneousDownloads = (prefs[Keys.SIMULTANEOUS_DOWNLOADS] ?: 3).coerceIn(1, 5),
            connectionsPerDownload = (prefs[Keys.CONNECTIONS_PER_DOWNLOAD] ?: 8).coerceIn(1, 32),
            speedLimitBytesPerSec = prefs[Keys.SPEED_LIMIT_BYTES_PER_SEC] ?: 0L,
            wifiOnly = prefs[Keys.WIFI_ONLY] ?: false,
            resumeOnAppOpen = prefs[Keys.RESUME_ON_APP_OPEN] ?: true,
            saveTreeUri = prefs[Keys.SAVE_TREE_URI],
            detectCopiedLinks = prefs[Keys.DETECT_COPIED_LINKS] ?: false,
            torrentUploadLimitBytesPerSec = prefs[Keys.TORRENT_UPLOAD_LIMIT_BYTES_PER_SEC] ?: 0L,
            showTorrentIpWarning = prefs[Keys.SHOW_TORRENT_IP_WARNING] ?: true,
            themeMode = prefs[Keys.THEME_MODE]?.let { runCatching { ThemeMode.valueOf(it) }.getOrNull() }
                ?: ThemeMode.SYSTEM,
            dynamicColor = prefs[Keys.DYNAMIC_COLOR] ?: true,
            accentColor = prefs[Keys.ACCENT_COLOR]?.let { runCatching { AccentColor.valueOf(it) }.getOrNull() }
                ?: AccentColor.TERRACOTTA,
            sortOrder = prefs[Keys.SORT_ORDER]?.let { runCatching { SortOrder.valueOf(it) }.getOrNull() }
                ?: SortOrder.NEWEST_FIRST,
            notificationsDeniedPromptShown = prefs[Keys.NOTIFICATIONS_DENIED_PROMPT_SHOWN] ?: false,
        )
    }

    suspend fun getSettings(): AppSettings = settingsFlow.first()

    suspend fun markNotificationsDeniedPromptShown() {
        context.settingsDataStore.edit { prefs ->
            prefs[Keys.NOTIFICATIONS_DENIED_PROMPT_SHOWN] = true
        }
    }

    suspend fun setSortOrder(sortOrder: SortOrder) {
        context.settingsDataStore.edit { prefs ->
            prefs[Keys.SORT_ORDER] = sortOrder.name
        }
    }

    suspend fun setThemeMode(themeMode: ThemeMode) {
        context.settingsDataStore.edit { prefs ->
            prefs[Keys.THEME_MODE] = themeMode.name
        }
    }

    suspend fun setDynamicColor(enabled: Boolean) {
        context.settingsDataStore.edit { prefs ->
            prefs[Keys.DYNAMIC_COLOR] = enabled
        }
    }

    suspend fun setSimultaneousDownloads(count: Int) {
        context.settingsDataStore.edit { prefs ->
            prefs[Keys.SIMULTANEOUS_DOWNLOADS] = count.coerceIn(1, 5)
        }
    }

    suspend fun setConnectionsPerDownload(count: Int) {
        context.settingsDataStore.edit { prefs ->
            prefs[Keys.CONNECTIONS_PER_DOWNLOAD] = count.coerceIn(1, 32)
        }
    }

    suspend fun setSpeedLimitBytesPerSec(limit: Long) {
        context.settingsDataStore.edit { prefs ->
            prefs[Keys.SPEED_LIMIT_BYTES_PER_SEC] = limit.coerceAtLeast(0L)
        }
    }

    suspend fun setWifiOnly(enabled: Boolean) {
        context.settingsDataStore.edit { prefs ->
            prefs[Keys.WIFI_ONLY] = enabled
        }
    }

    suspend fun setResumeOnAppOpen(enabled: Boolean) {
        context.settingsDataStore.edit { prefs ->
            prefs[Keys.RESUME_ON_APP_OPEN] = enabled
        }
    }

    suspend fun setSaveTreeUri(treeUri: String?) {
        context.settingsDataStore.edit { prefs ->
            if (treeUri.isNullOrBlank()) {
                prefs.remove(Keys.SAVE_TREE_URI)
            } else {
                prefs[Keys.SAVE_TREE_URI] = treeUri
            }
        }
    }

    suspend fun setDetectCopiedLinks(enabled: Boolean) {
        context.settingsDataStore.edit { prefs ->
            prefs[Keys.DETECT_COPIED_LINKS] = enabled
        }
    }

    suspend fun setTorrentUploadLimitBytesPerSec(limit: Long) {
        context.settingsDataStore.edit { prefs ->
            prefs[Keys.TORRENT_UPLOAD_LIMIT_BYTES_PER_SEC] = limit.coerceAtLeast(0L)
        }
    }

    suspend fun setShowTorrentIpWarning(show: Boolean) {
        context.settingsDataStore.edit { prefs ->
            prefs[Keys.SHOW_TORRENT_IP_WARNING] = show
        }
    }

    suspend fun setAccentColor(accentColor: AccentColor) {
        context.settingsDataStore.edit { prefs ->
            prefs[Keys.ACCENT_COLOR] = accentColor.name
            prefs[Keys.DYNAMIC_COLOR] = false
        }
    }
}
