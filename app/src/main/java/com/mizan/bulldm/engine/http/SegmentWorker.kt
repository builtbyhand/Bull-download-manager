package com.mizan.bulldm.engine.http

import android.content.Context
import com.mizan.bulldm.R
import com.mizan.bulldm.core.model.DownloadTask
import com.mizan.bulldm.core.model.Segment
import com.mizan.bulldm.core.network.ConnectivityObserver
import com.mizan.bulldm.core.storage.DestinationWriter
import com.mizan.bulldm.core.storage.SafAccessException
import com.mizan.bulldm.data.DownloadRepository
import com.mizan.bulldm.di.IoDispatcher
import com.mizan.bulldm.engine.SpeedLimiter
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
import java.util.concurrent.atomic.AtomicLong
import javax.inject.Inject
import javax.inject.Singleton

sealed interface SegmentOutcome {
    data class Completed(val finalWrittenBytes: Long) : SegmentOutcome
    data class Failed(val message: String) : SegmentOutcome
    data class ConnectionLimited(val retryAfterMs: Long?) : SegmentOutcome
    data object SurplusStopped : SegmentOutcome
    data object ServerReturned200 : SegmentOutcome
    data object NetworkLost : SegmentOutcome
    data object Cancelled : SegmentOutcome
}

@Singleton
class SegmentWorker @Inject constructor(
    @param:ApplicationContext private val context: Context,
    private val okHttpClient: OkHttpClient,
    private val repository: DownloadRepository,
    private val destinationWriter: DestinationWriter,
    private val connectivityObserver: ConnectivityObserver,
    private val speedLimiter: SpeedLimiter,
    @param:IoDispatcher private val ioDispatcher: CoroutineDispatcher,
) {
    private val retryDelaysMs = longArrayOf(2_000L, 4_000L, 8_000L, 16_000L, 30_000L)

    suspend fun run(
        task: DownloadTask,
        initialSegment: Segment,
        endByteOverride: AtomicLong,
        wifiOnly: () -> Boolean,
        speedMeter: SpeedMeter,
        canLowerLimit: () -> Boolean,
        hasEarlierSuccess: () -> Boolean,
        hasOtherHealthyConnections: (segmentId: Long) -> Boolean,
        onSegmentProgress: (segmentId: Long, downloadedBytes: Long) -> Unit,
        onTransferringChanged: (Boolean) -> Unit,
        onHealthyChanged: (segmentId: Long, healthy: Boolean) -> Unit,
    ): SegmentOutcome = withContext(ioDispatcher) {
        val useRange = task.supportsRanges && task.totalBytes > 0L
        var writtenInSegment = if (useRange) initialSegment.downloadedBytes else 0L
        var attempt = 0
        val destinationUri = task.destinationUri ?: return@withContext SegmentOutcome.Failed(
            context.getString(R.string.error_unexpected),
        )

        while (true) {
            currentCoroutineContext().ensureActive()
            var bytesReadThisAttempt = 0L

            if (!connectivityObserver.isNetworkAvailable(wifiOnly())) {
                return@withContext SegmentOutcome.NetworkLost
            }

            val currentEnd = endByteOverride.get()
            if (useRange && currentEnd >= initialSegment.startByte) {
                val segLen = currentEnd - initialSegment.startByte + 1L
                if (writtenInSegment >= segLen) {
                    return@withContext SegmentOutcome.Completed(writtenInSegment)
                }
            }

            try {
                val resumeFrom = initialSegment.startByte + writtenInSegment
                val requestUrl = task.finalUrl ?: task.url
                val requestBuilder = Request.Builder().url(requestUrl)
                parseHeaders(task.headersJson).forEach { (k, v) ->
                    if (k.isNotBlank()) requestBuilder.header(k, v)
                }

                if (useRange) {
                    requestBuilder.header("Range", "bytes=$resumeFrom-$currentEnd")
                    if (writtenInSegment > 0L) {
                        val strongEtag = task.etag?.takeIf { !it.trim().startsWith("W/") }
                        val ifRange = strongEtag ?: task.lastModified
                        if (!ifRange.isNullOrBlank()) {
                            requestBuilder.header("If-Range", ifRange)
                        }
                    }
                }

                val call = okHttpClient.newCall(requestBuilder.build())
                val outcome: SegmentOutcome? = coroutineScope {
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
                                return@coroutineScope SegmentOutcome.ServerReturned200
                            }

                            if (code == 416) {
                                val latestEnd = endByteOverride.get()
                                val segLen = if (latestEnd >= initialSegment.startByte) {
                                    latestEnd - initialSegment.startByte + 1L
                                } else {
                                    task.totalBytes
                                }
                                if (segLen > 0L && writtenInSegment >= segLen) {
                                    return@coroutineScope SegmentOutcome.Completed(writtenInSegment)
                                }
                                writtenInSegment = 0L
                                repository.updateSegmentProgress(initialSegment.id, 0L)
                                onSegmentProgress(initialSegment.id, 0L)
                                return@coroutineScope null
                            }

                            if (code == 429 || code == 503) {
                                if (canLowerLimit()) {
                                    return@coroutineScope SegmentOutcome.ConnectionLimited(
                                        parseRetryAfterMs(resp),
                                    )
                                }
                            }
                            if (code == 403 && hasEarlierSuccess() && canLowerLimit()) {
                                return@coroutineScope SegmentOutcome.ConnectionLimited(null)
                            }
                            if (code in setOf(401, 403)) {
                                return@coroutineScope SegmentOutcome.Failed(
                                    context.getString(R.string.error_access_denied),
                                )
                            }
                            if (code == 404) {
                                return@coroutineScope SegmentOutcome.Failed(
                                    context.getString(R.string.error_not_found),
                                )
                            }
                            if (code == 410) {
                                return@coroutineScope SegmentOutcome.Failed(
                                    context.getString(R.string.error_link_expired),
                                )
                            }
                            if (code in 400..499 && code != 408 && code != 429) {
                                return@coroutineScope SegmentOutcome.Failed(
                                    context.getString(R.string.error_server_code, code),
                                )
                            }
                            if (code == 408 || code == 429 || code >= 500) {
                                attempt++
                                if (attempt > retryDelaysMs.size) {
                                    return@coroutineScope SegmentOutcome.Failed(
                                        context.getString(R.string.error_server_code, code),
                                    )
                                }
                                delay(resolveRetryDelayMs(resp, attempt))
                                return@coroutineScope null
                            }

                            val expectedSuccess = if (useRange) code == 206 else resp.isSuccessful
                            if (!expectedSuccess) {
                                return@coroutineScope SegmentOutcome.Failed(
                                    context.getString(R.string.error_server_code, code),
                                )
                            }

                            val body = resp.body
                            val stream = body.byteStream()
                            val buffer = ByteArray(64 * 1024)
                            if (!useRange) {
                                writtenInSegment = 0L
                            }

                            onHealthyChanged(initialSegment.id, true)
                            onTransferringChanged(true)
                            try {
                                destinationWriter.open(task.destinationType, destinationUri).use { handle ->
                                    var lastDbFlushAt = System.currentTimeMillis()
                                    while (true) {
                                        currentCoroutineContext().ensureActive()

                                        val latestEnd = endByteOverride.get()
                                        val remainingInSegment = if (useRange && latestEnd >= initialSegment.startByte) {
                                            (latestEnd - (initialSegment.startByte + writtenInSegment) + 1L)
                                                .coerceAtLeast(0L)
                                        } else {
                                            Long.MAX_VALUE
                                        }
                                        if (remainingInSegment == 0L) {
                                            break
                                        }

                                        val toRead = minOf(buffer.size.toLong(), remainingInSegment).toInt()
                                        val read = stream.read(buffer, 0, toRead)
                                        if (read == -1) break
                                        if (read > 0) {
                                            val filePos = initialSegment.startByte + writtenInSegment
                                            destinationWriter.writeAt(handle, filePos, buffer, read)
                                            writtenInSegment += read
                                            bytesReadThisAttempt += read
                                            speedMeter.recordBytes(read.toLong())
                                            onSegmentProgress(initialSegment.id, writtenInSegment)
                                            speedLimiter.acquire(read)

                                            val now = System.currentTimeMillis()
                                            if (now - lastDbFlushAt >= 1_000L) {
                                                lastDbFlushAt = now
                                                repository.updateSegmentProgress(initialSegment.id, writtenInSegment)
                                            }
                                        }
                                    }
                                }
                            } finally {
                                onTransferringChanged(false)
                                onHealthyChanged(initialSegment.id, false)
                                withContext(NonCancellable) {
                                    repository.updateSegmentProgress(initialSegment.id, writtenInSegment)
                                }
                            }

                            val latestEnd = endByteOverride.get()
                            if (useRange && latestEnd >= initialSegment.startByte) {
                                val expectedLen = latestEnd - initialSegment.startByte + 1L
                                if (writtenInSegment < expectedLen) {
                                    if (!connectivityObserver.isNetworkAvailable(wifiOnly())) {
                                        if (connectivityObserver.awaitNetworkAvailable(wifiOnly())) {
                                            return@coroutineScope null
                                        }
                                        return@coroutineScope SegmentOutcome.NetworkLost
                                    }
                                    attempt++
                                    if (attempt > retryDelaysMs.size) {
                                        return@coroutineScope SegmentOutcome.Failed(
                                            context.getString(R.string.error_server_no_response),
                                        )
                                    }
                                    delay(retryDelaysMs[attempt - 1])
                                    return@coroutineScope null
                                }
                            }
                            SegmentOutcome.Completed(writtenInSegment)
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
            } catch (e: SafAccessException) {
                return@withContext SegmentOutcome.Failed(
                    e.message ?: context.getString(R.string.error_saf_inaccessible),
                )
            } catch (_: IOException) {
                repository.updateSegmentProgress(initialSegment.id, writtenInSegment)
                if (!connectivityObserver.isNetworkAvailable(wifiOnly())) {
                    if (connectivityObserver.awaitNetworkAvailable(wifiOnly())) {
                        continue
                    }
                    return@withContext SegmentOutcome.NetworkLost
                }
                if (bytesReadThisAttempt == 0L && canLowerLimit() && hasOtherHealthyConnections(initialSegment.id)) {
                    return@withContext SegmentOutcome.ConnectionLimited(null)
                }
                attempt++
                if (attempt > retryDelaysMs.size) {
                    return@withContext SegmentOutcome.Failed(
                        context.getString(R.string.error_server_no_response),
                    )
                }
                delay(retryDelaysMs[attempt - 1])
            }
        }
        SegmentOutcome.Cancelled
    }

    private fun parseRetryAfterMs(response: Response): Long? {
        val retryAfterSec = response.header("Retry-After")?.trim()?.toLongOrNull() ?: return null
        if (retryAfterSec <= 0L) return null
        return retryAfterSec.coerceAtMost(60L) * 1_000L
    }

    private fun resolveRetryDelayMs(response: Response, attempt: Int): Long {
        parseRetryAfterMs(response)?.let { return it }
        return retryDelaysMs[(attempt - 1).coerceIn(0, retryDelaysMs.lastIndex)]
    }

    private fun parseHeaders(headersJson: String): Map<String, String> {
        if (headersJson.isBlank() || headersJson == "{}") return emptyMap()
        return runCatching {
            Json.decodeFromString<Map<String, String>>(headersJson)
        }.getOrDefault(emptyMap())
    }
}
