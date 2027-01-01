package com.mizan.bulldm.core.model

import kotlinx.serialization.Serializable
import java.time.DayOfWeek

@Serializable
data class PendingDeletion(
    val id: String,
    val deleteFile: Boolean,
    val isCancel: Boolean,
    val wasActive: Boolean = false,
)

data class AppSettings(
    val simultaneousDownloads: Int = 3,
    val connectionsPerDownload: Int = 8,
    val speedLimitBytesPerSec: Long = 0L,
    val wifiOnly: Boolean = false,
    val resumeOnAppOpen: Boolean = true,
    val saveTreeUri: String? = null,
    val detectCopiedLinks: Boolean = false,
    val torrentUploadLimitBytesPerSec: Long = 0L,
    val showTorrentIpWarning: Boolean = true,
    val themeMode: ThemeMode = ThemeMode.SYSTEM,
    val dynamicColor: Boolean = true,
    val accentColor: AccentColor = AccentColor.TERRACOTTA,
    val animationMode: AnimationMode = AnimationMode.SYSTEM,
    val hapticsEnabled: Boolean = true,
    val sortOrder: SortOrder = SortOrder.NEWEST_FIRST,
    val notificationsDeniedPromptShown: Boolean = false,
    val scheduleEnabled: Boolean = false,
    val scheduleStartHour: Int = 2,
    val scheduleStartMinute: Int = 0,
    val scheduleStopAtEnd: Boolean = true,
    val scheduleEndHour: Int = 6,
    val scheduleEndMinute: Int = 0,
    val scheduleDays: Set<DayOfWeek> = DayOfWeek.entries.toSet(),
    val scheduleSpeedLimitBytesPerSec: Long = 0L,
    val scheduleWifiOnly: Boolean = false,
    val scheduleWindowActive: Boolean = false,
    val recentSearches: List<String> = emptyList(),
    val addMoreOptionsExpanded: Boolean = false,
    val lastAddFolderUri: String? = null,
    val lastAddConnections: Int = 8,
    val welcomeCompleted: Boolean = false,
)
