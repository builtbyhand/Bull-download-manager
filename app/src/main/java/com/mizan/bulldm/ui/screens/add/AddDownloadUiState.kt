package com.mizan.bulldm.ui.screens.add

import com.mizan.bulldm.core.model.Category
import com.mizan.bulldm.core.model.ChecksumType
import com.mizan.bulldm.core.network.ProbeResult
import com.mizan.bulldm.core.util.Hashing
import com.mizan.bulldm.engine.dash.DashAudioRepresentation
import com.mizan.bulldm.engine.dash.DashVideoRepresentation
import com.mizan.bulldm.engine.ftp.FtpUrlParser
import com.mizan.bulldm.engine.hls.HlsVariant
import com.mizan.bulldm.engine.torrent.TorrentFileEntry

enum class AddMode {
    SINGLE,
    MULTIPLE,
    WEB_PAGE,
}

enum class WebPageFilter {
    FILES_ONLY,
    ALL_LINKS,
}

enum class BatchLinkStatus {
    CHECKING,
    READY,
    UNREACHABLE,
}

data class BatchLinkItem(
    val url: String,
    val isMagnet: Boolean = false,
    val isFtp: Boolean = false,
    val fileName: String = "",
    val host: String = "",
    val category: Category = Category.OTHER,
    val isKnownFile: Boolean = false,
    val isProbed: Boolean = false,
    val totalBytes: Long = -1L,
    val mimeType: String? = null,
    val supportsRanges: Boolean = false,
    val etag: String? = null,
    val lastModified: String? = null,
    val finalUrl: String? = null,
    val status: BatchLinkStatus = BatchLinkStatus.CHECKING,
    val isDuplicate: Boolean = false,
    val isChecked: Boolean = true,
)

sealed interface ProbeUiState {
    data object Idle : ProbeUiState
    data object Loading : ProbeUiState
    data class Success(val result: ProbeResult) : ProbeUiState
    data class Error(val message: String) : ProbeUiState
}

