package com.mizan.bulldm.ui.screens.downloads

import com.mizan.bulldm.core.model.Category
import com.mizan.bulldm.core.model.DownloadTask
import com.mizan.bulldm.core.model.LiveProgress
import com.mizan.bulldm.core.model.SortOrder

enum class StatusTab {
    ALL,
    ACTIVE,
    SCHEDULED,
    COMPLETED,
    FAILED,
}

data class DownloadItemUi(
    val task: DownloadTask,
    val liveProgress: LiveProgress? = null,
    val fileExists: Boolean = false,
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
    val selectedTab: StatusTab = StatusTab.ALL,
    val allCount: Int = 0,
    val activeCount: Int = 0,
    val downloadingCount: Int = 0,
    val totalSpeedBytesPerSec: Long = 0L,
    val scheduledCount: Int = 0,
    val completedCount: Int = 0,
    val failedCount: Int = 0,
    val scheduleStartLabel: String = "",
    val selectedCategory: Category? = null,
    val searchQuery: String = "",
    val isSearchActive: Boolean = false,
    val sortOrder: SortOrder = SortOrder.NEWEST_FIRST,
    val showAddSheet: Boolean = false,
    val selectedIds: Set<String> = emptySet(),
    val recentSearches: List<String> = emptyList(),
    val wifiOnly: Boolean = false,
    val speedLimitBytesPerSec: Long = 0L,
    val simultaneousDownloads: Int = 3,
) {
    val isSelectionMode: Boolean
        get() = selectedIds.isNotEmpty()
}
