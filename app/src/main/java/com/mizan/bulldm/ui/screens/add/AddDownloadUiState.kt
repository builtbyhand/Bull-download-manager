package com.mizan.bulldm.ui.screens.add

import com.mizan.bulldm.core.model.Category
import com.mizan.bulldm.core.model.ChecksumType
import com.mizan.bulldm.core.network.ProbeResult
import com.mizan.bulldm.core.util.Hashing
import com.mizan.bulldm.engine.hls.HlsVariant
import com.mizan.bulldm.engine.torrent.TorrentFileEntry

sealed interface ProbeUiState {
    data object Idle : ProbeUiState
    data object Loading : ProbeUiState
    data class Success(val result: ProbeResult) : ProbeUiState
    data class Error(val message: String) : ProbeUiState
}

data class AddDownloadUiState(
    val url: String = "",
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
) {
    val isChecksumValid: Boolean
        get() = Hashing.isValidHex(checksumValue, checksumType)

    val selectedTorrentBytes: Long
        get() = torrentFiles.filter { it.index in selectedFileIndices }.sumOf { it.size }

    val canDownload: Boolean
        get() = when {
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