data class AddDownloadUiState(
    val addMode: AddMode = AddMode.SINGLE,
    val url: String = "",
    val clipboardLink: String? = null,
    val fileName: String = "",
    val category: Category = Category.OTHER,
    val probeState: ProbeUiState = ProbeUiState.Idle,
    val isDuplicate: Boolean = false,
    val duplicateConfirmed: Boolean = false,
    val isSubmitting: Boolean = false,
    val showAdvanced: Boolean = false,
    val connections: Int = 8,
    val referer: String = "",
    val cookie: String = "",
    val userAgent: String = "",
    val ftpUsername: String = "",
    val ftpPassword: String = "",
    val checksumType: ChecksumType = ChecksumType.NONE,
    val checksumValue: String = "",
    val treeUri: String? = null,
    val saveToName: String? = null,
    val isTorrent: Boolean = false,
    val torrentInfoHash: String? = null,
    val torrentFiles: List<TorrentFileEntry> = emptyList(),
    val selectedFileIndices: Set<Int> = emptySet(),
    val showIpWarningDialog: Boolean = false,
    val isHls: Boolean = false,
    val hlsVariants: List<HlsVariant> = emptyList(),
    val selectedHlsVariantUrl: String? = null,
    val isDash: Boolean = false,
    val dashVideoReps: List<DashVideoRepresentation> = emptyList(),
    val dashAudioReps: List<DashAudioRepresentation> = emptyList(),
    val selectedDashVideoId: String? = null,
    val selectedDashAudioId: String? = null,
    val batchRawText: String = "",
    val batchItems: List<BatchLinkItem> = emptyList(),
    val batchSkippedCount: Int = 0,
    val batchDuplicateCount: Int = 0,
    val batchTruncated: Boolean = false,
    val batchHasTorrentFileHint: Boolean = false,
    val batchStartNow: Boolean = true,
    val batchFileError: String? = null,
    val webPageUrl: String = "",
    val webPageLoading: Boolean = false,
    val webPageError: String? = null,
    val webPageSearched: Boolean = false,
    val webPageFilter: WebPageFilter = WebPageFilter.FILES_ONLY,
    val webPageCategoryFilter: Category? = null,
    val webPageItems: List<BatchLinkItem> = emptyList(),
    val webPageTotalFound: Int = 0,
    val webPageHasMoreThan500: Boolean = false,
    val webPageStartNow: Boolean = true,
    val scheduleEnabled: Boolean = false,
    val startScheduled: Boolean = false,
) {
    val isFtp: Boolean
        get() = FtpUrlParser.isFtpUrl(url)

    val isUnencryptedFtp: Boolean
        get() = FtpUrlParser.isUnencryptedFtpUrl(url)

    val dashEstimatedBytes: Long
        get() {
            val v = dashVideoReps.firstOrNull { it.id == selectedDashVideoId }?.estimatedBytes ?: 0L
            val a = dashAudioReps.firstOrNull { it.id == selectedDashAudioId }?.estimatedBytes ?: 0L
            val sum = (if (v > 0L) v else 0L) + (if (a > 0L) a else 0L)
            return if (sum > 0L) sum else -1L
        }

    val isChecksumValid: Boolean
        get() = Hashing.isValidHex(checksumValue, checksumType)

    val selectedTorrentBytes: Long
        get() = torrentFiles.filter { it.index in selectedFileIndices }.sumOf { it.size }

    val batchCheckedCount: Int
        get() = batchItems.count { it.isChecked }

    val batchSelectedBytes: Long
        get() = batchItems.filter { it.isChecked && it.totalBytes > 0L }.sumOf { it.totalBytes }

    val batchCheckingCheckedCount: Int
        get() = batchItems.count { it.isChecked && it.status == BatchLinkStatus.CHECKING }

    val webPageBaseFilteredItems: List<BatchLinkItem>
        get() = when (webPageFilter) {
            WebPageFilter.FILES_ONLY -> webPageItems.filter { it.isKnownFile }
            WebPageFilter.ALL_LINKS -> webPageItems
        }

    val webPageCategoryCounts: Map<Category, Int>
        get() = webPageBaseFilteredItems.groupingBy { it.category }.eachCount()

    val webPageVisibleItems: List<BatchLinkItem>
        get() {
            val base = webPageBaseFilteredItems
            val cat = webPageCategoryFilter ?: return base
            return base.filter { it.category == cat }
        }

    val webPageCheckedCount: Int
        get() = webPageVisibleItems.count { it.isChecked }

    val webPageSelectedBytes: Long
        get() = webPageVisibleItems.filter { it.isChecked && it.totalBytes > 0L }.sumOf { it.totalBytes }

    val webPageCheckingCheckedCount: Int
        get() = webPageVisibleItems.count { it.isChecked && it.status == BatchLinkStatus.CHECKING }

    val canDownload: Boolean
        get() = when {
            addMode == AddMode.MULTIPLE ->
                batchCheckedCount > 0 && batchCheckingCheckedCount == 0 && !isSubmitting
            addMode == AddMode.WEB_PAGE ->
                webPageCheckedCount > 0 && webPageCheckingCheckedCount == 0 && !isSubmitting && !webPageLoading
            isTorrent -> {
                val selectionOk = if (torrentFiles.isNotEmpty()) {
                    selectedFileIndices.isNotEmpty() && fileName.isNotBlank()
                } else {
                    url.startsWith("magnet:", ignoreCase = true) && torrentInfoHash != null
                }
                selectionOk && (!isDuplicate || duplicateConfirmed) && !isSubmitting
            }
            isHls -> {
                probeState is ProbeUiState.Success &&
                    fileName.isNotBlank() &&
                    (!isDuplicate || duplicateConfirmed) &&
                    !isSubmitting &&
                    (hlsVariants.isEmpty() || selectedHlsVariantUrl != null)
            }
            else -> {
                probeState is ProbeUiState.Success &&
                    fileName.isNotBlank() &&
                    (!isDuplicate || duplicateConfirmed) &&
                    isChecksumValid &&
                    !isSubmitting
            }
        }
}
