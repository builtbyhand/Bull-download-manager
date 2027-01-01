package com.mizan.bulldm.ui.screens.downloads

import android.Manifest
import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import androidx.core.content.ContextCompat
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.mizan.bulldm.R
import com.mizan.bulldm.core.datastore.SettingsRepository
import com.mizan.bulldm.core.model.Category
import com.mizan.bulldm.core.model.DownloadStatus
import com.mizan.bulldm.core.model.DownloadTask
import com.mizan.bulldm.core.model.SortOrder
import com.mizan.bulldm.core.storage.StorageManager
import com.mizan.bulldm.data.DownloadController
import com.mizan.bulldm.di.IoDispatcher
import com.mizan.bulldm.engine.ScheduleWindowCalculator
import dagger.hilt.android.lifecycle.HiltViewModel
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.receiveAsFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.time.LocalTime
import java.time.ZonedDateTime
import java.time.format.DateTimeFormatter
import java.time.format.FormatStyle
import java.time.format.TextStyle
import java.util.Locale
import javax.inject.Inject

sealed interface DownloadsEvent {
    data object RequestNotificationPermission : DownloadsEvent
    data object RequestStoragePermission : DownloadsEvent
    data class ShowSnackbar(val message: String) : DownloadsEvent
    data class LaunchIntent(val intent: Intent) : DownloadsEvent
    data class LaunchIntents(val intents: List<Intent>, val notFoundMessage: String) : DownloadsEvent
}

private data class FilterState(
    val selectedTab: StatusTab = StatusTab.ALL,
    val selectedCategory: Category? = null,
    val searchQuery: String = "",
    val isSearchActive: Boolean = false,
    val showAddSheet: Boolean = false,
)

