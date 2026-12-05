package com.mizan.bulldm.ui.screens.settings

import com.mizan.bulldm.core.model.ThemeMode

data class SettingsUiState(
    val themeMode: ThemeMode = ThemeMode.SYSTEM,
    val dynamicColor: Boolean = true,
)
