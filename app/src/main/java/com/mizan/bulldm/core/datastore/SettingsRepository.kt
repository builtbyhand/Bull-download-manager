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
import com.mizan.bulldm.core.model.AnimationMode
import com.mizan.bulldm.core.model.AppSettings
import com.mizan.bulldm.core.model.PendingDeletion
import com.mizan.bulldm.core.model.SortOrder
import com.mizan.bulldm.core.model.ThemeMode
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json
import java.time.DayOfWeek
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
        val ANIMATION_MODE = stringPreferencesKey("animation_mode")
        val HAPTICS_ENABLED = booleanPreferencesKey("haptics_enabled")
        val SORT_ORDER = stringPreferencesKey("sort_order")
        val NOTIFICATIONS_DENIED_PROMPT_SHOWN = booleanPreferencesKey("notifications_denied_prompt_shown")
        val SCHEDULE_ENABLED = booleanPreferencesKey("schedule_enabled")
        val SCHEDULE_START_HOUR = intPreferencesKey("schedule_start_hour")
        val SCHEDULE_START_MINUTE = intPreferencesKey("schedule_start_minute")
        val SCHEDULE_STOP_AT_END = booleanPreferencesKey("schedule_stop_at_end")
        val SCHEDULE_END_HOUR = intPreferencesKey("schedule_end_hour")
        val SCHEDULE_END_MINUTE = intPreferencesKey("schedule_end_minute")
        val SCHEDULE_DAYS = stringPreferencesKey("schedule_days")
        val SCHEDULE_SPEED_LIMIT = longPreferencesKey("schedule_speed_limit")
        val SCHEDULE_WIFI_ONLY = booleanPreferencesKey("schedule_wifi_only")
        val SCHEDULE_WINDOW_ACTIVE = booleanPreferencesKey("schedule_window_active")
        val PENDING_DELETIONS = stringPreferencesKey("pending_deletions")
        val RECENT_SEARCHES = stringPreferencesKey("recent_searches")
        val ADD_MORE_OPTIONS_EXPANDED = booleanPreferencesKey("add_more_options_expanded")
        val LAST_ADD_FOLDER_URI = stringPreferencesKey("last_add_folder_uri")
        val LAST_ADD_CONNECTIONS = intPreferencesKey("last_add_connections")
        val WELCOME_COMPLETED = booleanPreferencesKey("welcome_completed")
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
            animationMode = prefs[Keys.ANIMATION_MODE]?.let { runCatching { AnimationMode.valueOf(it) }.getOrNull() }
                ?: AnimationMode.SYSTEM,
            hapticsEnabled = prefs[Keys.HAPTICS_ENABLED] ?: true,
            sortOrder = prefs[Keys.SORT_ORDER]?.let { runCatching { SortOrder.valueOf(it) }.getOrNull() }
                ?: SortOrder.NEWEST_FIRST,
            notificationsDeniedPromptShown = prefs[Keys.NOTIFICATIONS_DENIED_PROMPT_SHOWN] ?: false,
            scheduleEnabled = prefs[Keys.SCHEDULE_ENABLED] ?: false,
            scheduleStartHour = (prefs[Keys.SCHEDULE_START_HOUR] ?: 2).coerceIn(0, 23),
            scheduleStartMinute = (prefs[Keys.SCHEDULE_START_MINUTE] ?: 0).coerceIn(0, 59),
            scheduleStopAtEnd = prefs[Keys.SCHEDULE_STOP_AT_END] ?: true,
            scheduleEndHour = (prefs[Keys.SCHEDULE_END_HOUR] ?: 6).coerceIn(0, 23),
            scheduleEndMinute = (prefs[Keys.SCHEDULE_END_MINUTE] ?: 0).coerceIn(0, 59),
            scheduleDays = prefs[Keys.SCHEDULE_DAYS]?.let { raw ->
                raw.split(',')
                    .mapNotNull { token -> runCatching { DayOfWeek.valueOf(token) }.getOrNull() }
                    .toSet()
            } ?: DayOfWeek.entries.toSet(),
            scheduleSpeedLimitBytesPerSec = (prefs[Keys.SCHEDULE_SPEED_LIMIT] ?: 0L).coerceAtLeast(0L),
            scheduleWifiOnly = prefs[Keys.SCHEDULE_WIFI_ONLY] ?: false,
            scheduleWindowActive = prefs[Keys.SCHEDULE_WINDOW_ACTIVE] ?: false,
            recentSearches = prefs[Keys.RECENT_SEARCHES]?.let { raw ->
                runCatching { Json.decodeFromString<List<String>>(raw) }.getOrNull()
            } ?: emptyList(),
            addMoreOptionsExpanded = prefs[Keys.ADD_MORE_OPTIONS_EXPANDED] ?: false,
            lastAddFolderUri = if (prefs.contains(Keys.LAST_ADD_FOLDER_URI)) {
                prefs[Keys.LAST_ADD_FOLDER_URI]?.takeIf { it.isNotBlank() }
            } else {
                prefs[Keys.SAVE_TREE_URI]
            },
            lastAddConnections = (prefs[Keys.LAST_ADD_CONNECTIONS]
                ?: prefs[Keys.CONNECTIONS_PER_DOWNLOAD]
                ?: 8).coerceIn(1, 32),
            welcomeCompleted = prefs[Keys.WELCOME_COMPLETED] ?: false,
        )
    }

    val pendingDeletionsFlow: Flow<List<PendingDeletion>> = context.settingsDataStore.data.map { prefs ->
        prefs[Keys.PENDING_DELETIONS]?.let { raw ->
            runCatching { Json.decodeFromString<List<PendingDeletion>>(raw) }.getOrNull()
        } ?: emptyList()
    }

    suspend fun getPendingDeletions(): List<PendingDeletion> = pendingDeletionsFlow.first()

    suspend fun setPendingDeletions(items: List<PendingDeletion>) {
        context.settingsDataStore.edit { prefs ->
            if (items.isEmpty()) {
                prefs.remove(Keys.PENDING_DELETIONS)
            } else {
                prefs[Keys.PENDING_DELETIONS] = Json.encodeToString(items)
            }
        }
    }

    suspend fun removePendingDeletions(ids: Set<String>) {
        if (ids.isEmpty()) return
        context.settingsDataStore.edit { prefs ->
            val current = prefs[Keys.PENDING_DELETIONS]?.let { raw ->
                runCatching { Json.decodeFromString<List<PendingDeletion>>(raw) }.getOrNull()
            } ?: emptyList()
            val remaining = current.filterNot { it.id in ids }
            if (remaining.isEmpty()) {
                prefs.remove(Keys.PENDING_DELETIONS)
            } else {
                prefs[Keys.PENDING_DELETIONS] = Json.encodeToString(remaining)
            }
        }
    }

    suspend fun addRecentSearch(query: String) {
        val trimmed = query.trim()
        if (trimmed.isEmpty()) return
        context.settingsDataStore.edit { prefs ->
            val current = prefs[Keys.RECENT_SEARCHES]?.let { raw ->
                runCatching { Json.decodeFromString<List<String>>(raw) }.getOrNull()
            } ?: emptyList()
            val updated = (listOf(trimmed) + current.filterNot { it.equals(trimmed, ignoreCase = true) })
                .take(5)
            prefs[Keys.RECENT_SEARCHES] = Json.encodeToString(updated)
        }
    }

    suspend fun clearRecentSearches() {
        context.settingsDataStore.edit { prefs ->
            prefs.remove(Keys.RECENT_SEARCHES)
        }
    }

    suspend fun setAddMoreOptionsExpanded(expanded: Boolean) {
        context.settingsDataStore.edit { prefs ->
            prefs[Keys.ADD_MORE_OPTIONS_EXPANDED] = expanded
        }
    }

    suspend fun setLastAddFolderUri(treeUri: String?) {
        context.settingsDataStore.edit { prefs ->
            prefs[Keys.LAST_ADD_FOLDER_URI] = treeUri?.takeIf { it.isNotBlank() } ?: ""
        }
    }

    suspend fun setLastAddConnections(connections: Int) {
        context.settingsDataStore.edit { prefs ->
            prefs[Keys.LAST_ADD_CONNECTIONS] = connections.coerceIn(1, 32)
        }
    }

    suspend fun setWelcomeCompleted(completed: Boolean) {
        context.settingsDataStore.edit { prefs ->
            prefs[Keys.WELCOME_COMPLETED] = completed
        }
    }

    suspend fun shouldShowWelcomeOnLaunch(hasExistingDownloads: Boolean): Boolean {
        val prefs = context.settingsDataStore.data.first()
        if (prefs[Keys.WELCOME_COMPLETED] == true) return false
        val hasSavedSettings = prefs.asMap().isNotEmpty()
        if (hasSavedSettings || hasExistingDownloads) {
            setWelcomeCompleted(true)
            return false
        }
        return true
    }

    suspend fun resetAllSettings(): Preferences {
        val snapshot = context.settingsDataStore.data.first().toPreferences()
        context.settingsDataStore.edit { prefs ->
            val pendingDeletions = prefs[Keys.PENDING_DELETIONS]
            val welcomeCompleted = prefs[Keys.WELCOME_COMPLETED]
            prefs.clear()
            if (pendingDeletions != null) {
                prefs[Keys.PENDING_DELETIONS] = pendingDeletions
            }
            if (welcomeCompleted != null) {
                prefs[Keys.WELCOME_COMPLETED] = welcomeCompleted
            }
        }
        return snapshot
    }

    suspend fun restoreSettings(snapshot: Preferences) {
        context.settingsDataStore.edit { prefs ->
            val pendingDeletions = prefs[Keys.PENDING_DELETIONS]
            prefs.clear()
            prefs.putAll(*snapshot.asMap().map { (k, v) ->
                @Suppress("UNCHECKED_CAST")
                (k as Preferences.Key<Any>) to v
            }.toTypedArray())
            if (pendingDeletions != null) {
                prefs[Keys.PENDING_DELETIONS] = pendingDeletions
            } else {
                prefs.remove(Keys.PENDING_DELETIONS)
            }
        }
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
            prefs.remove(Keys.LAST_ADD_FOLDER_URI)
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

    suspend fun setAnimationMode(mode: AnimationMode) {
        context.settingsDataStore.edit { prefs ->
            prefs[Keys.ANIMATION_MODE] = mode.name
        }
    }

    suspend fun setHapticsEnabled(enabled: Boolean) {
        context.settingsDataStore.edit { prefs ->
            prefs[Keys.HAPTICS_ENABLED] = enabled
        }
    }

    suspend fun setScheduleEnabled(enabled: Boolean) {
        context.settingsDataStore.edit { prefs ->
            prefs[Keys.SCHEDULE_ENABLED] = enabled
            if (!enabled) prefs[Keys.SCHEDULE_WINDOW_ACTIVE] = false
        }
    }

    suspend fun setScheduleStartTime(hour: Int, minute: Int) {
        context.settingsDataStore.edit { prefs ->
            prefs[Keys.SCHEDULE_START_HOUR] = hour.coerceIn(0, 23)
            prefs[Keys.SCHEDULE_START_MINUTE] = minute.coerceIn(0, 59)
        }
    }

    suspend fun setScheduleStopAtEnd(stopAtEnd: Boolean) {
        context.settingsDataStore.edit { prefs ->
            prefs[Keys.SCHEDULE_STOP_AT_END] = stopAtEnd
        }
    }

    suspend fun setScheduleEndTime(hour: Int, minute: Int) {
        context.settingsDataStore.edit { prefs ->
            prefs[Keys.SCHEDULE_END_HOUR] = hour.coerceIn(0, 23)
            prefs[Keys.SCHEDULE_END_MINUTE] = minute.coerceIn(0, 59)
        }
    }

    suspend fun setScheduleDays(days: Set<DayOfWeek>) {
        context.settingsDataStore.edit { prefs ->
            prefs[Keys.SCHEDULE_DAYS] = days.joinToString(",") { it.name }
        }
    }

    suspend fun setScheduleSpeedLimitBytesPerSec(limit: Long) {
        context.settingsDataStore.edit { prefs ->
            prefs[Keys.SCHEDULE_SPEED_LIMIT] = limit.coerceAtLeast(0L)
        }
    }

    suspend fun setScheduleWifiOnly(wifiOnly: Boolean) {
        context.settingsDataStore.edit { prefs ->
            prefs[Keys.SCHEDULE_WIFI_ONLY] = wifiOnly
        }
    }

    suspend fun setScheduleWindowActive(active: Boolean) {
        context.settingsDataStore.edit { prefs ->
            prefs[Keys.SCHEDULE_WINDOW_ACTIVE] = active
        }
    }
}
