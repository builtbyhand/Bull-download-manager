package com.mizan.bulldm.engine

import android.content.Context
import com.mizan.bulldm.R
import com.mizan.bulldm.core.datastore.SettingsRepository
import com.mizan.bulldm.core.model.DownloadStatus
import com.mizan.bulldm.core.model.DownloadType
import com.mizan.bulldm.core.model.LiveProgress
import com.mizan.bulldm.core.model.TorrentFileProgress
import com.mizan.bulldm.core.network.ConnectivityObserver
import com.mizan.bulldm.core.storage.StorageManager
import com.mizan.bulldm.data.DownloadRepository
import com.mizan.bulldm.di.IoDispatcher
import com.mizan.bulldm.engine.dash.DashDownloader
import com.mizan.bulldm.engine.ftp.FtpDownloader
import com.mizan.bulldm.engine.http.DownloadOutcome
import com.mizan.bulldm.engine.http.HttpDownloader
import com.mizan.bulldm.engine.hls.HlsDownloader
import com.mizan.bulldm.engine.torrent.TorrentEngine
import com.mizan.bulldm.engine.torrent.TorrentSessionHolder
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.CoroutineExceptionHandler
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.CoroutineStart
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancelAndJoin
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
import java.util.concurrent.ConcurrentHashMap
import java.util.concurrent.atomic.AtomicBoolean
import java.util.concurrent.atomic.AtomicLong
import javax.inject.Inject
import javax.inject.Singleton

private class ActiveDownloadState(
    @Volatile var job: Job,
    val speedMeter: SpeedMeter,
    val downloadedBytes: AtomicLong,
    val totalBytes: AtomicLong,
    @Volatile var segmentFractions: List<Float>,
    val isTransferring: AtomicBoolean = AtomicBoolean(false),
    @Volatile var directSpeedBytesPerSec: Long? = null,
    @Volatile var torrentPeers: Int = 0,
    @Volatile var torrentSeeds: Int = 0,
    @Volatile var torrentFiles: List<TorrentFileProgress> = emptyList(),
    @Volatile var hlsDoneSegments: Int = 0,
    @Volatile var hlsTotalSegments: Int = 0,
)

