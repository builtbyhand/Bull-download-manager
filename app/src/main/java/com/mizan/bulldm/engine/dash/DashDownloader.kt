package com.mizan.bulldm.engine.dash

import android.content.Context
import com.mizan.bulldm.R
import com.mizan.bulldm.core.model.DownloadStatus
import com.mizan.bulldm.core.model.DownloadTask
import com.mizan.bulldm.core.network.ConnectivityObserver
import com.mizan.bulldm.core.storage.DestinationWriter
import com.mizan.bulldm.core.storage.FileNameResolver
import com.mizan.bulldm.core.storage.SafAccessException
import com.mizan.bulldm.core.storage.StorageManager
import com.mizan.bulldm.data.DownloadRepository
import com.mizan.bulldm.di.DefaultDispatcher
import com.mizan.bulldm.di.IoDispatcher
import com.mizan.bulldm.engine.SpeedLimiter
import com.mizan.bulldm.engine.SpeedMeter
import com.mizan.bulldm.engine.hls.TsToMp4Remuxer
import com.mizan.bulldm.engine.http.DownloadOutcome
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.awaitCancellation
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.delay
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Semaphore
import kotlinx.coroutines.sync.withPermit
import kotlinx.coroutines.withContext
import kotlinx.serialization.json.Json
import okhttp3.OkHttpClient
import okhttp3.Request
import java.io.File
import java.io.FileInputStream
import java.io.FileOutputStream
import java.io.IOException
import java.util.concurrent.atomic.AtomicInteger
import java.util.concurrent.atomic.AtomicLong
import javax.inject.Inject
import javax.inject.Singleton
import kotlin.coroutines.coroutineContext

