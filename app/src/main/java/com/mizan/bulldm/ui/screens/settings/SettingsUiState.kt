package com.mizan.bulldm.ui.screens.settings

import com.mizan.bulldm.core.model.AccentColor
import com.mizan.bulldm.core.model.AnimationMode
import com.mizan.bulldm.core.model.ThemeMode

data class SettingsUiState(
    val simultaneousDownloads: Int = 3,
    val connectionsPerDownload: Int = 8,
    val speedLimitBytesPerSec: Long = 0L,
    val wifiOnly: Boolean = false,
    val resumeOnAppOpen: Boolean = true,
    val saveLocationName: String? = null,
    val detectCopiedLinks: Boolean = false,
    val torrentUploadLimitBytesPerSec: Long = 0L,
    val themeMode: ThemeMode = ThemeMode.SYSTEM,
    val dynamicColor: Boolean = true,
    val accentColor: AccentColor = AccentColor.TERRACOTTA,
    val animationMode: AnimationMode = AnimationMode.SYSTEM,
    val hapticsEnabled: Boolean = true,
    val currentLanguageName: String = "",
    val scheduleSummary: String = "",
    val learnedHostLimitsCount: Int = 0,
)
