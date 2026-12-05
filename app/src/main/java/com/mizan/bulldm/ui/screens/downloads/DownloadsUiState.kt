package com.mizan.bulldm.ui.screens.downloads

import com.mizan.bulldm.core.model.DownloadTask
import com.mizan.bulldm.core.model.LiveProgress

data class DownloadItemUi(
    val task: DownloadTask,
    val liveProgress: LiveProgress? = null,
) {
    val downloadedBytes: Long
        get() = liveProgress?.downloadedBytes ?: task.downloadedBytes

    val totalBytes: Long
        get() = liveProgress?.totalBytes ?: task.totalBytes

    val speedBytesPerSec: Long
        get() = liveProgress?.speedBytesPerSec ?: 0L

    val etaSeconds: Long?
        get() = liveProgress?.etaSeconds
}

data class DownloadsUiState(
    val items: List<DownloadItemUi> = emptyList(),
    val showAddSheet: Boolean = false,
)
