package com.mizan.bulldm.engine

import com.mizan.bulldm.core.datastore.SettingsRepository
import com.mizan.bulldm.core.model.DownloadStatus
import com.mizan.bulldm.core.model.LiveProgress
import com.mizan.bulldm.core.network.ConnectivityObserver
import com.mizan.bulldm.core.storage.StorageManager
import com.mizan.bulldm.data.DownloadRepository
import com.mizan.bulldm.di.IoDispatcher
import com.mizan.bulldm.engine.http.DownloadOutcome
import com.mizan.bulldm.engine.http.HttpDownloader
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.receiveAsFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import java.util.concurrent.atomic.AtomicLong
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class DownloadScheduler @Inject constructor(
    private val repository: DownloadRepository,
    private val settingsRepository: SettingsRepository,
    private val httpDownloader: HttpDownloader,
    private val storageManager: StorageManager,
    private val connectivityObserver: ConnectivityObserver,
    @param:IoDispatcher private val ioDispatcher: CoroutineDispatcher,
) {
    private val scope = CoroutineScope(SupervisorJob() + ioDispatcher)
    private val scheduleMutex = Mutex()

    private var activeJob: Job? = null
    private var activeDownloadId: String? = null
    private var tickerJob: Job? = null

    private val _liveProgress = MutableStateFlow<Map<String, LiveProgress>>(emptyMap())
    val liveProgress: StateFlow<Map<String, LiveProgress>> = _liveProgress.asStateFlow()

    private val _isTransferring = MutableStateFlow(false)
    val isTransferring: StateFlow<Boolean> = _isTransferring.asStateFlow()

    private val _events = Channel<EngineEvent>(Channel.BUFFERED)
    val events: Flow<EngineEvent> = _events.receiveAsFlow()

    private val currentDownloaded = AtomicLong(0L)
    private val currentTotal = AtomicLong(-1L)
    private val speedMeter = SpeedMeter()

    init {
        scope.launch {
            connectivityObserver.status.collect { status ->
                val settings = settingsRepository.getSettings()
                val networkOk = if (settings.wifiOnly) {
                    status.isConnected && status.isWifiOrEthernet
                } else {
                    status.isConnected
                }
                if (networkOk) {
                    val moved = repository.updateStatusesBulk(
                        oldStatuses = listOf(DownloadStatus.WAITING_NETWORK, DownloadStatus.WAITING_WIFI),
                        newStatus = DownloadStatus.QUEUED,
                    )
                    if (moved > 0) {
                        kick()
                    }
                }
            }
        }
    }

    fun kick() {
        scope.launch {
            scheduleNext()
        }
    }

    suspend fun hasPendingWork(): Boolean {
        val active = repository.getByStatuses(
            listOf(
                DownloadStatus.QUEUED,
                DownloadStatus.CONNECTING,
                DownloadStatus.DOWNLOADING,
                DownloadStatus.WAITING_NETWORK,
                DownloadStatus.WAITING_WIFI,
                DownloadStatus.PROCESSING,
            ),
        )
        return active.isNotEmpty()
    }

    suspend fun pause(downloadId: String, message: String? = null) {
        scheduleMutex.withLock {
            if (activeDownloadId == downloadId) {
                activeJob?.cancel()
                activeJob = null
                activeDownloadId = null
                stopTicker(downloadId)
                _isTransferring.value = false
            }
            val latestBytes = currentDownloaded.get()
            if (latestBytes > 0L) {
                repository.updateProgress(downloadId, latestBytes)
            }
            repository.updateStatus(downloadId, DownloadStatus.PAUSED, message)
        }
        kick()
    }

    suspend fun pauseAll(message: String? = null) {
        scheduleMutex.withLock {
            val runningId = activeDownloadId
            activeJob?.cancel()
            activeJob = null
            activeDownloadId = null
            if (runningId != null) {
                stopTicker(runningId)
            }
            _isTransferring.value = false

            val active = repository.getByStatuses(
                listOf(
                    DownloadStatus.QUEUED,
                    DownloadStatus.CONNECTING,
                    DownloadStatus.DOWNLOADING,
                    DownloadStatus.WAITING_NETWORK,
                    DownloadStatus.WAITING_WIFI,
                ),
            )
            active.forEach { task ->
                repository.updateStatus(task.id, DownloadStatus.PAUSED, message)
            }
        }
    }

    suspend fun cancel(downloadId: String) {
        scheduleMutex.withLock {
            if (activeDownloadId == downloadId) {
                activeJob?.cancel()
                activeJob = null
                activeDownloadId = null
                stopTicker(downloadId)
                _isTransferring.value = false
            }
            val task = repository.getById(downloadId)
            if (task != null) {
                storageManager.deleteOutput(task.destinationType, task.destinationUri)
                repository.deleteById(downloadId)
            }
        }
        kick()
    }

    private suspend fun scheduleNext() {
        scheduleMutex.withLock {
            if (activeJob?.isActive == true) return
            val next = repository.getNextQueued() ?: return
            val settings = settingsRepository.getSettings()

            if (!connectivityObserver.isNetworkAvailable(settings.wifiOnly)) {
                val netStatus = connectivityObserver.status.value
                val waitingStatus = if (settings.wifiOnly && netStatus.isConnected && !netStatus.isWifiOrEthernet) {
                    DownloadStatus.WAITING_WIFI
                } else {
                    DownloadStatus.WAITING_NETWORK
                }
                repository.updateStatus(next.id, waitingStatus)
                return
            }

            activeDownloadId = next.id
            currentDownloaded.set(next.downloadedBytes)
            currentTotal.set(next.totalBytes)
            speedMeter.reset()
            repository.updateStatus(next.id, DownloadStatus.CONNECTING)

            activeJob = scope.launch {
                runDownload(next.id, settings.wifiOnly)
            }
        }
    }

    private suspend fun runDownload(downloadId: String, wifiOnly: Boolean) {
        val task = repository.getById(downloadId) ?: return
        startTicker(downloadId)
        repository.updateStatus(downloadId, DownloadStatus.DOWNLOADING)

        val outcome = try {
            httpDownloader.downloadSingleConnection(
                initialTask = task,
                wifiOnly = wifiOnly,
                speedMeter = speedMeter,
                onProgress = { downloaded, total ->
                    currentDownloaded.set(downloaded)
                    currentTotal.set(total)
                },
                onTransferringChanged = { transferring ->
                    _isTransferring.value = transferring
                },
            )
        } finally {
            _isTransferring.value = false
            stopTicker(downloadId)
        }

        val updatedTask = repository.getById(downloadId) ?: task
        when (outcome) {
            is DownloadOutcome.Completed -> {
                repository.markCompleted(
                    id = downloadId,
                    downloadedBytes = outcome.totalBytes,
                    totalBytes = outcome.totalBytes,
                    completedAt = System.currentTimeMillis(),
                )
                val completedTask = repository.getById(downloadId) ?: updatedTask
                _events.trySend(EngineEvent.Completed(completedTask))
            }
            is DownloadOutcome.Failed -> {
                repository.updateProgress(downloadId, currentDownloaded.get())
                repository.updateStatus(downloadId, DownloadStatus.FAILED, outcome.message)
                val failedTask = repository.getById(downloadId) ?: updatedTask
                _events.trySend(EngineEvent.Failed(failedTask, outcome.message))
            }
            DownloadOutcome.NetworkLost -> {
                repository.updateProgress(downloadId, currentDownloaded.get())
                val netStatus = connectivityObserver.status.value
                val waitingStatus = if (wifiOnly && netStatus.isConnected && !netStatus.isWifiOrEthernet) {
                    DownloadStatus.WAITING_WIFI
                } else {
                    DownloadStatus.WAITING_NETWORK
                }
                repository.updateStatus(downloadId, waitingStatus)
            }
            DownloadOutcome.Cancelled -> Unit
        }

        scheduleMutex.withLock {
            if (activeDownloadId == downloadId) {
                activeDownloadId = null
                activeJob = null
            }
        }
        scheduleNext()
    }

    private fun startTicker(downloadId: String) {
        tickerJob?.cancel()
        tickerJob = scope.launch {
            while (isActive) {
                delay(SpeedMeter.SAMPLE_INTERVAL_MS)
                val downloaded = currentDownloaded.get()
                val total = currentTotal.get()
                val speed = speedMeter.sampleAndGetSpeed()
                val eta = if (total > 0L && speed >= 1024L) {
                    ((total - downloaded).coerceAtLeast(0L)) / speed
                } else {
                    null
                }
                val fraction = if (total > 0L) {
                    (downloaded.toFloat() / total.toFloat()).coerceIn(0f, 1f)
                } else {
                    0f
                }
                _liveProgress.update { map ->
                    map + (
                        downloadId to LiveProgress(
                            downloadId = downloadId,
                            downloadedBytes = downloaded,
                            totalBytes = total,
                            speedBytesPerSec = speed,
                            etaSeconds = eta,
                            segmentProgress = listOf(fraction),
                        )
                    )
                }
            }
        }
    }

    private fun stopTicker(downloadId: String) {
        tickerJob?.cancel()
        tickerJob = null
        _liveProgress.update { map -> map - downloadId }
    }
}