@Singleton
class DownloadScheduler @Inject constructor(
    @ApplicationContext private val context: Context,
    private val repository: DownloadRepository,
    private val settingsRepository: SettingsRepository,
    private val httpDownloader: HttpDownloader,
    private val ftpDownloader: FtpDownloader,
    private val hlsDownloader: HlsDownloader,
    private val dashDownloader: DashDownloader,
    private val torrentEngine: TorrentEngine,
    private val torrentSessionHolder: TorrentSessionHolder,
    private val storageManager: StorageManager,
    private val connectivityObserver: ConnectivityObserver,
    private val speedLimiter: SpeedLimiter,
    @param:IoDispatcher private val ioDispatcher: CoroutineDispatcher,
) {
    private val exceptionHandler = CoroutineExceptionHandler { _, _ -> }
    private val scope = CoroutineScope(SupervisorJob() + ioDispatcher + exceptionHandler)
    private val scheduleMutex = Mutex()

    private val activeDownloads = ConcurrentHashMap<String, ActiveDownloadState>()
    private var tickerJob: Job? = null
    private var waitingWatcherJob: Job? = null

    @Volatile
    private var wifiOnlySetting: Boolean = false

    @Volatile
    private var maxSimultaneousSetting: Int = 3

    private val _liveProgress = MutableStateFlow<Map<String, LiveProgress>>(emptyMap())
    val liveProgress: StateFlow<Map<String, LiveProgress>> = _liveProgress.asStateFlow()

    private val _isTransferring = MutableStateFlow(false)
    val isTransferring: StateFlow<Boolean> = _isTransferring.asStateFlow()

    private val _events = Channel<EngineEvent>(Channel.BUFFERED)
    val events: Flow<EngineEvent> = _events.receiveAsFlow()

    init {
        scope.launch {
            settingsRepository.settingsFlow.collect { settings ->
                val useScheduleWindow = settings.scheduleEnabled && settings.scheduleWindowActive
                val effectiveSpeedLimit = if (useScheduleWindow && settings.scheduleSpeedLimitBytesPerSec > 0L) {
                    settings.scheduleSpeedLimitBytesPerSec
                } else {
                    settings.speedLimitBytesPerSec
                }
                val effectiveWifiOnly = settings.wifiOnly || (useScheduleWindow && settings.scheduleWifiOnly)

                speedLimiter.setLimitBytesPerSec(effectiveSpeedLimit)
                torrentSessionHolder.updateLimits(
                    downloadLimitBytesPerSec = effectiveSpeedLimit,
                    uploadLimitBytesPerSec = settings.torrentUploadLimitBytesPerSec,
                )
                val oldWifiOnly = wifiOnlySetting
                wifiOnlySetting = effectiveWifiOnly
                maxSimultaneousSetting = settings.simultaneousDownloads.coerceIn(1, 5)

                if (effectiveWifiOnly && !oldWifiOnly && !connectivityObserver.isNetworkAvailable(true)) {
                    moveRunningToWaitingWifi()
                } else {
                    kick()
                }
            }
        }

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
                } else if (settings.wifiOnly && status.isConnected && !status.isWifiOrEthernet) {
                    moveRunningToWaitingWifi()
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
            val active = activeDownloads.remove(downloadId)
            if (active != null) {
                active.job.cancelAndJoin()
                updateTransferringFlag()
                _liveProgress.update { it - downloadId }
                val latestBytes = active.downloadedBytes.get()
                if (latestBytes > 0L) {
                    repository.updateProgress(downloadId, latestBytes)
                }
            }
            if (activeDownloads.isEmpty()) {
                stopTicker()
            }
            repository.updateStatus(downloadId, DownloadStatus.PAUSED, message)
        }
        kick()
    }

    suspend fun pauseForScheduleEnd() {
        scheduleMutex.withLock {
            val ids = repository.getScheduleStartedIds(
                listOf(
                    DownloadStatus.QUEUED,
                    DownloadStatus.CONNECTING,
                    DownloadStatus.DOWNLOADING,
                    DownloadStatus.WAITING_NETWORK,
                    DownloadStatus.WAITING_WIFI,
                    DownloadStatus.PROCESSING,
                ),
            )
            ids.forEach { id ->
                val active = activeDownloads.remove(id)
                if (active != null) {
                    active.job.cancelAndJoin()
                    _liveProgress.update { it - id }
                    val latestBytes = active.downloadedBytes.get()
                    if (latestBytes > 0L) {
                        repository.updateProgress(id, latestBytes)
                    }
                }
                repository.returnToScheduled(id)
            }
            repository.clearStartedBySchedule()
            updateTransferringFlag()
            if (activeDownloads.isEmpty()) {
                stopTicker()
            }
        }
        kick()
    }

    suspend fun pauseAll(message: String? = null) {
        scheduleMutex.withLock {
            val entries = activeDownloads.entries.toList()
            activeDownloads.clear()
            entries.forEach { (id, state) ->
                state.job.cancelAndJoin()
                val latestBytes = state.downloadedBytes.get()
                if (latestBytes > 0L) {
                    repository.updateProgress(id, latestBytes)
                }
            }
            stopTicker()
            _liveProgress.value = emptyMap()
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
            val active = activeDownloads.remove(downloadId)
            if (active != null) {
                active.job.cancelAndJoin()
                updateTransferringFlag()
                _liveProgress.update { it - downloadId }
            }
            if (activeDownloads.isEmpty()) {
                stopTicker()
            }
            val task = repository.getById(downloadId)
            if (task != null) {
                storageManager.deleteOutput(task.destinationType, task.destinationUri)
                if (task.type == DownloadType.TORRENT) {
                    storageManager.deleteTorrentStagingDir(task.infoHash)
                    storageManager.deletePrivateTorrentFile(task.infoHash)
                } else if (task.type == DownloadType.HLS || task.type == DownloadType.DASH) {
                    storageManager.deleteHlsCacheDir(downloadId)
                }
                repository.deleteById(downloadId)
            }
        }
        kick()
    }

    private suspend fun moveRunningToWaitingWifi() {
        scheduleMutex.withLock {
            val entries = activeDownloads.entries.toList()
            activeDownloads.clear()
            entries.forEach { (id, state) ->
                state.job.cancelAndJoin()
                val latestBytes = state.downloadedBytes.get()
                if (latestBytes > 0L) {
                    repository.updateProgress(id, latestBytes)
                }
                repository.updateStatus(id, DownloadStatus.WAITING_WIFI)
            }
            if (activeDownloads.isEmpty()) {
                stopTicker()
            }
            _liveProgress.value = emptyMap()
            _isTransferring.value = false
        }
    }

    private suspend fun scheduleNext() {
        scheduleMutex.withLock {
            val settings = settingsRepository.getSettings()
            maxSimultaneousSetting = settings.simultaneousDownloads.coerceIn(1, 5)
            wifiOnlySetting = settings.wifiOnly

            while (activeDownloads.size < maxSimultaneousSetting) {
                val next = repository.getNextQueued() ?: break

                if (!connectivityObserver.isNetworkAvailable(settings.wifiOnly)) {
                    val netStatus = connectivityObserver.status.value
                    val waitingStatus = if (settings.wifiOnly && netStatus.isConnected && !netStatus.isWifiOrEthernet) {
                        DownloadStatus.WAITING_WIFI
                    } else {
                        DownloadStatus.WAITING_NETWORK
                    }
                    repository.updateStatus(next.id, waitingStatus)
                    continue
                }

                repository.updateStatus(next.id, DownloadStatus.CONNECTING)
                val speedMeter = SpeedMeter()
                val downloadedAtomic = AtomicLong(next.downloadedBytes)
                val totalAtomic = AtomicLong(next.totalBytes)

                val state = ActiveDownloadState(
                    job = Job(),
                    speedMeter = speedMeter,
                    downloadedBytes = downloadedAtomic,
                    totalBytes = totalAtomic,
                    segmentFractions = emptyList(),
                )
                val job = scope.launch(start = CoroutineStart.LAZY) {
                    runDownload(next.id, state)
                }
                state.job = job
                activeDownloads[next.id] = state
                job.start()
                ensureTickerRunning()
            }
        }
    }

    private suspend fun runDownload(downloadId: String, state: ActiveDownloadState) {
        val task = repository.getById(downloadId) ?: return
        if (task.type != DownloadType.TORRENT) {
            repository.updateStatus(downloadId, DownloadStatus.DOWNLOADING)
        }

        val outcome = try {
            when (task.type) {
                DownloadType.TORRENT -> {
                    state.isTransferring.set(true)
                    updateTransferringFlag()
                    torrentEngine.download(
                        task = task,
                        onProgress = { downloaded, total, speed, peers, seeds, files ->
                            val current = activeDownloads[downloadId]
                            if (current != null) {
                                current.downloadedBytes.set(downloaded)
                                current.totalBytes.set(total)
                                current.directSpeedBytesPerSec = speed
                                current.torrentPeers = peers
                                current.torrentSeeds = seeds
                                current.torrentFiles = files
                            }
                        },
                    )
                }
                DownloadType.HLS -> {
                    hlsDownloader.download(
                        task = task,
                        wifiOnly = { wifiOnlySetting },
                        speedMeter = state.speedMeter,
                        onProgress = { downloaded, doneSegments, totalSegments ->
                            val current = activeDownloads[downloadId]
                            if (current != null) {
                                current.downloadedBytes.set(downloaded)
                                current.hlsDoneSegments = doneSegments
                                current.hlsTotalSegments = totalSegments
                                val frac = if (totalSegments > 0) {
                                    (doneSegments.toFloat() / totalSegments.toFloat()).coerceIn(0f, 1f)
                                } else {
                                    0f
                                }
                                current.segmentFractions = listOf(frac)
                            }
                        },
                        onTransferringChanged = { transferring ->
                            val current = activeDownloads[downloadId]
                            if (current != null) {
                                current.isTransferring.set(transferring)
                                updateTransferringFlag()
                            }
                        },
                    )
                }
                DownloadType.DASH -> {
                    dashDownloader.download(
                        task = task,
                        wifiOnly = { wifiOnlySetting },
                        speedMeter = state.speedMeter,
                        onProgress = { downloaded, doneSegments, totalSegments ->
                            val current = activeDownloads[downloadId]
                            if (current != null) {
                                current.downloadedBytes.set(downloaded)
                                current.hlsDoneSegments = doneSegments
                                current.hlsTotalSegments = totalSegments
                                val frac = if (totalSegments > 0) {
                                    (doneSegments.toFloat() / totalSegments.toFloat()).coerceIn(0f, 1f)
                                } else {
                                    0f
                                }
                                current.segmentFractions = listOf(frac)
                            }
                        },
                        onTransferringChanged = { transferring ->
                            val current = activeDownloads[downloadId]
                            if (current != null) {
                                current.isTransferring.set(transferring)
                                updateTransferringFlag()
                            }
                        },
                    )
                }
                DownloadType.FTP -> {
                    ftpDownloader.download(
                        initialTask = task,
                        wifiOnly = { wifiOnlySetting },
                        speedMeter = state.speedMeter,
                        onProgress = { downloaded, total, fractions ->
                            val current = activeDownloads[downloadId]
                            if (current != null) {
                                current.downloadedBytes.set(downloaded)
                                current.totalBytes.set(total)
                                current.segmentFractions = fractions
                            }
                        },
                        onTransferringChanged = { transferring ->
                            val current = activeDownloads[downloadId]
                            if (current != null) {
                                current.isTransferring.set(transferring)
                                updateTransferringFlag()
                            }
                        },
                    )
                }
                DownloadType.HTTP -> {
                    httpDownloader.download(
                        initialTask = task,
                        wifiOnly = { wifiOnlySetting },
                        speedMeter = state.speedMeter,
                        onProgress = { downloaded, total, fractions ->
                            val current = activeDownloads[downloadId]
                            if (current != null) {
                                current.downloadedBytes.set(downloaded)
                                current.totalBytes.set(total)
                                current.segmentFractions = fractions
                            }
                        },
                        onTransferringChanged = { transferring ->
                            val current = activeDownloads[downloadId]
                            if (current != null) {
                                current.isTransferring.set(transferring)
                                updateTransferringFlag()
                            }
                        },
                    )
                }
            }
        } catch (e: CancellationException) {
            throw e
        } catch (_: Exception) {
            DownloadOutcome.Failed(context.getString(R.string.error_unexpected))
        } finally {
            state.isTransferring.set(false)
            updateTransferringFlag()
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
                repository.updateProgress(downloadId, state.downloadedBytes.get())
                repository.updateStatus(downloadId, DownloadStatus.FAILED, outcome.message)
                val failedTask = repository.getById(downloadId) ?: updatedTask
                _events.trySend(EngineEvent.Failed(failedTask, outcome.message))
            }
            DownloadOutcome.NetworkLost -> {
                repository.updateProgress(downloadId, state.downloadedBytes.get())
                val netStatus = connectivityObserver.status.value
                val waitingStatus = if (wifiOnlySetting && netStatus.isConnected && !netStatus.isWifiOrEthernet) {
                    DownloadStatus.WAITING_WIFI
                } else {
                    DownloadStatus.WAITING_NETWORK
                }
                repository.updateStatus(downloadId, waitingStatus)
                if (connectivityObserver.isNetworkAvailable(wifiOnlySetting)) {
                    scope.launch {
                        delay(3_000L)
                        val current = repository.getById(downloadId)
                        if (current?.status == waitingStatus) {
                            repository.updateStatus(downloadId, DownloadStatus.QUEUED)
                            kick()
                        }
                    }
                }
                ensureWaitingWatcherRunning()
            }
            DownloadOutcome.Cancelled -> Unit
        }

        scheduleMutex.withLock {
            activeDownloads.remove(downloadId)
            _liveProgress.update { it - downloadId }
            if (activeDownloads.isEmpty()) {
                stopTicker()
            }
        }
        updateTransferringFlag()
        scheduleNext()
    }

    private fun updateTransferringFlag() {
        _isTransferring.value = activeDownloads.values.any { it.isTransferring.get() }
    }

    private fun ensureWaitingWatcherRunning() {
        if (waitingWatcherJob?.isActive == true) return
        waitingWatcherJob = scope.launch {
            while (isActive) {
                delay(15_000L)
                val waiting = repository.getByStatuses(
                    listOf(DownloadStatus.WAITING_NETWORK, DownloadStatus.WAITING_WIFI),
                )
                if (waiting.isEmpty()) {
                    break
                }
                if (connectivityObserver.isNetworkAvailable(wifiOnlySetting)) {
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

    private fun ensureTickerRunning() {
        if (tickerJob?.isActive == true) return
        tickerJob = scope.launch {
            while (isActive && activeDownloads.isNotEmpty()) {
                delay(SpeedMeter.SAMPLE_INTERVAL_MS)
                val snapshot = mutableMapOf<String, LiveProgress>()
                activeDownloads.forEach { (id, state) ->
                    val downloaded = state.downloadedBytes.get()
                    val total = state.totalBytes.get()
                    val speed = state.directSpeedBytesPerSec ?: state.speedMeter.sampleAndGetSpeed()
                    val eta = if (total > 0L && speed >= 1024L) {
                        ((total - downloaded).coerceAtLeast(0L)) / speed
                    } else {
                        null
                    }
                    val fractions = state.segmentFractions.ifEmpty {
                        val f = if (total > 0L) (downloaded.toFloat() / total.toFloat()).coerceIn(0f, 1f) else 0f
                        listOf(f)
                    }
                    snapshot[id] = LiveProgress(
                        downloadId = id,
                        downloadedBytes = downloaded,
                        totalBytes = total,
                        speedBytesPerSec = speed,
                        etaSeconds = eta,
                        segmentProgress = fractions,
                        peers = state.torrentPeers,
                        seeds = state.torrentSeeds,
                        torrentFiles = state.torrentFiles,
                        hlsDoneSegments = state.hlsDoneSegments,
                        hlsTotalSegments = state.hlsTotalSegments,
                    )
                }
                _liveProgress.value = snapshot
            }
        }
    }

    private fun stopTicker() {
        tickerJob?.cancel()
        tickerJob = null
    }
}
