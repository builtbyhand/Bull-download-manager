package com.mizan.bulldm.ui.screens.add

import com.mizan.bulldm.core.model.Category
import com.mizan.bulldm.core.network.ProbeResult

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
) {
    val canDownload: Boolean
        get() = probeState is ProbeUiState.Success &&
            fileName.isNotBlank() &&
            (!isDuplicate || duplicateConfirmed) &&
            !isSubmitting
}