@Singleton
class DashDownloader @Inject constructor(
    @param:ApplicationContext private val context: Context,
    private val okHttpClient: OkHttpClient,
    private val repository: DownloadRepository,
    private val storageManager: StorageManager,
    private val destinationWriter: DestinationWriter,
    private val connectivityObserver: ConnectivityObserver,
    private val speedLimiter: SpeedLimiter,
    private val tsToMp4Remuxer: TsToMp4Remuxer,
    @param:IoDispatcher private val ioDispatcher: CoroutineDispatcher,
    @param:DefaultDispatcher private val defaultDispatcher: CoroutineDispatcher,
) {
    suspend fun fetchManifest(url: String, headers: Map<String, String>): String? {
        return withContext(ioDispatcher) {
            val request = buildRequest(url, headers)
            val call = okHttpClient.newCall(request)
            try {
                coroutineScope {
                    val cancelWatcher = launch {
                        try {
                            awaitCancellation()
                        } finally {
                            call.cancel()
                        }
                    }
                    try {
                        call.execute().use { resp ->
                            if (!resp.isSuccessful) null else resp.body.string()
                        }
                    } finally {
                        cancelWatcher.cancel()
                    }
                }
            } catch (e: CancellationException) {
                throw e
            } catch (_: IOException) {
                null
            }
        }
    }

    suspend fun download(
        task: DownloadTask,
        wifiOnly: () -> Boolean,
        speedMeter: SpeedMeter,
        onProgress: (downloadedBytes: Long, doneSegments: Int, totalSegments: Int) -> Unit,
        onTransferringChanged: (Boolean) -> Unit,
    ): DownloadOutcome {
        val headers = parseHeaders(task.headersJson)
        val manifestUrl = task.finalUrl ?: task.url
        val mpdText = try {
            fetchTextWithRetry(manifestUrl, headers, wifiOnly)
        } catch (e: DashFatalException) {
            return DownloadOutcome.Failed(e.message ?: context.getString(R.string.error_unexpected))
        } catch (_: DashNetworkLostException) {
            return DownloadOutcome.NetworkLost
        }

        val manifest = when (val parsed = MpdParser.parse(manifestUrl, mpdText)) {
            is MpdParseOutcome.Success -> parsed.manifest
            is MpdParseOutcome.Error -> return DownloadOutcome.Failed(mapErrorMessage(parsed.error))
        }

        val videoRep = task.dashVideoRepId?.let { id ->
            manifest.videoRepresentations.firstOrNull { it.id == id }
        } ?: manifest.videoRepresentations.firstOrNull()

        val audioRep = task.dashAudioRepId?.let { id ->
            manifest.audioRepresentations.firstOrNull { it.id == id }
        } ?: manifest.audioRepresentations.firstOrNull()

        if (videoRep == null && audioRep == null) {
            return DownloadOutcome.Failed(context.getString(R.string.error_dash_no_representation))
        }

        val estimatedBytes = listOfNotNull(
            videoRep?.estimatedBytes?.takeIf { it > 0L },
            audioRep?.estimatedBytes?.takeIf { it > 0L },
        ).sum()
        if (estimatedBytes > 0L &&
            !storageManager.hasEnoughSpace(estimatedBytes * 3L, task.destinationType, task.treeUri)
        ) {
            return DownloadOutcome.Failed(storageManager.insufficientSpaceMessage())
        }

        val cacheDir = storageManager.hlsCacheDir(task.id)
        val videoUnits = buildTrackUnits(
            initUrl = videoRep?.initUrl,
            segmentUrls = videoRep?.segmentUrls.orEmpty(),
            singleFileUrl = videoRep?.singleFileUrl,
            prefix = "v",
        )
        val audioUnits = buildTrackUnits(
            initUrl = audioRep?.initUrl,
            segmentUrls = audioRep?.segmentUrls.orEmpty(),
            singleFileUrl = audioRep?.singleFileUrl,
            prefix = "a",
        )
        val allUnits = videoUnits + audioUnits
        val totalSegments = allUnits.size
        if (totalSegments == 0) {
            return DownloadOutcome.Failed(context.getString(R.string.error_dash_no_representation))
        }

        val doneCount = AtomicInteger(0)
        val totalBytes = AtomicLong(0L)
        allUnits.forEach { unit ->
            val f = File(cacheDir, unit.fileName)
            if (f.exists()) {
                doneCount.incrementAndGet()
                totalBytes.addAndGet(f.length())
            }
        }
        onProgress(totalBytes.get(), doneCount.get(), totalSegments)

        val semaphore = Semaphore(MAX_WORKERS)
        val transferringCount = AtomicInteger(0)
        var failureMessage: String? = null
        var networkLost = false

        try {
            coroutineScope {
                allUnits.map { unit ->
                    launch {
                        val doneFile = File(cacheDir, unit.fileName)
                        if (doneFile.exists()) return@launch
                        val partFile = File(cacheDir, "${unit.fileName}.part")
                        semaphore.withPermit {
                            if (!coroutineContext.isActive) return@withPermit
                            downloadSegmentWithRetry(
                                url = unit.url,
                                doneFile = doneFile,
                                partFile = partFile,
                                headers = headers,
                                wifiOnly = wifiOnly,
                                speedMeter = speedMeter,
                                onBytesAdded = { added ->
                                    val total = totalBytes.addAndGet(added)
                                    onProgress(total, doneCount.get(), totalSegments)
                                },
                                onTransferring = { transferring ->
                                    val count = if (transferring) {
                                        transferringCount.incrementAndGet()
                                    } else {
                                        transferringCount.decrementAndGet().coerceAtLeast(0)
                                    }
                                    onTransferringChanged(count > 0)
                                },
                            )
                            val done = doneCount.incrementAndGet()
                            val currentBytes = totalBytes.get()
                            onProgress(currentBytes, done, totalSegments)
                            repository.updateHlsProgress(task.id, currentBytes, done, totalSegments)
                        }
                    }
                }.forEach { it.join() }
            }
        } catch (e: CancellationException) {
            throw e
        } catch (e: DashFatalException) {
            failureMessage = e.message ?: context.getString(R.string.error_unexpected)
        } catch (_: DashNetworkLostException) {
            networkLost = true
        }

        if (networkLost) return DownloadOutcome.NetworkLost
        if (failureMessage != null) return DownloadOutcome.Failed(failureMessage)

        repository.updateStatus(task.id, DownloadStatus.PROCESSING)

        val trackFiles = mutableListOf<File>()
        if (videoUnits.isNotEmpty()) {
            val videoFile = File(cacheDir, "video_track.mp4")
            concatenateUnits(cacheDir, videoUnits, videoFile)
            trackFiles.add(videoFile)
        }
        if (audioUnits.isNotEmpty()) {
            val audioFile = File(cacheDir, "audio_track.mp4")
            concatenateUnits(cacheDir, audioUnits, audioFile)
            trackFiles.add(audioFile)
        }

        val outputSourceFile = File(cacheDir, "output.mp4")
        val ok = withContext(defaultDispatcher) {
            tsToMp4Remuxer.muxTracks(trackFiles, outputSourceFile)
        }
        if (!ok) {
            return DownloadOutcome.Failed(context.getString(R.string.error_unexpected))
        }

        val finalSize = outputSourceFile.length()
        if (!storageManager.hasEnoughSpace(finalSize, task.destinationType, task.treeUri)) {
            return DownloadOutcome.Failed(storageManager.insufficientSpaceMessage())
        }

        val baseName = task.fileName
            .substringBeforeLast('.')
            .ifBlank { FileNameResolver.sanitize(task.fileName) }
        val finalName = "$baseName.mp4"

        val prepared = try {
            storageManager.prepareDestination(
                fileName = finalName,
                mimeType = "video/mp4",
                destinationType = task.destinationType,
                treeUri = task.treeUri,
            )
        } catch (e: SafAccessException) {
            return DownloadOutcome.Failed(e.message ?: storageManager.safInaccessibleMessage())
        }

        try {
            withContext(ioDispatcher) {
                val buffer = ByteArray(COPY_BUFFER_SIZE)
                var position = 0L
                destinationWriter.open(prepared.destinationType, prepared.destinationUri).use { handle ->
                    FileInputStream(outputSourceFile).use { input ->
                        while (true) {
                            currentCoroutineContext().ensureActive()
                            val read = input.read(buffer)
                            if (read <= 0) break
                            destinationWriter.writeAt(handle, position, buffer, read)
                            position += read
                        }
                    }
                }
            }
            storageManager.markCompleted(prepared.destinationType, prepared.destinationUri, "video/mp4")
        } catch (e: SafAccessException) {
            return DownloadOutcome.Failed(e.message ?: storageManager.safInaccessibleMessage())
        }

        repository.updateHlsOutput(
            id = task.id,
            fileName = prepared.resolvedFileName,
            mimeType = "video/mp4",
            destinationType = prepared.destinationType,
            destinationUri = prepared.destinationUri,
            downloadedBytes = finalSize,
            hlsDoneSegments = totalSegments,
            hlsTotalSegments = totalSegments,
        )

        storageManager.deleteHlsCacheDir(task.id)
        return DownloadOutcome.Completed(finalSize)
    }

    private fun buildTrackUnits(
        initUrl: String?,
        segmentUrls: List<String>,
        singleFileUrl: String?,
        prefix: String,
    ): List<DashSegmentUnit> {
        if (!singleFileUrl.isNullOrBlank()) {
            return listOf(DashSegmentUnit(singleFileUrl, "${prefix}_single.mp4"))
        }
        val list = mutableListOf<DashSegmentUnit>()
        if (!initUrl.isNullOrBlank()) {
            list.add(DashSegmentUnit(initUrl, "${prefix}_init.mp4"))
        }
        segmentUrls.forEachIndexed { idx, url ->
            list.add(DashSegmentUnit(url, "${prefix}_seg_${idx.toString().padStart(6, '0')}.m4s"))
        }
        return list
    }

    private suspend fun concatenateUnits(
        cacheDir: File,
        units: List<DashSegmentUnit>,
        destFile: File,
    ) {
        withContext(ioDispatcher) {
            val buffer = ByteArray(COPY_BUFFER_SIZE)
            FileOutputStream(destFile).use { out ->
                for (unit in units) {
                    val file = File(cacheDir, unit.fileName)
                    if (!file.exists()) continue
                    FileInputStream(file).use { input ->
                        while (true) {
                            val read = input.read(buffer)
                            if (read <= 0) break
                            out.write(buffer, 0, read)
                        }
                    }
                }
            }
        }
    }

    private suspend fun downloadSegmentWithRetry(
        url: String,
        doneFile: File,
        partFile: File,
        headers: Map<String, String>,
        wifiOnly: () -> Boolean,
        speedMeter: SpeedMeter,
        onBytesAdded: (Long) -> Unit,
        onTransferring: (Boolean) -> Unit,
    ) {
        var attempt = 0
        while (true) {
            if (!connectivityObserver.isNetworkAvailable(wifiOnly())) {
                if (connectivityObserver.awaitNetworkAvailable(wifiOnly())) continue
                throw DashNetworkLostException()
            }
            var bytesWrittenThisAttempt = 0L
            try {
                withContext(ioDispatcher) {
                    val call = okHttpClient.newCall(buildRequest(url, headers))
                    coroutineScope {
                        val cancelWatcher = launch {
                            try {
                                awaitCancellation()
                            } finally {
                                call.cancel()
                            }
                        }
                        try {
                            call.execute().use { resp ->
                                val code = resp.code
                                if (code in setOf(401, 403)) {
                                    throw DashFatalException(context.getString(R.string.error_access_denied))
                                }
                                if (code == 404) {
                                    throw DashFatalException(context.getString(R.string.error_not_found))
                                }
                                if (code == 410) {
                                    throw DashFatalException(context.getString(R.string.error_link_expired))
                                }
                                if (code in 400..499 && code != 408 && code != 429) {
                                    throw DashFatalException(context.getString(R.string.error_server_code, code))
                                }
                                if (code == 408 || code == 429 || code >= 500) {
                                    throw RetryableDashHttpException(code)
                                }

                                val stream = resp.body.byteStream()
                                val buffer = ByteArray(64 * 1024)
                                onTransferring(true)
                                try {
                                    FileOutputStream(partFile, false).use { out ->
                                        while (true) {
                                            if (!coroutineContext.isActive) throw CancellationException()
                                            val read = stream.read(buffer)
                                            if (read == -1) break
                                            if (read > 0) {
                                                out.write(buffer, 0, read)
                                                bytesWrittenThisAttempt += read
                                                speedMeter.recordBytes(read.toLong())
                                                onBytesAdded(read.toLong())
                                                speedLimiter.acquire(read)
                                            }
                                        }
                                    }
                                } finally {
                                    onTransferring(false)
                                }
                            }
                        } finally {
                            cancelWatcher.cancel()
                        }
                    }
                }
                if (!partFile.renameTo(doneFile)) {
                    partFile.copyTo(doneFile, overwrite = true)
                    partFile.delete()
                }
                return
            } catch (e: CancellationException) {
                throw e
            } catch (e: DashFatalException) {
                throw e
            } catch (e: RetryableDashHttpException) {
                if (bytesWrittenThisAttempt > 0L) onBytesAdded(-bytesWrittenThisAttempt)
                partFile.delete()
                attempt++
                if (attempt > RETRY_DELAYS_MS.size) {
                    throw DashFatalException(context.getString(R.string.error_server_code, e.code))
                }
                delay(RETRY_DELAYS_MS[attempt - 1])
            } catch (_: IOException) {
                if (bytesWrittenThisAttempt > 0L) onBytesAdded(-bytesWrittenThisAttempt)
                partFile.delete()
                if (!connectivityObserver.isNetworkAvailable(wifiOnly())) {
                    if (connectivityObserver.awaitNetworkAvailable(wifiOnly())) continue
                    throw DashNetworkLostException()
                }
                attempt++
                if (attempt > RETRY_DELAYS_MS.size) {
                    throw DashFatalException(context.getString(R.string.error_server_no_response))
                }
                delay(RETRY_DELAYS_MS[attempt - 1])
            }
        }
    }

    private suspend fun fetchTextWithRetry(
        url: String,
        headers: Map<String, String>,
        wifiOnly: () -> Boolean,
    ): String {
        var attempt = 0
        while (true) {
            if (!connectivityObserver.isNetworkAvailable(wifiOnly())) {
                if (connectivityObserver.awaitNetworkAvailable(wifiOnly())) continue
                throw DashNetworkLostException()
            }
            try {
                return withContext(ioDispatcher) {
                    val call = okHttpClient.newCall(buildRequest(url, headers))
                    coroutineScope {
                        val cancelWatcher = launch {
                            try {
                                awaitCancellation()
                            } finally {
                                call.cancel()
                            }
                        }
                        try {
                            call.execute().use { resp ->
                                val code = resp.code
                                if (code in setOf(401, 403)) {
                                    throw DashFatalException(context.getString(R.string.error_access_denied))
                                }
                                if (code == 404) {
                                    throw DashFatalException(context.getString(R.string.error_not_found))
                                }
                                if (code == 410) {
                                    throw DashFatalException(context.getString(R.string.error_link_expired))
                                }
                                if (!resp.isSuccessful) {
                                    if (code == 408 || code == 429 || code >= 500) {
                                        throw RetryableDashHttpException(code)
                                    }
                                    throw DashFatalException(context.getString(R.string.error_server_code, code))
                                }
                                resp.body.string()
                            }
                        } finally {
                            cancelWatcher.cancel()
                        }
                    }
                }
            } catch (e: CancellationException) {
                throw e
            } catch (e: DashFatalException) {
                throw e
            } catch (e: RetryableDashHttpException) {
                attempt++
                if (attempt > RETRY_DELAYS_MS.size) {
                    throw DashFatalException(context.getString(R.string.error_server_code, e.code))
                }
                delay(RETRY_DELAYS_MS[attempt - 1])
            } catch (_: IOException) {
                if (!connectivityObserver.isNetworkAvailable(wifiOnly())) {
                    if (connectivityObserver.awaitNetworkAvailable(wifiOnly())) continue
                    throw DashNetworkLostException()
                }
                attempt++
                if (attempt > RETRY_DELAYS_MS.size) {
                    throw DashFatalException(context.getString(R.string.error_server_no_response))
                }
                delay(RETRY_DELAYS_MS[attempt - 1])
            }
        }
    }

    fun mapErrorMessage(error: DashParseError): String = when (error) {
        DashParseError.LIVE_UNSUPPORTED -> context.getString(R.string.error_hls_live_unsupported)
        DashParseError.DRM_UNSUPPORTED -> context.getString(R.string.error_hls_drm_unsupported)
        DashParseError.MULTI_PERIOD_UNSUPPORTED -> context.getString(R.string.error_dash_multi_period)
        DashParseError.UNSUPPORTED_CODECS -> context.getString(R.string.error_dash_unsupported_codecs)
        DashParseError.NO_USABLE_REPRESENTATION -> context.getString(R.string.error_dash_no_representation)
    }

    private fun buildRequest(url: String, headers: Map<String, String>): Request {
        val builder = Request.Builder().url(url)
        headers.forEach { (k, v) -> if (k.isNotBlank()) builder.header(k, v) }
        return builder.build()
    }

    private fun parseHeaders(headersJson: String): Map<String, String> {
        if (headersJson.isBlank() || headersJson == "{}") return emptyMap()
        return runCatching {
            Json.decodeFromString<Map<String, String>>(headersJson)
        }.getOrDefault(emptyMap())
    }

    private data class DashSegmentUnit(
        val url: String,
        val fileName: String,
    )

    private class DashFatalException(message: String) : Exception(message)
    private class DashNetworkLostException : Exception()
    private class RetryableDashHttpException(val code: Int) : Exception()

    private companion object {
        const val MAX_WORKERS = 8
        const val COPY_BUFFER_SIZE = 64 * 1024
        val RETRY_DELAYS_MS = longArrayOf(2_000L, 4_000L, 8_000L, 16_000L, 30_000L)
    }
}
