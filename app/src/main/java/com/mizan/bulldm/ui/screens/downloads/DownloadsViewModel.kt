package com.mizan.bulldm.ui.screens.downloads

import android.Manifest
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import androidx.core.content.ContextCompat
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.mizan.bulldm.R
import com.mizan.bulldm.core.datastore.SettingsRepository
import com.mizan.bulldm.core.model.DownloadTask
import com.mizan.bulldm.core.storage.StorageManager
import com.mizan.bulldm.data.DownloadController
import dagger.hilt.android.lifecycle.HiltViewModel
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.receiveAsFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import javax.inject.Inject

sealed interface DownloadsEvent {
    data object RequestNotificationPermission : DownloadsEvent
    data object RequestStoragePermission : DownloadsEvent
    data class ShowSnackbar(val message: String) : DownloadsEvent
    data class OpenFile(val intent: Intent) : DownloadsEvent
}

@HiltViewModel
class DownloadsViewModel @Inject constructor(
    @param:ApplicationContext private val context: Context,
    private val downloadController: DownloadController,
    private val settingsRepository: SettingsRepository,
    private val storageManager: StorageManager,
) : ViewModel() {
    private val showAddSheetFlow = MutableStateFlow(false)

    private val _events = Channel<DownloadsEvent>(Channel.BUFFERED)
    val events = _events.receiveAsFlow()

    val uiState: StateFlow<DownloadsUiState> = combine(
        downloadController.allDownloads,
        downloadController.liveProgress,
        showAddSheetFlow,
    ) { tasks, liveMap, showAdd ->
        DownloadsUiState(
            items = tasks.map { task ->
                DownloadItemUi(
                    task = task,
                    liveProgress = liveMap[task.id],
                )
            },
            showAddSheet = showAdd,
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000L),
        initialValue = DownloadsUiState(),
    )

    fun onAddClick() {
        viewModelScope.launch {
            if (Build.VERSION.SDK_INT < Build.VERSION_CODES.Q) {
                val granted = ContextCompat.checkSelfPermission(
                    context,
                    Manifest.permission.WRITE_EXTERNAL_STORAGE,
                ) == PackageManager.PERMISSION_GRANTED
                if (!granted) {
                    _events.send(DownloadsEvent.RequestStoragePermission)
                    return@launch
                }
            }
            checkNotificationPermissionAndOpenSheet()
        }
    }

    fun onStoragePermissionResult(granted: Boolean) {
        viewModelScope.launch {
            if (granted) {
                checkNotificationPermissionAndOpenSheet()
            } else {
                _events.send(
                    DownloadsEvent.ShowSnackbar(
                        context.getString(R.string.snackbar_storage_permission_required),
                    ),
                )
            }
        }
    }

    fun onNotificationPermissionResult(granted: Boolean) {
        viewModelScope.launch {
            if (!granted) {
                val settings = settingsRepository.getSettings()
                if (!settings.notificationsDeniedPromptShown) {
                    settingsRepository.markNotificationsDeniedPromptShown()
                    _events.send(
                        DownloadsEvent.ShowSnackbar(
                            context.getString(R.string.snackbar_notifications_off),
                        ),
                    )
                }
            }
            showAddSheetFlow.value = true
        }
    }

    fun onDismissAddSheet() {
        showAddSheetFlow.value = false
    }

    fun onPause(downloadId: String) {
        downloadController.pause(downloadId)
    }

    fun onResume(downloadId: String) {
        downloadController.resume(downloadId)
    }

    fun onRetry(downloadId: String) {
        downloadController.retry(downloadId)
    }

    fun onOpenFile(task: DownloadTask) {
        val uri = storageManager.getShareableUri(task.destinationType, task.destinationUri)
        if (uri == null) {
            viewModelScope.launch {
                _events.send(
                    DownloadsEvent.ShowSnackbar(context.getString(R.string.error_no_app_to_open)),
                )
            }
            return
        }
        val intent = Intent(Intent.ACTION_VIEW).apply {
            setDataAndType(uri, task.mimeType ?: "*/*")
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
        }
        viewModelScope.launch {
            _events.send(DownloadsEvent.OpenFile(intent))
        }
    }

    private suspend fun checkNotificationPermissionAndOpenSheet() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            val granted = ContextCompat.checkSelfPermission(
                context,
                Manifest.permission.POST_NOTIFICATIONS,
            ) == PackageManager.PERMISSION_GRANTED
            if (!granted) {
                val settings = settingsRepository.getSettings()
                if (!settings.notificationsDeniedPromptShown) {
                    _events.send(DownloadsEvent.RequestNotificationPermission)
                    return
                }
            }
        }
        showAddSheetFlow.value = true
    }
}
