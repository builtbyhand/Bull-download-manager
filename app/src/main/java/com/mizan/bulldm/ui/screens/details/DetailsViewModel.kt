package com.mizan.bulldm.ui.screens.details

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.mizan.bulldm.R
import com.mizan.bulldm.core.database.HostLimitDao
import com.mizan.bulldm.core.database.HostLimitEntity
import com.mizan.bulldm.core.datastore.SettingsRepository
import com.mizan.bulldm.core.model.DownloadStatus
import com.mizan.bulldm.core.model.DownloadTask
import com.mizan.bulldm.core.model.DownloadType
import com.mizan.bulldm.core.storage.StorageManager
import com.mizan.bulldm.data.DownloadController
import com.mizan.bulldm.di.IoDispatcher
import dagger.hilt.android.lifecycle.HiltViewModel
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.flowOn
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.receiveAsFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import javax.inject.Inject

sealed interface DetailsEvent {
    data class ShowSnackbar(val message: String) : DetailsEvent
    data class LaunchIntent(val intent: Intent) : DetailsEvent
    data class LaunchIntents(val intents: List<Intent>, val notFoundMessage: String) : DetailsEvent
    data object Deleted : DetailsEvent
}

@OptIn(ExperimentalCoroutinesApi::class)
@HiltViewModel
class DetailsViewModel @Inject constructor(
    @ApplicationContext private val context: Context,
    private val downloadController: DownloadController,
    private val storageManager: StorageManager,
    private val hostLimitDao: HostLimitDao,
    private val settingsRepository: SettingsRepository,
    @param:IoDispatcher private val ioDispatcher: CoroutineDispatcher,
) : ViewModel() {
    private val downloadIdFlow = MutableStateFlow<String?>(null)

    private val _events = Channel<DetailsEvent>(Channel.BUFFERED)
    val events = _events.receiveAsFlow()

    val uiState: StateFlow<DetailsUiState> = downloadIdFlow
        .flatMapLatest { id ->
            if (id == null) {
                flowOf(DetailsUiState(isLoading = false))
            } else {
                val taskFlow = downloadController.observeById(id)
                val hostLimitFlow = taskFlow
                    .map { task ->
                        if (task != null && task.type == DownloadType.HTTP) {
                            HostLimitEntity.extractHost(task.finalUrl ?: task.url)
                        } else {
                            null
                        }
                    }
                    .distinctUntilChanged()
                    .flatMapLatest { host ->
                        if (host == null) flowOf(null) else hostLimitDao.observeByHost(host)
                    }

                combine(
                    taskFlow,
                    downloadController.observeSegments(id),
                    downloadController.liveProgress,
                    settingsRepository.settingsFlow,
                    hostLimitFlow,
                ) { task, segments, liveMap, settings, hostLimit ->
                    val exists = task?.status == DownloadStatus.COMPLETED &&
                        storageManager.outputExists(task.destinationType, task.destinationUri)
                    val limitedConnections = if (
                        task != null &&
                        task.type == DownloadType.HTTP &&
                        task.supportsRanges &&
                        task.totalBytes > 0L &&
                        hostLimit != null &&
                        hostLimit.maxConnections < settings.connectionsPerDownload
                    ) {
                        minOf(task.connections, hostLimit.maxConnections).coerceAtLeast(1)
                    } else {
                        null
                    }
                    DetailsUiState(
                        task = task,
                        liveProgress = liveMap[id],
                        segments = segments,
                        hostLimitConnections = limitedConnections,
                        fileExists = exists,
                        isLoading = false,
                    )
                }.flowOn(ioDispatcher)
            }
        }
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5_000L),
            initialValue = DetailsUiState(),
        )

    val speedHistory: StateFlow<List<Long>> = downloadIdFlow
        .flatMapLatest { id ->
            if (id == null) {
                flowOf(emptyList())
            } else {
                flow {
                    val samples = ArrayDeque<Long>(60)
                    while (true) {
                        val speed = downloadController.liveProgress.value[id]?.speedBytesPerSec ?: 0L
                        val isActive = uiState.value.task?.let {
                            it.status == DownloadStatus.DOWNLOADING || it.status == DownloadStatus.CONNECTING
                        } ?: false
                        if (isActive || samples.isNotEmpty()) {
                            if (samples.size >= 60) {
                                samples.removeFirst()
                            }
                            samples.addLast(speed)
                            emit(samples.toList())
                        }
                        delay(1_000L)
                    }
                }
            }
        }
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5_000L),
            initialValue = emptyList(),
        )

    fun setDownloadId(id: String) {
        if (downloadIdFlow.value != id) {
            downloadIdFlow.value = id
        }
    }

    fun onPause(id: String) = downloadController.pause(id)
    fun onResume(id: String) = downloadController.resume(id)
    fun onStartNow(id: String) = downloadController.startNow(id)
    fun onRetry(id: String) = downloadController.retry(id)

    fun onCancel(id: String) {
        downloadController.cancel(id)
        viewModelScope.launch {
            _events.send(DetailsEvent.Deleted)
        }
    }

    fun onDelete(id: String, deleteFile: Boolean) {
        downloadController.delete(id, deleteFile)
        viewModelScope.launch {
            _events.send(DetailsEvent.Deleted)
        }
    }

    fun onOpen(task: DownloadTask) {
        val uri = storageManager.getShareableUri(task.destinationType, task.destinationUri)
        if (uri == null) {
            viewModelScope.launch {
                _events.send(DetailsEvent.ShowSnackbar(context.getString(R.string.error_no_app_to_open)))
            }
            return
        }
        val intent = Intent(Intent.ACTION_VIEW).apply {
            setDataAndType(uri, task.mimeType ?: "*/*")
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
        }
        viewModelScope.launch {
            _events.send(DetailsEvent.LaunchIntent(intent))
        }
    }

    fun onShowInFolder(task: DownloadTask) {
        if (task.status != DownloadStatus.COMPLETED) return
        val intents = storageManager.buildShowInFolderIntents(task)
        viewModelScope.launch {
            _events.send(
                DetailsEvent.LaunchIntents(
                    intents = intents,
                    notFoundMessage = context.getString(R.string.error_no_file_manager),
                ),
            )
        }
    }

    fun onShare(task: DownloadTask) {
        val uri = storageManager.getShareableUri(task.destinationType, task.destinationUri) ?: return
        val shareIntent = Intent(Intent.ACTION_SEND).apply {
            type = task.mimeType ?: "*/*"
            putExtra(Intent.EXTRA_STREAM, uri)
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
        }
        val chooser = Intent.createChooser(shareIntent, task.fileName)
        viewModelScope.launch {
            _events.send(DetailsEvent.LaunchIntent(chooser))
        }
    }

    fun onCopyUrl(url: String) {
        val clipboard = context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
        clipboard.setPrimaryClip(ClipData.newPlainText(url, url))
        viewModelScope.launch {
            _events.send(DetailsEvent.ShowSnackbar(context.getString(R.string.snackbar_link_copied)))
        }
    }

    fun onCopyValue(value: String) {
        val clipboard = context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
        clipboard.setPrimaryClip(ClipData.newPlainText(value, value))
    }
}
