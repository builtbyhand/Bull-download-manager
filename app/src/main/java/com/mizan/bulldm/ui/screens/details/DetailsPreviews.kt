package com.mizan.bulldm.ui.screens.details

import androidx.compose.material3.SnackbarHostState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.tooling.preview.PreviewFontScale
import androidx.compose.ui.tooling.preview.PreviewLightDark
import androidx.compose.ui.tooling.preview.PreviewScreenSizes
import com.mizan.bulldm.ui.theme.BullTheme

@PreviewScreenSizes
@PreviewLightDark
@PreviewFontScale
@Composable
private fun DetailsScreenPreview() {
    BullTheme(dynamicColor = false) {
        DetailsScreenContent(
            uiState = DetailsUiState(isLoading = false),
            showBackButton = true,
            snackbarHostState = remember { SnackbarHostState() },
            onBack = {},
            onPause = {},
            onResume = {},
            onStartNow = {},
            onRetry = {},
            onCancel = {},
            onDelete = { _, _ -> },
            onOpen = {},
            onShowInFolder = {},
            onShare = {},
            onCopyUrl = {},
        )
    }
}
