package com.mizan.bulldm.ui.screens.schedule

import androidx.compose.runtime.Composable
import androidx.compose.ui.tooling.preview.PreviewFontScale
import androidx.compose.ui.tooling.preview.PreviewLightDark
import androidx.compose.ui.tooling.preview.PreviewScreenSizes
import com.mizan.bulldm.ui.theme.BullTheme

@PreviewScreenSizes
@PreviewLightDark
@PreviewFontScale
@Composable
private fun ScheduleScreenPreview() {
    BullTheme(dynamicColor = false) {
        ScheduleScreenContent(
            uiState = ScheduleUiState(enabled = true),
            onBack = {},
            onEnabledChanged = {},
            onStartTimeChanged = { _, _ -> },
            onStopAtEndChanged = {},
            onEndTimeChanged = { _, _ -> },
            onToggleDay = {},
            onSpeedLimitChanged = {},
            onWifiOnlyChanged = {},
            onRequestExactAlarm = {},
        )
    }
}
