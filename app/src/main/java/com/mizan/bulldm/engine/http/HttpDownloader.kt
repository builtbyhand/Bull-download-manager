package com.mizan.bulldm.engine.http

import android.content.Context
import com.mizan.bulldm.R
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

        var restartedOn200 = false
        while (true) {
            val runOutcome = runSegments(
                task = task,
                initialSegments = segments,
                wifiOnly = wifiOnly,
                speedMeter = speedMeter,
                onProgress = onProgress,
                onTransferringChanged = onTransferringChanged,
            )

            when (runOutcome) {
                is SegmentRunResult.Completed -> {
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
        data class Completed(val totalBytes: Long) : SegmentRunResult
        data class Failed(val message: String) : SegmentRunResult
        data object ServerReturned200 : SegmentRunResult
        data object NetworkLost : SegmentRunResult
        data object Cancelled : SegmentRunResult
    }

    private suspend fun runSegments(
        task: DownloadTask,
        initialSegments: List<Segment>,
        wifiOnly: () -> Boolean,
        speedMeter: SpeedMeter,
        onProgress: (downloadedBytes: Long, totalBytes: Long, segmentFractions: List<Float>) -> Unit,
        onTransferringChanged: (Boolean) -> Unit,
    ): SegmentRunResult = coroutineScope {
        val maxWorkers = if (task.supportsRanges && task.totalBytes > 0L) {
            task.connections.coerceIn(1, 32)
        } else {
            1
        }

        val segmentMap = ConcurrentHashMap<Long, Segment>()
        val endOverrides = ConcurrentHashMap<Long, AtomicLong>()
        val transferringCount = AtomicInteger(0)
        val activeWorkerCount = AtomicInteger(0)
        val workerJobs = ConcurrentHashMap<Long, Job>()
        val finishedQueue = Channel<Pair<Long, SegmentOutcome>>(Channel.UNLIMITED)
        val aborted = AtomicBoolean(false)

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

        fun launchWorker(seg: Segment) {
            activeWorkerCount.incrementAndGet()
            val endAtomic = endOverrides.getOrPut(seg.id) { AtomicLong(seg.endByte) }
            val job = launch {
                val outcome = try {
                    segmentWorker.run(
                        task = task,
                        initialSegment = seg,
                        endByteOverride = endAtomic,
                        wifiOnly = wifiOnly,
                        speedMeter = speedMeter,
                        onSegmentProgress = { segId, done ->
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
                    )
                } catch (e: CancellationException) {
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
            return@coroutineScope SegmentRunResult.Completed(total)
        }

        val pendingToStart = ArrayDeque(unfinishedInitial)
        while (activeWorkerCount.get() < maxWorkers && pendingToStart.isNotEmpty()) {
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
                            if (pendingToStart.isNotEmpty() && activeWorkerCount.get() < maxWorkers) {
                                launchWorker(pendingToStart.removeFirst())
                            } else if (task.supportsRanges && task.totalBytes > 0L && activeWorkerCount.get() < maxWorkers) {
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
                                        launchWorker(inserted)
                                    }
                                }
                            }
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
        SegmentRunResult.Completed(finalTotal)
    }
}
