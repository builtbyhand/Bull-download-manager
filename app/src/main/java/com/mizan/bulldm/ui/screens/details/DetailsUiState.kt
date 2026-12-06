package com.mizan.bulldm.ui.screens.details

import com.mizan.bulldm.core.model.DownloadTask
import com.mizan.bulldm.core.model.LiveProgress
import com.mizan.bulldm.core.model.Segment

data class DetailsUiState(
    val task: DownloadTask? = null,
    val liveProgress: LiveProgress? = null,
    val segments: List<Segment> = emptyList(),
    val hostLimitConnections: Int? = null,
    val fileExists: Boolean = false,
    val isLoading: Boolean = true,
) {
    val downloadedBytes: Long
        get() = liveProgress?.downloadedBytes ?: task?.downloadedBytes ?: 0L

    val totalBytes: Long
        get() = liveProgress?.totalBytes ?: task?.totalBytes ?: -1L

    val speedBytesPerSec: Long
        get() = liveProgress?.speedBytesPerSec ?: 0L
}
