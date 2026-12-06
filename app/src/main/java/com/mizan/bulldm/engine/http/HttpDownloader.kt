package com.mizan.bulldm.engine.http

import android.content.Context
import com.mizan.bulldm.R
import com.mizan.bulldm.core.database.HostLimitDao
import com.mizan.bulldm.core.database.HostLimitEntity
import com.mizan.bulldm.core.model.ChecksumResult
import com.mizan.bulldm.core.model.ChecksumType
import com.mizan.bulldm.core.model.DownloadStatus
import com.mizan.bulldm.core.model.DownloadTask
import com.mizan.bulldm.core.model.Segment
import com.mizan.bulldm.core.storage.SafAccessException
import com.mizan.bulldm.core.storage.StorageManager
import com.mizan.bulldm.core.util.Hashing
import com.mizan.bulldm.data.DownloadRepository
import com.mizan.bulldm.di.IoDispatcher
import com.mizan.bulldm.engine.SpeedMeter
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.Job
import kotlinx.coroutines.NonCancellable
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.util.concurrent.ConcurrentHashMap
import java.util.concurrent.atomic.AtomicBoolean
import java.util.concurrent.atomic.AtomicInteger
import java.util.concurrent.atomic.AtomicLong
import javax.inject.Inject
import javax.inject.Singleton

sealed interface DownloadOutcome {
    data class Completed(val totalBytes: Long) : DownloadOutcome
    data class Failed(val message: String) : DownloadOutcome
    data object NetworkLost : DownloadOutcome
    data object Cancelled : DownloadOutcome
}

