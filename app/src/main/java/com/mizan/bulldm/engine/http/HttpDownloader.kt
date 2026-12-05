package com.mizan.bulldm.engine.http

import android.content.Context
import com.mizan.bulldm.R
import com.mizan.bulldm.core.model.DownloadTask
import com.mizan.bulldm.core.model.Segment
import com.mizan.bulldm.core.network.ConnectivityObserver
import com.mizan.bulldm.core.storage.DestinationWriter
import com.mizan.bulldm.core.storage.StorageManager
import com.mizan.bulldm.data.DownloadRepository
import com.mizan.bulldm.di.IoDispatcher
import com.mizan.bulldm.engine.SpeedMeter
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.NonCancellable
import kotlinx.coroutines.awaitCancellation
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.delay
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import kotlinx.serialization.json.Json
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.Response
import java.io.IOException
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
    private val okHttpClient: OkHttpClient,
    private val repository: DownloadRepository,
    private val storageManager: StorageManager,
    private val destinationWriter: DestinationWriter,
    private val connectivityObserver: ConnectivityObserver,
    @param:IoDispatcher private val ioDispatcher: CoroutineDispatcher,
) {
    private val retryDelaysMs = longArrayOf(2_000L, 4_000L, 8_000L, 16_000L, 30_000L)

    suspend fun downloadSingleConnection(
        initialTask: DownloadTask,
        wifiOnly: Boolean,
        speedMeter: SpeedMeter,
        onProgress: (downloadedBytes: Long, totalBytes: Long) -> Unit,
        onTransferringChanged: (Boolean) -> Unit,
    ): DownloadOutcome = withContext(ioDispatcher) {
        var task = initialTask
        val remainingBytes = if (task.totalBytes > 0L) {
            (task.totalBytes - task.downloadedBytes).coerceAtLeast(0L)
        } else {
            -1L
        }
        if (!storageManager.hasEnoughSpace(remainingBytes)) {
            return@withContext DownloadOutcome.Failed(storageManager.insufficientSpaceMessage())
        }

        if (task.destinationUri.isNullOrBlank()) {
            val prepared = storageManager.prepareDestination(
                fileName = task.fileName,
                mimeType = task.mimeType,
                destinationType = task.destinationType,
            )
            task = task.copy(
                destinationType = prepared.destinationType,
                destinationUri = prepared.destinationUri,
                fileName = prepared.resolvedFileName,
            )
            repository.update(task)
        }

        val endByte = if (task.totalBytes > 0L) task.totalBytes - 1L else -1L
        var segments = repository.getSegments(task.id)
        if (segments.isEmpty()) {
            val initialSegment = Segment(
                downloadId = task.id,
                segmentIndex = 0,
                startByte = 0L,
                endByte = endByte,
                downloadedBytes = if (task.supportsRanges && task.totalBytes > 0L) task.downloadedBytes else 0L,
            )
            repository.replaceSegments(task.id, listOf(initialSegment))
            segments = repository.getSegments(task.id)
        }

        var segment = segments.first()
        var writtenTotal = if (task.supportsRanges && task.totalBytes > 0L) segment.downloadedBytes else 0L
        var restartedOn200 = false
        var attempt = 0

        while (true) {
            currentCoroutineContext().ensureActive()

            if (!connectivityObserver.isNetworkAvailable(wifiOnly)) {
                return@withContext DownloadOutcome.NetworkLost
            }

            try {
                val useRange = task.supportsRanges && task.totalBytes > 0L
                val resumeFrom = if (useRange) writtenTotal else 0L

                if (useRange && task.totalBytes > 0L && resumeFrom >= task.totalBytes) {
                    storageManager.markCompleted(task.destinationType, task.destinationUri!!, task.mimeType)
                    return@withContext DownloadOutcome.Completed(task.totalBytes)
                }

                val requestUrl = task.finalUrl ?: task.url
                val requestBuilder = Request.Builder().url(requestUrl)
                parseHeaders(task.headersJson).forEach { (k, v) ->
                    if (k.isNotBlank()) requestBuilder.header(k, v)
                }
                if (useRange) {
                    requestBuilder.header("Range", "bytes=$resumeFrom-$endByte")
                    if (resumeFrom > 0L) {
                        val strongEtag = task.etag?.takeIf { !it.trim().startsWith("W/") }
                        val ifRange = strongEtag ?: task.lastModified
                        if (!ifRange.isNullOrBlank()) {
                            requestBuilder.header("If-Range", ifRange)
                        }
                    }
                }

                val call = okHttpClient.newCall(requestBuilder.build())
                val outcome: DownloadOutcome? = coroutineScope {
                    val cancelWatcher = launch {
                        try {
                            awaitCancellation()
                        } finally {
                            call.cancel()
                        }
                    }
                    try {
                        val response = call.execute()
                        response.use { resp ->
                        val code = resp.code

                        if (useRange && code == 200) {
                            if (!restartedOn200) {
                                restartedOn200 = true
                                storageManager.deleteOutput(task.destinationType, task.destinationUri)
                                val prepared = storageManager.prepareDestination(
                                    fileName = task.fileName,
                                    mimeType = task.mimeType,
                                    destinationType = task.destinationType,
                                )
                                writtenTotal = 0L
                                task = task.copy(
                                    destinationType = prepared.destinationType,
                                    destinationUri = prepared.destinationUri,
                                    fileName = prepared.resolvedFileName,
                                    downloadedBytes = 0L,
                                )
                                repository.update(task)
                                val fresh = Segment(
                                    downloadId = task.id,
                                    segmentIndex = 0,
                                    startByte = 0L,
                                    endByte = endByte,
                                    downloadedBytes = 0L,
                                )
                                repository.replaceSegments(task.id, listOf(fresh))
                                segment = repository.getSegments(task.id).first()
                                onProgress(0L, task.totalBytes)
                                return@coroutineScope null
                            } else {
                                return@coroutineScope DownloadOutcome.Failed(
                                    context.getString(R.string.error_server_file_changed),
                                )
                            }
                        }

                        if (code == 416) {
                            if (task.totalBytes > 0L && resumeFrom >= task.totalBytes) {
                                storageManager.markCompleted(task.destinationType, task.destinationUri!!, task.mimeType)
                                return@coroutineScope DownloadOutcome.Completed(task.totalBytes)
                            }
                            writtenTotal = 0L
                            segment = segment.copy(downloadedBytes = 0L)
                            repository.updateSegmentProgress(segment.id, 0L)
                            repository.updateProgress(task.id, 0L)
                            onProgress(0L, task.totalBytes)
                            return@coroutineScope null
                        }

                        if (code in setOf(401, 403)) {
                            return@coroutineScope DownloadOutcome.Failed(context.getString(R.string.error_access_denied))
                        }
                        if (code == 404) {
                            return@coroutineScope DownloadOutcome.Failed(context.getString(R.string.error_not_found))
                        }
                        if (code == 410) {
                            return@coroutineScope DownloadOutcome.Failed(context.getString(R.string.error_link_expired))
                        }
                        if (code in 400..499 && code != 408 && code != 429) {
                            return@coroutineScope DownloadOutcome.Failed(context.getString(R.string.error_server_code, code))
                        }
                        if (code == 408 || code == 429 || code >= 500) {
                            attempt++
                            if (attempt > retryDelaysMs.size) {
                                return@coroutineScope DownloadOutcome.Failed(context.getString(R.string.error_server_code, code))
                            }
                            delay(resolveRetryDelayMs(resp, attempt))
                            return@coroutineScope null
                        }

                        val expectedSuccess = if (useRange) code == 206 else resp.isSuccessful
                        if (!expectedSuccess) {
                            return@coroutineScope DownloadOutcome.Failed(context.getString(R.string.error_server_code, code))
                        }

                        val body = resp.body
                        val stream = body.byteStream()
                        val buffer = ByteArray(64 * 1024)
                        if (!useRange) {
                            writtenTotal = 0L
                        }
                        val effectiveTotal = if (task.totalBytes > 0L) {
                            task.totalBytes
                        } else {
                            val contentLen = body.contentLength()
                            if (contentLen > 0L) contentLen else -1L
                        }

                        onTransferringChanged(true)
                        try {
                            destinationWriter.open(task.destinationType, task.destinationUri!!).use { handle ->
                                var lastDbFlushAt = System.currentTimeMillis()
                                while (true) {
                                    currentCoroutineContext().ensureActive()
                                    val read = stream.read(buffer)
                                    if (read == -1) break
                                    if (read > 0) {
                                        destinationWriter.writeAt(handle, writtenTotal, buffer, read)
                                        writtenTotal += read
                                        speedMeter.recordBytes(read.toLong())
                                        onProgress(writtenTotal, effectiveTotal)

                                        val now = System.currentTimeMillis()
                                        if (now - lastDbFlushAt >= 1_000L) {
                                            lastDbFlushAt = now
                                            segment = segment.copy(downloadedBytes = writtenTotal)
                                            repository.updateSegmentProgress(segment.id, writtenTotal)
                                            repository.updateProgress(task.id, writtenTotal)
                                        }
                                    }
                                }
                            }
                        } finally {
                            onTransferringChanged(false)
                            withContext(NonCancellable) {
                                segment = segment.copy(downloadedBytes = writtenTotal)
                                repository.updateSegmentProgress(segment.id, writtenTotal)
                                repository.updateProgress(task.id, writtenTotal)
                            }
                        }

                        val finalTotal = if (effectiveTotal > 0L) effectiveTotal else writtenTotal
                        storageManager.markCompleted(task.destinationType, task.destinationUri!!, task.mimeType)
                        DownloadOutcome.Completed(finalTotal)
                        }
                    } finally {
                        cancelWatcher.cancel()
                    }
                }
                if (outcome != null) {
                    return@withContext outcome
                }
            } catch (e: CancellationException) {
                throw e
            } catch (_: IOException) {
                segment = segment.copy(downloadedBytes = writtenTotal)
                repository.updateSegmentProgress(segment.id, writtenTotal)
                repository.updateProgress(task.id, writtenTotal)
                if (!connectivityObserver.isNetworkAvailable(wifiOnly)) {
                    return@withContext DownloadOutcome.NetworkLost
                }
                attempt++
                if (attempt > retryDelaysMs.size) {
                    return@withContext DownloadOutcome.Failed(
                        context.getString(R.string.error_server_no_response),
                    )
                }
                delay(retryDelaysMs[attempt - 1])
            }
        }
        DownloadOutcome.Cancelled
    }

    private fun resolveRetryDelayMs(response: Response, attempt: Int): Long {
        val retryAfterSec = response.header("Retry-After")?.trim()?.toLongOrNull()
        if (retryAfterSec != null && retryAfterSec in 1L..60L) {
            return retryAfterSec * 1_000L
        }
        return retryDelaysMs[(attempt - 1).coerceIn(0, retryDelaysMs.lastIndex)]
    }

    private fun parseHeaders(headersJson: String): Map<String, String> {
        if (headersJson.isBlank() || headersJson == "{}") return emptyMap()
        return runCatching {
            Json.decodeFromString<Map<String, String>>(headersJson)
        }.getOrDefault(emptyMap())
    }
}
