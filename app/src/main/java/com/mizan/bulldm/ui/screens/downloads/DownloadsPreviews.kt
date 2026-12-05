package com.mizan.bulldm.ui.screens.downloads

import androidx.compose.runtime.Composable
import androidx.compose.ui.tooling.preview.PreviewFontScale
import androidx.compose.ui.tooling.preview.PreviewLightDark
import androidx.compose.ui.tooling.preview.PreviewScreenSizes
import com.mizan.bulldm.ui.theme.BullTheme

@PreviewScreenSizes
@PreviewLightDark
@PreviewFontScale
@Composable
private fun DownloadsScreenPreview() {
    BullTheme(dynamicColor = false) {
        DownloadsScreen(onOpenSettings = {})
    }
}
