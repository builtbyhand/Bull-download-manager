package com.mizan.bulldm.ui.screens.add

import com.mizan.bulldm.core.model.Category
import com.mizan.bulldm.core.model.ChecksumType
import com.mizan.bulldm.core.network.ProbeResult
import com.mizan.bulldm.core.util.Hashing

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
) {
    val isChecksumValid: Boolean
        get() = Hashing.isValidHex(checksumValue, checksumType)

    val canDownload: Boolean
        get() = probeState is ProbeUiState.Success &&
            fileName.isNotBlank() &&
            (!isDuplicate || duplicateConfirmed) &&
            isChecksumValid &&
            !isSubmitting
}
