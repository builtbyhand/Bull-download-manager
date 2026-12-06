package com.mizan.bulldm.ui.screens.downloads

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
private fun DownloadsScreenPreview() {
    BullTheme(dynamicColor = false) {
        DownloadsScreenContent(
            uiState = DownloadsUiState(),
            snackbarHostState = remember { SnackbarHostState() },
            onOpenDetails = {},
            onOpenSettings = {},
            onTabSelected = {},
            onCategorySelected = {},
            onSearchActiveChanged = {},
            onSearchQueryChanged = {},
            onSortOrderSelected = {},
            onAddClick = {},
            onPause = {},
            onResume = {},
            onStartNow = {},
            onRetry = {},
            onCancel = {},
            onDelete = { _, _ -> },
            onPauseAll = {},
            onResumeAll = {},
            onClearCompleted = {},
            onOpenFile = {},
            onShowInFolder = {},
            onShare = {},
            onCopyLink = {},
            onRedownload = {},
        )
    }
}
