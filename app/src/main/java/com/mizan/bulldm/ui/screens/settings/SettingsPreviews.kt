package com.mizan.bulldm.ui.screens.settings

import androidx.compose.runtime.Composable
import androidx.compose.ui.tooling.preview.PreviewFontScale
import androidx.compose.ui.tooling.preview.PreviewLightDark
import androidx.compose.ui.tooling.preview.PreviewScreenSizes
import com.mizan.bulldm.ui.theme.BullTheme

@PreviewScreenSizes
@PreviewLightDark
@PreviewFontScale
@Composable
private fun SettingsScreenPreview() {
    BullTheme(dynamicColor = false) {
        SettingsScreenContent(
            uiState = SettingsUiState(),
            onBack = {},
            onSimultaneousDownloadsChanged = {},
            onConnectionsPerDownloadChanged = {},
            onSpeedLimitChanged = {},
            onWifiOnlyChanged = {},
            onResumeOnAppOpenChanged = {},
            onResetSaveLocation = {},
            onChooseSaveLocation = {},
            onDetectCopiedLinksChanged = {},
            onTorrentUploadLimitChanged = {},
            onShowIpWarningAgain = {},
            onOpenNotifications = {},
            onOpenBatteryOptimization = {},
            onThemeModeSelected = {},
            onDynamicColorChanged = {},
            onAccentColorSelected = {},
            onAnimationModeSelected = {},
            onHapticsEnabledChanged = {},
            onOpenLanguage = {},
            onOpenSchedule = {},
            onResetHostLimits = {},
            onOpenAbout = {},
        )
    }
}
