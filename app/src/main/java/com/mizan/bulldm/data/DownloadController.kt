package com.mizan.bulldm.data

import android.content.Context
import android.content.Intent
import androidx.core.content.ContextCompat
import com.mizan.bulldm.core.database.HostLimitDao
import com.mizan.bulldm.core.database.HostLimitEntity
import com.mizan.bulldm.core.datastore.SettingsRepository
import com.mizan.bulldm.core.model.Category
import com.mizan.bulldm.core.model.ChecksumResult
import com.mizan.bulldm.core.model.ChecksumType
import com.mizan.bulldm.core.model.DestinationType
import com.mizan.bulldm.core.model.DownloadStatus
import com.mizan.bulldm.core.model.DownloadTask
import com.mizan.bulldm.core.model.DownloadType
import com.mizan.bulldm.core.model.LiveProgress
import com.mizan.bulldm.core.model.Segment
import com.mizan.bulldm.core.storage.FileNameResolver
import com.mizan.bulldm.core.storage.StorageManager
import com.mizan.bulldm.di.IoDispatcher
import com.mizan.bulldm.engine.DownloadScheduler
import com.mizan.bulldm.engine.ScheduleWindowCalculator
import com.mizan.bulldm.engine.ftp.FtpUrlParser
import com.mizan.bulldm.service.DownloadService
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.CoroutineExceptionHandler
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json
import java.time.ZonedDateTime
import java.util.UUID
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class DownloadController @Inject constructor(
    @param:ApplicationContext private val context: Context,
    private val repository: DownloadRepository,
    private val hostLimitDao: HostLimitDao,
    private val settingsRepository: SettingsRepository,
    private val storageManager: StorageManager,
    private val scheduler: DownloadScheduler,
    @param:IoDispatcher private val ioDispatcher: CoroutineDispatcher,
) {
    private val exceptionHandler = CoroutineExceptionHandler { _, _ -> }
    private val scope = CoroutineScope(SupervisorJob() + ioDispatcher + exceptionHandler)
    private val pendingDeletionMutex = Mutex()

    val allDownloads: Flow<List<DownloadTask>> = repository.observeAll()
    val liveProgress: StateFlow<Map<String, LiveProgress>> = scheduler.liveProgress

    fun observeById(id: String): Flow<DownloadTask?> = repository.observeById(id)

    fun observeSegments(id: String): Flow<List<Segment>> = repository.observeSegments(id)

    suspend fun findDuplicateByUrl(url: String): DownloadTask? {
        return repository.findActiveOrCompletedByUrl(url.trim())
    }

    suspend fun addHttpDownload(
        url: String,
        finalUrl: String?,
        desiredFileName: String,
        mimeType: String?,
        category: Category,
        totalBytes: Long,
        supportsRanges: Boolean,
        etag: String?,
        lastModified: String?,
        headersJson: String = "{}",
        connections: Int? = null,
        checksumType: ChecksumType = ChecksumType.NONE,
        checksumExpected: String? = null,
        treeUri: String? = null,
        startPaused: Boolean = false,
        startScheduled: Boolean = false,
    ): String {
        val settings = settingsRepository.getSettings()
        val inWindow = startScheduled && ScheduleWindowCalculator.isWithinWindow(settings, ZonedDateTime.now())
        val initialStatus = when {
            startPaused -> DownloadStatus.PAUSED
            startScheduled && !inWindow -> DownloadStatus.SCHEDULED
            else -> DownloadStatus.QUEUED
        }
        val effectiveTreeUri = treeUri ?: settings.saveTreeUri
        val destinationType = if (!effectiveTreeUri.isNullOrBlank()) {
            DestinationType.SAF_TREE
        } else {
            storageManager.defaultDestinationType()
        }
        val existingNames = storageManager.listExistingFileNames(destinationType, effectiveTreeUri) +
            repository.getUnfinishedFileNames()
        val uniqueName = FileNameResolver.deduplicate(desiredFileName, existingNames)
        val now = System.currentTimeMillis()
        val id = UUID.randomUUID().toString()
        val userConnections = (connections ?: settings.connectionsPerDownload).coerceIn(1, 32)
        val host = HostLimitEntity.extractHost(finalUrl ?: url)
        val savedLimit = if (host != null) hostLimitDao.getByHost(host) else null
        val effectiveConnections = if (savedLimit != null) {
            val isStale = (now - savedLimit.updatedAt) > HostLimitEntity.STALE_THRESHOLD_MS
            if (isStale) {
                minOf(userConnections, savedLimit.maxConnections + 1).coerceIn(1, 32)
            } else {
                minOf(userConnections, savedLimit.maxConnections).coerceIn(1, 32)
            }
        } else {
            userConnections
        }

        val task = DownloadTask(
            id = id,
            type = DownloadType.HTTP,
            url = url.trim(),
            finalUrl = finalUrl,
            fileName = uniqueName,
            mimeType = mimeType,
            category = category,
            totalBytes = totalBytes,
            downloadedBytes = 0L,
            status = initialStatus,
            errorMessage = null,
            supportsRanges = supportsRanges,
            etag = etag,
            lastModified = lastModified,
            connections = effectiveConnections,
            headersJson = headersJson,
            destinationType = destinationType,
            destinationUri = null,
            treeUri = effectiveTreeUri,
            checksumType = checksumType,
            checksumExpected = checksumExpected?.trim()?.lowercase()?.takeIf { it.isNotEmpty() },
            checksumResult = ChecksumResult.NOT_CHECKED,
            queueOrder = repository.nextQueueOrder(),
            createdAt = now,
            completedAt = null,
            startedBySchedule = inWindow,
        )

        repository.insert(task)
        if (initialStatus == DownloadStatus.QUEUED) {
            startDownloadService()
            scheduler.kick()
        }
        return id
    }

    suspend fun addFtpDownload(
        rawUrl: String,
        desiredFileName: String,
        category: Category,
        totalBytes: Long,
        supportsRanges: Boolean,
        lastModified: String?,
        username: String? = null,
        password: String? = null,
        checksumType: ChecksumType = ChecksumType.NONE,
        checksumExpected: String? = null,
        treeUri: String? = null,
        startPaused: Boolean = false,
        startScheduled: Boolean = false,
    ): String {
        val parsed = FtpUrlParser.parse(rawUrl, username, password)
        val storedUrl = parsed?.sanitizedUrl ?: rawUrl.trim()
        val settings = settingsRepository.getSettings()
        val inWindow = startScheduled && ScheduleWindowCalculator.isWithinWindow(settings, ZonedDateTime.now())
        val initialStatus = when {
            startPaused -> DownloadStatus.PAUSED
            startScheduled && !inWindow -> DownloadStatus.SCHEDULED
            else -> DownloadStatus.QUEUED
        }
        val effectiveTreeUri = treeUri ?: settings.saveTreeUri
        val destinationType = if (!effectiveTreeUri.isNullOrBlank()) {
            DestinationType.SAF_TREE
        } else {
            storageManager.defaultDestinationType()
        }
        val existingNames = storageManager.listExistingFileNames(destinationType, effectiveTreeUri) +
            repository.getUnfinishedFileNames()
        val uniqueName = FileNameResolver.deduplicate(desiredFileName, existingNames)
        val now = System.currentTimeMillis()
        val id = UUID.randomUUID().toString()

        val task = DownloadTask(
            id = id,
            type = DownloadType.FTP,
            url = storedUrl,
            finalUrl = storedUrl,
            fileName = uniqueName,
            mimeType = null,
            category = category,
            totalBytes = totalBytes,
            downloadedBytes = 0L,
            status = initialStatus,
            errorMessage = null,
            supportsRanges = supportsRanges,
            etag = null,
            lastModified = lastModified,
            connections = 1,
            headersJson = "{}",
            destinationType = destinationType,
            destinationUri = null,
            treeUri = effectiveTreeUri,
            checksumType = checksumType,
            checksumExpected = checksumExpected?.trim()?.lowercase()?.takeIf { it.isNotEmpty() },
            checksumResult = ChecksumResult.NOT_CHECKED,
            queueOrder = repository.nextQueueOrder(),
            createdAt = now,
            completedAt = null,
            startedBySchedule = startScheduled && inWindow,
            ftpUsername = parsed?.username,
            ftpPassword = parsed?.password,
        )
        repository.insert(task)
        if (initialStatus == DownloadStatus.QUEUED) {
            startDownloadService()
            scheduler.kick()
        }
        return id
    }

    suspend fun addHlsDownload(
        url: String,
        finalUrl: String?,
        hlsVariantUrl: String?,
        desiredFileName: String,
        headersJson: String = "{}",
        connections: Int? = null,
        treeUri: String? = null,
        startPaused: Boolean = false,
        startScheduled: Boolean = false,
    ): String {
        val settings = settingsRepository.getSettings()
        val inWindow = startScheduled && ScheduleWindowCalculator.isWithinWindow(settings, ZonedDateTime.now())
        val initialStatus = when {
            startPaused -> DownloadStatus.PAUSED
            startScheduled && !inWindow -> DownloadStatus.SCHEDULED
            else -> DownloadStatus.QUEUED
        }
        val effectiveTreeUri = treeUri ?: settings.saveTreeUri
        val destinationType = if (!effectiveTreeUri.isNullOrBlank()) {
            DestinationType.SAF_TREE
        } else {
            storageManager.defaultDestinationType()
        }
        val baseName = FileNameResolver.sanitize(desiredFileName)
            .substringBeforeLast('.')
            .ifBlank { "video" }
        val existingNames = storageManager.listExistingFileNames(destinationType, effectiveTreeUri) +
            repository.getUnfinishedFileNames()
        val uniqueName = FileNameResolver.deduplicate("$baseName.mp4", existingNames)
        val now = System.currentTimeMillis()
        val id = UUID.randomUUID().toString()

        val task = DownloadTask(
            id = id,
            type = DownloadType.HLS,
            url = url.trim(),
            finalUrl = finalUrl,
            fileName = uniqueName,
            mimeType = "video/mp4",
            category = Category.VIDEO,
            totalBytes = -1L,
            downloadedBytes = 0L,
            status = initialStatus,
            errorMessage = null,
            supportsRanges = true,
            etag = null,
            lastModified = null,
            connections = (connections ?: settings.connectionsPerDownload).coerceIn(1, 8),
            headersJson = headersJson,
            destinationType = destinationType,
            destinationUri = null,
            treeUri = effectiveTreeUri,
            checksumType = ChecksumType.NONE,
            checksumExpected = null,
            checksumResult = ChecksumResult.NOT_CHECKED,
            queueOrder = repository.nextQueueOrder(),
            createdAt = now,
            completedAt = null,
            hlsVariantUrl = hlsVariantUrl,
            startedBySchedule = inWindow,
        )

        repository.insert(task)
        if (initialStatus == DownloadStatus.QUEUED) {
            startDownloadService()
            scheduler.kick()
        }
        return id
    }

    suspend fun addDashDownload(
        url: String,
        finalUrl: String?,
        desiredFileName: String,
        dashVideoRepId: String?,
        dashAudioRepId: String?,
        headersJson: String = "{}",
        connections: Int? = null,
        treeUri: String? = null,
        startPaused: Boolean = false,
        startScheduled: Boolean = false,
    ): String {
        val settings = settingsRepository.getSettings()
        val inWindow = startScheduled && ScheduleWindowCalculator.isWithinWindow(settings, ZonedDateTime.now())
        val initialStatus = when {
            startPaused -> DownloadStatus.PAUSED
            startScheduled && !inWindow -> DownloadStatus.SCHEDULED
            else -> DownloadStatus.QUEUED
        }
        val effectiveTreeUri = treeUri ?: settings.saveTreeUri
        val destinationType = if (!effectiveTreeUri.isNullOrBlank()) {
            DestinationType.SAF_TREE
        } else {
            storageManager.defaultDestinationType()
        }
        val baseName = FileNameResolver.sanitize(desiredFileName)
            .substringBeforeLast('.')
            .ifBlank { "video" }
        val existingNames = storageManager.listExistingFileNames(destinationType, effectiveTreeUri) +
            repository.getUnfinishedFileNames()
        val uniqueName = FileNameResolver.deduplicate("$baseName.mp4", existingNames)
        val now = System.currentTimeMillis()
        val id = UUID.randomUUID().toString()

        val task = DownloadTask(
            id = id,
            type = DownloadType.DASH,
            url = url.trim(),
            finalUrl = finalUrl,
            fileName = uniqueName,
            mimeType = "video/mp4",
            category = Category.VIDEO,
            totalBytes = -1L,
            downloadedBytes = 0L,
            status = initialStatus,
            errorMessage = null,
            supportsRanges = true,
            etag = null,
            lastModified = null,
            connections = (connections ?: settings.connectionsPerDownload).coerceIn(1, 8),
            headersJson = headersJson,
            destinationType = destinationType,
            destinationUri = null,
            treeUri = effectiveTreeUri,
            checksumType = ChecksumType.NONE,
            checksumExpected = null,
            checksumResult = ChecksumResult.NOT_CHECKED,
            queueOrder = repository.nextQueueOrder(),
            createdAt = now,
            completedAt = null,
            startedBySchedule = startScheduled && inWindow,
            dashVideoRepId = dashVideoRepId,
            dashAudioRepId = dashAudioRepId,
        )
        repository.insert(task)
        if (initialStatus == DownloadStatus.QUEUED) {
            startDownloadService()
            scheduler.kick()
        }
        return id
    }

    suspend fun addTorrentDownload(
        url: String,
        desiredName: String,
        totalBytes: Long,
        infoHash: String?,
        selectedFileIndices: List<Int>,
        treeUri: String? = null,
        startPaused: Boolean = false,
        startScheduled: Boolean = false,
    ): String {
        val settings = settingsRepository.getSettings()
        val inWindow = startScheduled && ScheduleWindowCalculator.isWithinWindow(settings, ZonedDateTime.now())
        val initialStatus = when {
            startPaused -> DownloadStatus.PAUSED
            startScheduled && !inWindow -> DownloadStatus.SCHEDULED
            else -> DownloadStatus.QUEUED
        }
        val effectiveTreeUri = treeUri ?: settings.saveTreeUri
        val destinationType = if (!effectiveTreeUri.isNullOrBlank()) {
            DestinationType.SAF_TREE
        } else {
            storageManager.defaultDestinationType()
        }
        val cleanName = FileNameResolver.sanitize(desiredName).ifBlank { "torrent" }
        val now = System.currentTimeMillis()
        val id = UUID.randomUUID().toString()

        val task = DownloadTask(
            id = id,
            type = DownloadType.TORRENT,
            url = url.trim(),
            finalUrl = null,
            fileName = cleanName,
            mimeType = "application/x-bittorrent",
            category = Category.TORRENT,
            totalBytes = totalBytes,
            downloadedBytes = 0L,
            status = initialStatus,
            errorMessage = null,
            supportsRanges = true,
            etag = null,
            lastModified = null,
            connections = 1,
            headersJson = "{}",
            destinationType = destinationType,
            destinationUri = null,
            treeUri = effectiveTreeUri,
            checksumType = ChecksumType.NONE,
            checksumExpected = null,
            checksumResult = ChecksumResult.NOT_CHECKED,
            queueOrder = repository.nextQueueOrder(),
            createdAt = now,
            completedAt = null,
            infoHash = infoHash,
            selectedFilesJson = if (selectedFileIndices.isNotEmpty()) {
                Json.encodeToString(selectedFileIndices)
            } else {
                null
            },
            startedBySchedule = inWindow,
        )

        repository.insert(task)
        if (initialStatus == DownloadStatus.QUEUED) {
            startDownloadService()
            scheduler.kick()
        }
        return id
    }

    fun pause(downloadId: String) {
        scope.launch {
            scheduler.pause(downloadId)
        }
    }

    fun resume(downloadId: String) {
        scope.launch {
            repository.updateStatus(downloadId, DownloadStatus.QUEUED, errorMessage = null)
            startDownloadService()
            scheduler.kick()
        }
    }

    fun startNow(downloadId: String) {
        scope.launch {
            repository.startScheduledDownloadById(downloadId)
            startDownloadService()
            scheduler.kick()
        }
    }

    suspend fun startScheduledIfInWindow() {
        val settings = settingsRepository.getSettings()
        if (!ScheduleWindowCalculator.isWithinWindow(settings, ZonedDateTime.now())) {
            return
        }
        settingsRepository.setScheduleWindowActive(true)
        val moved = repository.startScheduledDownloads()
        if (moved > 0) {
            startDownloadService()
            scheduler.kick()
        }
    }

    fun retry(downloadId: String) {
        scope.launch {
            val task = repository.getById(downloadId) ?: return@launch
            if (!task.supportsRanges || task.totalBytes == -1L) {
                storageManager.deleteOutput(task.destinationType, task.destinationUri)
                repository.update(
                    task.copy(
                        destinationUri = null,
                        downloadedBytes = 0L,
                        status = DownloadStatus.QUEUED,
                        errorMessage = null,
                    ),
                )
                repository.replaceSegments(downloadId, emptyList())
            } else {
                repository.updateStatus(downloadId, DownloadStatus.QUEUED, errorMessage = null)
            }
            startDownloadService()
            scheduler.kick()
        }
    }

    fun cancel(downloadId: String) {
        scope.launch {
            scheduler.cancel(downloadId)
        }
    }

    fun pauseAll() {
        scope.launch {
            scheduler.pauseAll()
        }
    }

    fun resumeAll() {
        scope.launch {
            val paused = repository.getByStatuses(listOf(DownloadStatus.PAUSED))
            if (paused.isNotEmpty()) {
                repository.updateStatusesBulk(
                    oldStatuses = listOf(DownloadStatus.PAUSED),
                    newStatus = DownloadStatus.QUEUED,
                )
                startDownloadService()
                scheduler.kick()
            }
        }
    }

    fun clearCompleted() {
        scope.launch {
            repository.clearCompleted()
        }
    }

    suspend fun executeDeleteNow(downloadId: String, deleteFile: Boolean) {
        val task = repository.getById(downloadId)
        if (task != null && (
                task.status == DownloadStatus.DOWNLOADING ||
                    task.status == DownloadStatus.CONNECTING ||
                    task.status == DownloadStatus.QUEUED ||
                    task.status == DownloadStatus.PROCESSING
                )
        ) {
            scheduler.pause(downloadId)
        }
        if (deleteFile && task != null) {
            storageManager.deleteOutput(task.destinationType, task.destinationUri)
        }
        if (task?.type == DownloadType.TORRENT) {
            storageManager.deleteTorrentStagingDir(task.infoHash)
            storageManager.deletePrivateTorrentFile(task.infoHash)
        } else if (task?.type == DownloadType.HLS || task?.type == DownloadType.DASH) {
            storageManager.deleteHlsCacheDir(downloadId)
        }
        repository.deleteById(downloadId)
    }

    suspend fun executeCancelNow(downloadId: String) {
        scheduler.cancel(downloadId)
    }

    suspend fun flushPendingDeletions() = pendingDeletionMutex.withLock {
        val pending = settingsRepository.getPendingDeletions()
        if (pending.isEmpty()) return@withLock
        for (item in pending) {
            if (item.isCancel) {
                executeCancelNow(item.id)
            } else {
                executeDeleteNow(item.id, item.deleteFile)
            }
        }
        settingsRepository.removePendingDeletions(pending.mapTo(HashSet()) { it.id })
    }

    fun delete(downloadId: String, deleteFile: Boolean) {
        scope.launch {
            executeDeleteNow(downloadId, deleteFile)
        }
    }

    fun redownload(task: DownloadTask) {
        scope.launch {
            addHttpDownload(
                url = task.url,
                finalUrl = task.finalUrl,
                desiredFileName = task.fileName,
                mimeType = task.mimeType,
                category = task.category,
                totalBytes = task.totalBytes,
                supportsRanges = task.supportsRanges,
                etag = task.etag,
                lastModified = task.lastModified,
                headersJson = task.headersJson,
                connections = task.connections,
                checksumType = task.checksumType,
                checksumExpected = task.checksumExpected,
                treeUri = task.treeUri,
            )
        }
    }

    fun recoverOnAppLaunch() {
        if (DownloadService.isRunning) return
        scope.launch {
            flushPendingDeletions()
            repository.updateStatusesBulk(
                oldStatuses = listOf(
                    DownloadStatus.CONNECTING,
                    DownloadStatus.DOWNLOADING,
                    DownloadStatus.PROCESSING,
                ),
                newStatus = DownloadStatus.QUEUED,
            )
            val queued = repository.getByStatuses(listOf(DownloadStatus.QUEUED))
            val settings = settingsRepository.getSettings()
            if (queued.isNotEmpty() && settings.resumeOnAppOpen) {
                startDownloadService()
                scheduler.kick()
            }
        }
    }

    private fun startDownloadService() {
        val intent = Intent(context, DownloadService::class.java).apply {
            action = DownloadService.ACTION_START_OR_KICK
        }
        ContextCompat.startForegroundService(context, intent)
    }
}