@HiltViewModel
class DownloadsViewModel @Inject constructor(
    @ApplicationContext private val context: Context,
    private val downloadController: DownloadController,
    private val settingsRepository: SettingsRepository,
    private val storageManager: StorageManager,
    @param:IoDispatcher private val ioDispatcher: CoroutineDispatcher,
) : ViewModel() {
    private val filterState = MutableStateFlow(FilterState())
    private val completedFileExistsCache = MutableStateFlow<Map<Pair<String, String?>, Boolean>>(emptyMap())

    private val _events = Channel<DownloadsEvent>(Channel.BUFFERED)
    val events = _events.receiveAsFlow()

    init {
        viewModelScope.launch {
            downloadController.allDownloads
                .map { tasks ->
                    tasks
                        .filter { it.status == DownloadStatus.COMPLETED }
                        .map { Triple(it.id, it.destinationType, it.destinationUri) }
                }
                .distinctUntilChanged()
                .collect { completed ->
                    updateCompletedFileCache(completed)
                }
        }
    }

    fun refreshCompletedFileChecks() {
        viewModelScope.launch {
            val completed = downloadController.allDownloads.first()
                .filter { it.status == DownloadStatus.COMPLETED }
                .map { Triple(it.id, it.destinationType, it.destinationUri) }
            updateCompletedFileCache(completed)
        }
    }

    private suspend fun updateCompletedFileCache(
        completed: List<Triple<String, com.mizan.bulldm.core.model.DestinationType, String?>>,
    ) {
        val updated = withContext(ioDispatcher) {
            completed.associate { (id, destType, destUri) ->
                (id to destUri) to storageManager.outputExists(destType, destUri)
            }
        }
        completedFileExistsCache.value = updated
    }

    val uiState: StateFlow<DownloadsUiState> = combine(
        downloadController.allDownloads,
        downloadController.liveProgress,
        settingsRepository.settingsFlow,
        filterState,
        completedFileExistsCache,
    ) { tasks, liveMap, settings, filter, fileExistsMap ->
        val activeTasks = tasks.filter { it.status in activeStatuses }
        val scheduledTasks = tasks.filter { it.status == DownloadStatus.SCHEDULED }
        val completedTasks = tasks.filter { it.status == DownloadStatus.COMPLETED }
        val failedTasks = tasks.filter { it.status == DownloadStatus.FAILED }

        val tabFiltered = when (filter.selectedTab) {
            StatusTab.ALL -> tasks
            StatusTab.ACTIVE -> activeTasks
            StatusTab.SCHEDULED -> scheduledTasks
            StatusTab.COMPLETED -> completedTasks
            StatusTab.FAILED -> failedTasks
        }

        val categoryFiltered = if (filter.selectedCategory == null) {
            tabFiltered
        } else {
            tabFiltered.filter { it.category == filter.selectedCategory }
        }

        val query = filter.searchQuery.trim()
        val searchFiltered = if (query.isEmpty()) {
            categoryFiltered
        } else {
            categoryFiltered.filter { it.fileName.contains(query, ignoreCase = true) }
        }

        val sorted = when (settings.sortOrder) {
            SortOrder.NEWEST_FIRST -> searchFiltered.sortedByDescending { it.createdAt }
            SortOrder.OLDEST_FIRST -> searchFiltered.sortedBy { it.createdAt }
            SortOrder.NAME_AZ -> searchFiltered.sortedBy { it.fileName.lowercase() }
            SortOrder.LARGEST_FIRST -> searchFiltered.sortedByDescending {
                if (it.totalBytes > 0L) it.totalBytes else it.downloadedBytes
            }
        }

        val locale = Locale.getDefault()
        val timeFmt = DateTimeFormatter.ofLocalizedTime(FormatStyle.SHORT).withLocale(locale)
        val now = ZonedDateTime.now()
        val nextStart = ScheduleWindowCalculator.nextWindowStart(settings, now)
        val scheduleStartLabel = if (nextStart != null) {
            val t = nextStart.toLocalTime().format(timeFmt)
            if (nextStart.toLocalDate() == now.toLocalDate()) {
                t
            } else {
                "${nextStart.dayOfWeek.getDisplayName(TextStyle.SHORT, locale)} $t"
            }
        } else {
            LocalTime.of(settings.scheduleStartHour, settings.scheduleStartMinute).format(timeFmt)
        }

        val downloadingTasks = tasks.filter {
            it.status == DownloadStatus.DOWNLOADING || it.status == DownloadStatus.CONNECTING
        }
        val totalSpeed = downloadingTasks.sumOf { liveMap[it.id]?.speedBytesPerSec ?: 0L }

        DownloadsUiState(
            items = sorted.map { task ->
                val exists = task.status == DownloadStatus.COMPLETED &&
                    (fileExistsMap[task.id to task.destinationUri] == true)
                DownloadItemUi(
                    task = task,
                    liveProgress = liveMap[task.id],
                    fileExists = exists,
                )
            },
            selectedTab = filter.selectedTab,
            allCount = tasks.size,
            activeCount = activeTasks.size,
            downloadingCount = downloadingTasks.size,
            totalSpeedBytesPerSec = totalSpeed,
            scheduledCount = scheduledTasks.size,
            completedCount = completedTasks.size,
            failedCount = failedTasks.size,
            scheduleStartLabel = scheduleStartLabel,
            selectedCategory = filter.selectedCategory,
            searchQuery = filter.searchQuery,
            isSearchActive = filter.isSearchActive,
            sortOrder = settings.sortOrder,
            showAddSheet = filter.showAddSheet,
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000L),
        initialValue = DownloadsUiState(),
    )

    fun onTabSelected(tab: StatusTab) {
        filterState.update { it.copy(selectedTab = tab) }
    }

    fun onCategorySelected(category: Category?) {
        filterState.update { it.copy(selectedCategory = category) }
    }

    fun onSearchActiveChanged(active: Boolean) {
        filterState.update {
            if (active) it.copy(isSearchActive = true) else it.copy(isSearchActive = false, searchQuery = "")
        }
    }

    fun onSearchQueryChanged(query: String) {
        filterState.update { it.copy(searchQuery = query) }
    }

    fun onSortOrderSelected(sortOrder: SortOrder) {
        viewModelScope.launch {
            settingsRepository.setSortOrder(sortOrder)
        }
    }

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
            filterState.update { it.copy(showAddSheet = true) }
        }
    }

    fun onDismissAddSheet() {
        filterState.update { it.copy(showAddSheet = false) }
    }

    fun onPause(downloadId: String) = downloadController.pause(downloadId)
    fun onResume(downloadId: String) = downloadController.resume(downloadId)
    fun onStartNow(downloadId: String) = downloadController.startNow(downloadId)
    fun onRetry(downloadId: String) = downloadController.retry(downloadId)
    fun onCancel(downloadId: String) = downloadController.cancel(downloadId)
    fun onDelete(downloadId: String, deleteFile: Boolean) = downloadController.delete(downloadId, deleteFile)
    fun onPauseAll() = downloadController.pauseAll()
    fun onResumeAll() = downloadController.resumeAll()
    fun onClearCompleted() = downloadController.clearCompleted()
    fun onRedownload(task: DownloadTask) = downloadController.redownload(task)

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
            _events.send(DownloadsEvent.LaunchIntent(intent))
        }
    }

    fun onShowInFolder(task: DownloadTask) {
        if (task.status != DownloadStatus.COMPLETED) return
        val intents = storageManager.buildShowInFolderIntents(task)
        viewModelScope.launch {
            _events.send(
                DownloadsEvent.LaunchIntents(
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
            _events.send(DownloadsEvent.LaunchIntent(chooser))
        }
    }

    fun onCopyLink(url: String) {
        val clipboard = context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
        clipboard.setPrimaryClip(ClipData.newPlainText(url, url))
        viewModelScope.launch {
            _events.send(DownloadsEvent.ShowSnackbar(context.getString(R.string.snackbar_link_copied)))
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
        filterState.update { it.copy(showAddSheet = true) }
    }

    companion object {
        private val activeStatuses = setOf(
            DownloadStatus.QUEUED,
            DownloadStatus.CONNECTING,
            DownloadStatus.DOWNLOADING,
            DownloadStatus.PAUSED,
            DownloadStatus.WAITING_NETWORK,
            DownloadStatus.WAITING_WIFI,
            DownloadStatus.PROCESSING,
        )
    }
}
