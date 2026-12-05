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
        SettingsScreen(
            onBack = {},
            onOpenAbout = {},
        )
    }
}
