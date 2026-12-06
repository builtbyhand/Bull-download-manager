package com.mizan.bulldm.core.model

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
    val sortOrder: SortOrder = SortOrder.NEWEST_FIRST,
    val notificationsDeniedPromptShown: Boolean = false,
)