@Singleton
class HttpDownloader @Inject constructor(
    @param:ApplicationContext private val context: Context,
    private val repository: DownloadRepository,
    private val hostLimitDao: HostLimitDao,
    private val storageManager: StorageManager,
    private val segmentWorker: SegmentWorker,
    private val hashing: Hashing,
    @param:IoDispatcher private val ioDispatcher: CoroutineDispatcher,
) {
    suspend fun download(
        initialTask: DownloadTask,
        wifiOnly: () -> Boolean,
        speedMeter: SpeedMeter,
        onProgress: (downloadedBytes: Long, totalBytes: Long, segmentFractions: List<Float>) -> Unit,
        onTransferringChanged: (Boolean) -> Unit,
    ): DownloadOutcome = withContext(ioDispatcher) {
        var task = initialTask
        val remainingBytes = if (task.totalBytes > 0L) {
            (task.totalBytes - task.downloadedBytes).coerceAtLeast(0L)
        } else {
            -1L
        }
        if (!storageManager.hasEnoughSpace(remainingBytes, task.destinationType, task.treeUri)) {
            return@withContext DownloadOutcome.Failed(storageManager.insufficientSpaceMessage())
        }

        if (task.destinationUri.isNullOrBlank()) {
            val prepared = try {
                storageManager.prepareDestination(
                    fileName = task.fileName,
                    mimeType = task.mimeType,
                    destinationType = task.destinationType,
                    treeUri = task.treeUri,
                )
            } catch (e: SafAccessException) {
                return@withContext DownloadOutcome.Failed(
                    e.message ?: storageManager.safInaccessibleMessage(),
                )
            }
            task = task.copy(
                destinationType = prepared.destinationType,
                destinationUri = prepared.destinationUri,
                fileName = prepared.resolvedFileName,
            )
            repository.updateDestination(
                id = task.id,
                destinationType = prepared.destinationType,
                destinationUri = prepared.destinationUri,
                fileName = prepared.resolvedFileName,
            )
        }

        var segments = repository.getSegments(task.id)
        if (segments.isEmpty()) {
            val planned = SegmentPlanner.planSegments(
                downloadId = task.id,
                totalBytes = task.totalBytes,
                supportsRanges = task.supportsRanges,
                connectionsSetting = task.connections,
            )
            repository.replaceSegments(task.id, planned)
            segments = repository.getSegments(task.id)
        }

        val host = HostLimitEntity.extractHost(task.finalUrl ?: task.url)
        val initialSavedLimit = if (host != null) hostLimitDao.getByHost(host) else null
        val staleProbeLimit = initialSavedLimit?.takeIf {
            (System.currentTimeMillis() - it.updatedAt) > HostLimitEntity.STALE_THRESHOLD_MS
        }

        var restartedOn200 = false
        while (true) {
            val runOutcome = runSegments(
                task = task,
                host = host,
                initialSavedLimit = initialSavedLimit,
                initialSegments = segments,
                wifiOnly = wifiOnly,
                speedMeter = speedMeter,
                onProgress = onProgress,
                onTransferringChanged = onTransferringChanged,
            )

            when (runOutcome) {
                is SegmentRunResult.Completed -> {
                    val limitToSave = when {
                        runOutcome.learnedLimit != null -> runOutcome.learnedLimit
                        staleProbeLimit != null && !runOutcome.limitHit &&
                            runOutcome.effectiveMaxWorkers > staleProbeLimit.maxConnections ->
                            runOutcome.effectiveMaxWorkers
                        else -> null
                    }
                    if (host != null && limitToSave != null) {
                        hostLimitDao.upsert(
                            HostLimitEntity(
                                host = host,
                                maxConnections = limitToSave,
                                updatedAt = System.currentTimeMillis(),
                            ),
                        )
                    }
                    val destUri = task.destinationUri!!
                    if (task.checksumType != ChecksumType.NONE && !task.checksumExpected.isNullOrBlank()) {
                        repository.updateStatus(task.id, DownloadStatus.PROCESSING)
                        val result = hashing.verify(
                            destinationType = task.destinationType,
                            destinationUri = destUri,
                            checksumType = task.checksumType,
                            expectedHex = task.checksumExpected,
                        )
                        repository.updateChecksumResult(task.id, result)
                    } else {
                        repository.updateChecksumResult(task.id, ChecksumResult.NOT_CHECKED)
                    }
                    storageManager.markCompleted(task.destinationType, destUri, task.mimeType)
                    return@withContext DownloadOutcome.Completed(runOutcome.totalBytes)
                }
                SegmentRunResult.ServerReturned200 -> {
                    if (!restartedOn200) {
                        restartedOn200 = true
                        storageManager.deleteOutput(task.destinationType, task.destinationUri)
                        val prepared = try {
                            storageManager.prepareDestination(
                                fileName = task.fileName,
                                mimeType = task.mimeType,
                                destinationType = task.destinationType,
                                treeUri = task.treeUri,
                            )
                        } catch (e: SafAccessException) {
                            return@withContext DownloadOutcome.Failed(
                                e.message ?: storageManager.safInaccessibleMessage(),
                            )
                        }
                        task = task.copy(
                            destinationType = prepared.destinationType,
                            destinationUri = prepared.destinationUri,
                            fileName = prepared.resolvedFileName,
                            downloadedBytes = 0L,
                            supportsRanges = false,
                        )
                        repository.resetForSingleConnectionRestart(
                            id = task.id,
                            destinationType = prepared.destinationType,
                            destinationUri = prepared.destinationUri,
                            fileName = prepared.resolvedFileName,
                        )
                        val fresh = SegmentPlanner.planSegments(
                            downloadId = task.id,
                            totalBytes = task.totalBytes,
                            supportsRanges = false,
                            connectionsSetting = 1,
                        )
                        repository.replaceSegments(task.id, fresh)
                        segments = repository.getSegments(task.id)
                        onProgress(0L, task.totalBytes, listOf(0f))
                        continue
                    } else {
                        return@withContext DownloadOutcome.Failed(
                            context.getString(R.string.error_server_file_changed),
                        )
                    }
                }
                is SegmentRunResult.Failed -> return@withContext DownloadOutcome.Failed(runOutcome.message)
                SegmentRunResult.NetworkLost -> return@withContext DownloadOutcome.NetworkLost
                SegmentRunResult.Cancelled -> return@withContext DownloadOutcome.Cancelled
            }
        }
        DownloadOutcome.Cancelled
    }

    private sealed interface SegmentRunResult {
        data class Completed(
            val totalBytes: Long,
            val effectiveMaxWorkers: Int,
            val limitHit: Boolean,
            val learnedLimit: Int?,
        ) : SegmentRunResult
        data class Failed(val message: String) : SegmentRunResult
        data object ServerReturned200 : SegmentRunResult
        data object NetworkLost : SegmentRunResult
        data object Cancelled : SegmentRunResult
    }

    private suspend fun runSegments(
        task: DownloadTask,
        host: String?,
        initialSavedLimit: HostLimitEntity?,
        initialSegments: List<Segment>,
        wifiOnly: () -> Boolean,
        speedMeter: SpeedMeter,
        onProgress: (downloadedBytes: Long, totalBytes: Long, segmentFractions: List<Float>) -> Unit,
        onTransferringChanged: (Boolean) -> Unit,
    ): SegmentRunResult = coroutineScope {
        val baseMaxWorkers = if (task.supportsRanges && task.totalBytes > 0L) {
            task.connections.coerceIn(1, 32)
        } else {
            1
        }
        val initialMaxWorkers = if (initialSavedLimit != null && baseMaxWorkers > 1) {
            val isStale = (System.currentTimeMillis() - initialSavedLimit.updatedAt) > HostLimitEntity.STALE_THRESHOLD_MS
            val cap = if (isStale) initialSavedLimit.maxConnections + 1 else initialSavedLimit.maxConnections
            minOf(baseMaxWorkers, cap).coerceAtLeast(1)
        } else {
            baseMaxWorkers
        }
        val maxWorkersAtomic = AtomicInteger(initialMaxWorkers)

        val segmentMap = ConcurrentHashMap<Long, Segment>()
        val endOverrides = ConcurrentHashMap<Long, AtomicLong>()
        val transferringCount = AtomicInteger(0)
        val activeWorkerCount = AtomicInteger(0)
        val workerJobs = ConcurrentHashMap<Long, Job>()
        val finishedQueue = Channel<Pair<Long, SegmentOutcome>>(Channel.UNLIMITED)
        val aborted = AtomicBoolean(false)
        val anyConnectionSucceeded = AtomicBoolean(false)
        val anyBytesFlowed = AtomicBoolean(false)
        val healthyWorkerIds = ConcurrentHashMap.newKeySet<Long>()
        val surplusCancelledIds = ConcurrentHashMap.newKeySet<Long>()
        var cooldownUntilMs = 0L
        var limitHit = false
        var learnedLimit: Int? = null

        initialSegments.forEach { seg ->
            segmentMap[seg.id] = seg
            endOverrides[seg.id] = AtomicLong(seg.endByte)
        }

        fun reportCombinedProgress() {
            val ordered = segmentMap.values.sortedBy { it.segmentIndex }
            var sumDone = 0L
            val fractions = ordered.map { seg ->
                sumDone += seg.downloadedBytes
                val end = endOverrides[seg.id]?.get() ?: seg.endByte
                val len = if (end >= seg.startByte && end >= 0L) end - seg.startByte + 1L else task.totalBytes
                if (len > 0L) (seg.downloadedBytes.toFloat() / len.toFloat()).coerceIn(0f, 1f) else 0f
            }
            onProgress(sumDone, task.totalBytes, fractions)
        }

        fun launchWorker(seg: Segment, delayMs: Long = 0L) {
            activeWorkerCount.incrementAndGet()
            val endAtomic = endOverrides.getOrPut(seg.id) { AtomicLong(seg.endByte) }
            val job = launch {
                val outcome = try {
                    if (delayMs > 0L) delay(delayMs)
                    segmentWorker.run(
                        task = task,
                        initialSegment = seg,
                        endByteOverride = endAtomic,
                        wifiOnly = wifiOnly,
                        speedMeter = speedMeter,
                        canLowerLimit = { maxWorkersAtomic.get() > 1 || activeWorkerCount.get() > 1 },
                        hasEarlierSuccess = { anyConnectionSucceeded.get() },
                        hasOtherHealthyConnections = { segId -> healthyWorkerIds.any { it != segId } },
                        onSegmentProgress = { segId, done ->
                            if (done > 0L) anyBytesFlowed.set(true)
                            segmentMap.computeIfPresent(segId) { _, old ->
                                old.copy(downloadedBytes = done)
                            }
                            reportCombinedProgress()
                        },
                        onTransferringChanged = { transferring ->
                            val count = if (transferring) {
                                transferringCount.incrementAndGet()
                            } else {
                                transferringCount.decrementAndGet().coerceAtLeast(0)
                            }
                            onTransferringChanged(count > 0)
                        },
                        onHealthyChanged = { segId, healthy ->
                            if (healthy) {
                                anyConnectionSucceeded.set(true)
                                healthyWorkerIds.add(segId)
                            } else {
                                healthyWorkerIds.remove(segId)
                            }
                        },
                    )
                } catch (e: CancellationException) {
                    if (surplusCancelledIds.remove(seg.id)) {
                        finishedQueue.trySend(seg.id to SegmentOutcome.SurplusStopped)
                        return@launch
                    }
                    throw e
                }
                finishedQueue.trySend(seg.id to outcome)
            }
            workerJobs[seg.id] = job
        }

        val unfinishedInitial = initialSegments.filter { seg ->
            if (!task.supportsRanges || task.totalBytes <= 0L) {
                true
            } else {
                val len = seg.endByte - seg.startByte + 1L
                seg.downloadedBytes < len
            }
        }

        if (unfinishedInitial.isEmpty()) {
            val total = if (task.totalBytes > 0L) task.totalBytes else initialSegments.sumOf { it.downloadedBytes }
            return@coroutineScope SegmentRunResult.Completed(total, initialMaxWorkers, false, null)
        }

        val pendingToStart = ArrayDeque(unfinishedInitial)
        while (activeWorkerCount.get() < maxWorkersAtomic.get() && pendingToStart.isNotEmpty()) {
            launchWorker(pendingToStart.removeFirst())
        }

        var nextSegmentIndex = (initialSegments.maxOfOrNull { it.segmentIndex } ?: 0) + 1
        var terminalResult: SegmentRunResult? = null

        try {
            while (activeWorkerCount.get() > 0) {
                val (finishedId, outcome) = finishedQueue.receive()
                activeWorkerCount.decrementAndGet()
                workerJobs.remove(finishedId)

                when (outcome) {
                    is SegmentOutcome.Completed -> {
                        segmentMap.computeIfPresent(finishedId) { _, old ->
                            old.copy(downloadedBytes = outcome.finalWrittenBytes)
                        }
                        if (!aborted.get()) {
                            val currentMax = maxWorkersAtomic.get()
                            val waitMs = (cooldownUntilMs - System.currentTimeMillis()).coerceAtLeast(0L)
                            if (pendingToStart.isNotEmpty() && activeWorkerCount.get() < currentMax) {
                                launchWorker(pendingToStart.removeFirst(), waitMs)
                            } else if (task.supportsRanges && task.totalBytes > 0L && activeWorkerCount.get() < currentMax) {
                                // Dynamic splitting: find unfinished segment with most bytes left (>= 2 MiB)
                                val candidate = segmentMap.values
                                    .filter { seg ->
                                        val end = endOverrides[seg.id]?.get() ?: seg.endByte
                                        val len = end - seg.startByte + 1L
                                        seg.downloadedBytes < len
                                    }
                                    .maxByOrNull { seg ->
                                        val end = endOverrides[seg.id]?.get() ?: seg.endByte
                                        (end - seg.startByte + 1L) - seg.downloadedBytes
                                    }

                                if (candidate != null) {
                                    val currentEnd = endOverrides[candidate.id]?.get() ?: candidate.endByte
                                    val candidateSnapshot = candidate.copy(endByte = currentEnd)
                                    val mid = SegmentPlanner.computeDynamicSplitMidpoint(candidateSnapshot)
                                    if (mid != null) {
                                        val newSegmentSpec = Segment(
                                            downloadId = task.id,
                                            segmentIndex = nextSegmentIndex++,
                                            startByte = mid,
                                            endByte = currentEnd,
                                            downloadedBytes = 0L,
                                        )
                                        val inserted = repository.splitSegment(
                                            existingSegmentId = candidate.id,
                                            newEndByteForExisting = mid - 1L,
                                            newSegment = newSegmentSpec,
                                        )
                                        endOverrides[candidate.id]?.set(mid - 1L)
                                        segmentMap.computeIfPresent(candidate.id) { _, old ->
                                            old.copy(endByte = mid - 1L)
                                        }
                                        segmentMap[inserted.id] = inserted
                                        endOverrides[inserted.id] = AtomicLong(inserted.endByte)
                                        launchWorker(inserted, waitMs)
                                    }
                                }
                            }
                        }
                    }
                    is SegmentOutcome.ConnectionLimited -> {
                        delay(1_500L)
                        val currentMax = maxWorkersAtomic.get()
                        val healthyCount = healthyWorkerIds.size
                        val halfMax = (currentMax / 2).coerceAtLeast(1)
                        val newLimit = maxOf(healthyCount, halfMax, 1)
                            .coerceAtMost((currentMax - 1).coerceAtLeast(1))
                        val isRealLimit = !(newLimit == 1 && !anyConnectionSucceeded.get())
                        if (isRealLimit) {
                            limitHit = true
                            if (newLimit < currentMax) {
                                maxWorkersAtomic.set(newLimit)
                                learnedLimit = newLimit
                                repository.updateConnections(task.id, newLimit)
                            }
                        } else if (newLimit < currentMax) {
                            maxWorkersAtomic.set(newLimit)
                        }
                        if (outcome.retryAfterMs != null) {
                            cooldownUntilMs = maxOf(cooldownUntilMs, System.currentTimeMillis() + outcome.retryAfterMs)
                        }
                        segmentMap[finishedId]?.let { seg ->
                            val end = endOverrides[seg.id]?.get() ?: seg.endByte
                            val isIncomplete = !task.supportsRanges || task.totalBytes <= 0L ||
                                seg.downloadedBytes < (end - seg.startByte + 1L)
                            if (isIncomplete) {
                                pendingToStart.addFirst(seg.copy(endByte = end))
                            }
                        }
                        val surplusNeeded = activeWorkerCount.get() - maxWorkersAtomic.get()
                        if (surplusNeeded > 0) {
                            workerJobs.entries
                                .filter { it.key !in surplusCancelledIds }
                                .take(surplusNeeded)
                                .forEach { (segId, job) ->
                                    surplusCancelledIds.add(segId)
                                    job.cancel()
                                }
                        }
                        if (!aborted.get() && pendingToStart.isNotEmpty() && activeWorkerCount.get() < maxWorkersAtomic.get()) {
                            val waitMs = (cooldownUntilMs - System.currentTimeMillis()).coerceAtLeast(0L)
                            launchWorker(pendingToStart.removeFirst(), waitMs)
                        }
                    }
                    SegmentOutcome.SurplusStopped -> {
                        segmentMap[finishedId]?.let { seg ->
                            val end = endOverrides[seg.id]?.get() ?: seg.endByte
                            val isIncomplete = !task.supportsRanges || task.totalBytes <= 0L ||
                                seg.downloadedBytes < (end - seg.startByte + 1L)
                            if (isIncomplete) {
                                pendingToStart.addLast(seg.copy(endByte = end))
                            }
                        }
                        if (!aborted.get() && pendingToStart.isNotEmpty() && activeWorkerCount.get() < maxWorkersAtomic.get()) {
                            val waitMs = (cooldownUntilMs - System.currentTimeMillis()).coerceAtLeast(0L)
                            launchWorker(pendingToStart.removeFirst(), waitMs)
                        }
                    }
                    SegmentOutcome.ServerReturned200 -> {
                        if (aborted.compareAndSet(false, true)) {
                            terminalResult = SegmentRunResult.ServerReturned200
                            workerJobs.values.forEach { it.cancel() }
                        }
                    }
                    SegmentOutcome.NetworkLost -> {
                        if (aborted.compareAndSet(false, true)) {
                            terminalResult = SegmentRunResult.NetworkLost
                            workerJobs.values.forEach { it.cancel() }
                        }
                    }
                    is SegmentOutcome.Failed -> {
                        if (aborted.compareAndSet(false, true)) {
                            terminalResult = SegmentRunResult.Failed(outcome.message)
                            workerJobs.values.forEach { it.cancel() }
                        }
                    }
                    SegmentOutcome.Cancelled -> {
                        if (aborted.compareAndSet(false, true)) {
                            terminalResult = SegmentRunResult.Cancelled
                            workerJobs.values.forEach { it.cancel() }
                        }
                    }
                }
            }
        } finally {
            withContext(NonCancellable) {
                val totalDone = segmentMap.values.sumOf { it.downloadedBytes }
                if (totalDone > 0L) {
                    repository.updateProgress(task.id, totalDone)
                }
            }
        }

        if (terminalResult != null) return@coroutineScope terminalResult

        val finalDone = segmentMap.values.sumOf { it.downloadedBytes }
        val allSegmentsComplete = if (task.supportsRanges && task.totalBytes > 0L) {
            segmentMap.values.all { seg ->
                val end = endOverrides[seg.id]?.get() ?: seg.endByte
                val segLen = end - seg.startByte + 1L
                seg.downloadedBytes == segLen
            }
        } else {
            true
        }
        val totalMatches = task.totalBytes <= 0L || finalDone == task.totalBytes
        if (!allSegmentsComplete || !totalMatches) {
            return@coroutineScope SegmentRunResult.Failed(context.getString(R.string.error_unexpected))
        }
        val finalTotal = if (task.totalBytes > 0L) task.totalBytes else finalDone
        val persistedLimit = learnedLimit?.takeIf { anyBytesFlowed.get() || finalDone > 0L }
        SegmentRunResult.Completed(finalTotal, maxWorkersAtomic.get(), limitHit, persistedLimit)
    }
}
