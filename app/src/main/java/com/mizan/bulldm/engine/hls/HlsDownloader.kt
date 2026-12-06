package com.mizan.bulldm.engine.hls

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
import com.mizan.bulldm.engine.http.DownloadOutcome
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.awaitCancellation
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.delay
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
import java.nio.ByteBuffer
import java.util.concurrent.ConcurrentHashMap
import java.util.concurrent.atomic.AtomicInteger
import java.util.concurrent.atomic.AtomicLong
import javax.crypto.Cipher
import javax.crypto.spec.IvParameterSpec
import javax.crypto.spec.SecretKeySpec
import javax.inject.Inject
import javax.inject.Singleton
import kotlin.coroutines.coroutineContext

@Singleton
class HlsDownloader @Inject constructor(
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
    suspend fun fetchPlaylist(url: String, headers: Map<String, String>): M3u8Playlist? {
        val text = fetchText(url, headers) ?: return null
        return M3u8Parser.parse(url, text)
    }

    suspend fun download(
        task: DownloadTask,
        wifiOnly: () -> Boolean,
        speedMeter: SpeedMeter,
        onProgress: (downloadedBytes: Long, doneSegments: Int, totalSegments: Int) -> Unit,
        onTransferringChanged: (Boolean) -> Unit,
    ): DownloadOutcome {
        val headers = parseHeaders(task.headersJson)
        val playlistUrl = task.hlsVariantUrl?.takeIf { it.isNotBlank() } ?: task.finalUrl ?: task.url
        val playlistText = try {
            fetchTextWithRetry(playlistUrl, headers, wifiOnly)
        } catch (e: HlsFatalException) {
            return DownloadOutcome.Failed(e.message ?: context.getString(R.string.error_unexpected))
        } catch (_: HlsNetworkLostException) {
            return DownloadOutcome.NetworkLost
        }

        val parsed = M3u8Parser.parse(playlistUrl, playlistText)
        val mediaPlaylist = when (parsed) {
            is M3u8Playlist.Media -> parsed
            is M3u8Playlist.Master -> {
                val firstVariant = parsed.variants.firstOrNull()
                    ?: return DownloadOutcome.Failed(context.getString(R.string.error_unexpected))
                val variantText = try {
                    fetchTextWithRetry(firstVariant.url, headers, wifiOnly)
                } catch (e: HlsFatalException) {
                    return DownloadOutcome.Failed(e.message ?: context.getString(R.string.error_unexpected))
                } catch (_: HlsNetworkLostException) {
                    return DownloadOutcome.NetworkLost
                }
                (M3u8Parser.parse(firstVariant.url, variantText) as? M3u8Playlist.Media)
                    ?: return DownloadOutcome.Failed(context.getString(R.string.error_unexpected))
            }
        }

        if (!mediaPlaylist.isVod) {
            return DownloadOutcome.Failed(context.getString(R.string.error_hls_live_unsupported))
        }
        if (mediaPlaylist.hasUnsupportedKey) {
            return DownloadOutcome.Failed(context.getString(R.string.error_hls_drm_unsupported))
        }
        if (mediaPlaylist.segments.isEmpty()) {
            return DownloadOutcome.Failed(context.getString(R.string.error_unexpected))
        }

        val estimatedPlaylistBytes = estimatePlaylistSizeBytes(mediaPlaylist, headers)
        if (estimatedPlaylistBytes > 0L &&
            !storageManager.hasEnoughSpace(estimatedPlaylistBytes * 3L, task.destinationType, task.treeUri)
        ) {
            return DownloadOutcome.Failed(storageManager.insufficientSpaceMessage())
        }

        val cacheDir = storageManager.hlsCacheDir(task.id)
        val isFmp4 = mediaPlaylist.initSegment != null
        val segExt = if (isFmp4) "m4s" else "ts"
        val totalSegments = mediaPlaylist.segments.size

        val keyCache = ConcurrentHashMap<String, ByteArray>()
        val downloadedBytesAtomic = AtomicLong(0L)
        val doneSegmentsAtomic = AtomicInteger(0)

        // Download init segment first if fMP4
        val initFile = if (mediaPlaylist.initSegment != null) {
            val finalInit = File(cacheDir, "init.mp4")
            if (!finalInit.exists() || finalInit.length() <= 0L) {
                val partInit = File(cacheDir, "init.part")
                val outcome = downloadSingleToBytes(
                    url = mediaPlaylist.initSegment.uri,
                    byteRange = mediaPlaylist.initSegment.byteRange,
                    headers = headers,
                    wifiOnly = wifiOnly,
                    speedMeter = speedMeter,
                )
                when (outcome) {
                    is BytesOutcome.Success -> {
                        partInit.writeBytes(outcome.bytes)
                        if (!partInit.renameTo(finalInit)) {
                            partInit.copyTo(finalInit, overwrite = true)
                            partInit.delete()
                        }
                    }
                    is BytesOutcome.Failed -> return DownloadOutcome.Failed(outcome.message)
                    BytesOutcome.NetworkLost -> return DownloadOutcome.NetworkLost
                }
            }
            downloadedBytesAtomic.addAndGet(finalInit.length())
            finalInit
        } else {
            null
        }

        // Account for already-completed segments on resume
        for (segment in mediaPlaylist.segments) {
            val doneFile = segmentFile(cacheDir, segment.index, segExt)
            if (doneFile.exists() && doneFile.length() > 0L) {
                downloadedBytesAtomic.addAndGet(doneFile.length())
                doneSegmentsAtomic.incrementAndGet()
            }
        }
        onProgress(downloadedBytesAtomic.get(), doneSegmentsAtomic.get(), totalSegments)

        val concurrency = task.connections.coerceIn(1, MAX_HLS_CONNECTIONS)
        val semaphore = Semaphore(concurrency)
        var failureOutcome: DownloadOutcome? = null

        onTransferringChanged(true)
        try {
            coroutineScope {
                for (segment in mediaPlaylist.segments) {
                    val doneFile = segmentFile(cacheDir, segment.index, segExt)
                    if (doneFile.exists() && doneFile.length() > 0L) continue

                    launch {
                        semaphore.withPermit {
                            if (failureOutcome != null || !isActive) return@withPermit
                            val result = downloadSegmentWithRetry(
                                segment = segment,
                                doneFile = doneFile,
                                partFile = File(cacheDir, "seg_${segment.index.toString().padStart(5, '0')}.part"),
                                headers = headers,
                                keyCache = keyCache,
                                wifiOnly = wifiOnly,
                                speedMeter = speedMeter,
                            )
                            when (result) {
                                is SegmentResult.Success -> {
                                    val totalBytesNow = downloadedBytesAtomic.addAndGet(result.bytesWritten)
                                    val doneNow = doneSegmentsAtomic.incrementAndGet()
                                    onProgress(totalBytesNow, doneNow, totalSegments)
                                    repository.updateHlsProgress(task.id, totalBytesNow, doneNow, totalSegments)
                                }
                                is SegmentResult.Failed -> {
                                    if (failureOutcome == null) {
                                        failureOutcome = DownloadOutcome.Failed(result.message)
                                    }
                                }
                                SegmentResult.NetworkLost -> {
                                    if (failureOutcome == null) {
                                        failureOutcome = DownloadOutcome.NetworkLost
                                    }
                                }
                            }
                        }
                    }
                }
            }
        } finally {
            onTransferringChanged(false)
        }

        failureOutcome?.let { return it }
        if (!coroutineContext.isActive) throw CancellationException()

        repository.updateStatus(task.id, DownloadStatus.PROCESSING)

        val joinedFile = File(cacheDir, if (isFmp4) "joined.mp4" else "joined.ts")
        withContext(ioDispatcher) {
            FileOutputStream(joinedFile).use { out ->
                val buffer = ByteArray(COPY_BUFFER_SIZE)
                if (initFile != null && initFile.exists()) {
                    copyStream(initFile, out, buffer)
                }
                for (segment in mediaPlaylist.segments) {
                    val segFile = segmentFile(cacheDir, segment.index, segExt)
                    if (!segFile.exists()) {
                        throw IOException("Missing HLS segment ${segment.index}")
                    }
                    copyStream(segFile, out, buffer)
                }
            }
        }

        val (outputSourceFile, outputExt, outputMime) = if (isFmp4) {
            Triple(joinedFile, "mp4", "video/mp4")
        } else {
            val mp4File = File(cacheDir, "output.mp4")
            val remuxed = withContext(defaultDispatcher) {
                tsToMp4Remuxer.remux(joinedFile, mp4File)
            }
            if (remuxed) {
                Triple(mp4File, "mp4", "video/mp4")
            } else {
                Triple(joinedFile, "ts", "video/mp2t")
            }
        }

        val finalSize = outputSourceFile.length()
        if (!storageManager.hasEnoughSpace(finalSize, task.destinationType, task.treeUri)) {
            return DownloadOutcome.Failed(storageManager.insufficientSpaceMessage())
        }

        val baseName = task.fileName
            .substringBeforeLast('.')
            .ifBlank { FileNameResolver.sanitize(task.fileName) }
        val finalName = "$baseName.$outputExt"

        val prepared = try {
            storageManager.prepareDestination(
                fileName = finalName,
                mimeType = outputMime,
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
                            val read = input.read(buffer)
                            if (read <= 0) break
                            destinationWriter.writeAt(handle, position, buffer, read)
                            position += read
                        }
                    }
                }
            }
            storageManager.markCompleted(prepared.destinationType, prepared.destinationUri, outputMime)
        } catch (e: SafAccessException) {
            return DownloadOutcome.Failed(e.message ?: storageManager.safInaccessibleMessage())
        }

        repository.updateHlsOutput(
            id = task.id,
            fileName = prepared.resolvedFileName,
            mimeType = outputMime,
            destinationType = prepared.destinationType,
            destinationUri = prepared.destinationUri,
            downloadedBytes = finalSize,
            hlsDoneSegments = totalSegments,
            hlsTotalSegments = totalSegments,
        )

        storageManager.deleteHlsCacheDir(task.id)
        return DownloadOutcome.Completed(finalSize)
    }

    private suspend fun downloadSegmentWithRetry(
        segment: HlsSegment,
        doneFile: File,
        partFile: File,
        headers: Map<String, String>,
        keyCache: ConcurrentHashMap<String, ByteArray>,
        wifiOnly: () -> Boolean,
        speedMeter: SpeedMeter,
    ): SegmentResult {
        val rawOutcome = downloadSingleToBytes(
            url = segment.uri,
            byteRange = segment.byteRange,
            headers = headers,
            wifiOnly = wifiOnly,
            speedMeter = speedMeter,
        )
        val rawBytes = when (rawOutcome) {
            is BytesOutcome.Success -> rawOutcome.bytes
            is BytesOutcome.Failed -> return SegmentResult.Failed(rawOutcome.message)
            BytesOutcome.NetworkLost -> return SegmentResult.NetworkLost
        }

        val finalBytes = when (segment.key.method) {
            HlsKeyMethod.NONE -> rawBytes
            HlsKeyMethod.UNSUPPORTED -> {
                return SegmentResult.Failed(context.getString(R.string.error_hls_drm_unsupported))
            }
            HlsKeyMethod.AES_128 -> {
                val keyUri = segment.key.uri
                    ?: return SegmentResult.Failed(context.getString(R.string.error_unexpected))
                val keyBytes = keyCache[keyUri] ?: run {
                    when (val keyOutcome = downloadSingleToBytes(keyUri, null, headers, wifiOnly, speedMeter)) {
                        is BytesOutcome.Success -> {
                            keyCache[keyUri] = keyOutcome.bytes
                            keyOutcome.bytes
                        }
                        is BytesOutcome.Failed -> return SegmentResult.Failed(keyOutcome.message)
                        BytesOutcome.NetworkLost -> return SegmentResult.NetworkLost
                    }
                }
                val iv = resolveIv(segment.key.ivHex, segment.sequenceNumber)
                try {
                    val cipher = Cipher.getInstance("AES/CBC/PKCS5Padding")
                    cipher.init(Cipher.DECRYPT_MODE, SecretKeySpec(keyBytes, "AES"), IvParameterSpec(iv))
                    cipher.doFinal(rawBytes)
                } catch (_: Exception) {
                    return SegmentResult.Failed(context.getString(R.string.error_unexpected))
                }
            }
        }

        withContext(ioDispatcher) {
            partFile.writeBytes(finalBytes)
            if (!partFile.renameTo(doneFile)) {
                partFile.copyTo(doneFile, overwrite = true)
                partFile.delete()
            }
        }
        return SegmentResult.Success(finalBytes.size.toLong())
    }

    private suspend fun downloadSingleToBytes(
        url: String,
        byteRange: HlsByteRange?,
        headers: Map<String, String>,
        wifiOnly: () -> Boolean,
        speedMeter: SpeedMeter,
    ): BytesOutcome {
        var attempt = 0
        while (coroutineContext.isActive) {
            if (!connectivityObserver.isNetworkAvailable(wifiOnly())) {
                return BytesOutcome.NetworkLost
            }
            try {
                val requestBuilder = Request.Builder().url(url).get()
                headers.forEach { (k, v) -> requestBuilder.header(k, v) }
                if (byteRange != null) {
                    val end = byteRange.offset + byteRange.length - 1L
                    requestBuilder.header("Range", "bytes=${byteRange.offset}-$end")
                }

                val call = okHttpClient.newCall(requestBuilder.build())
                val response = coroutineScope {
                    val cancelWatcher = launch {
                        try {
                            awaitCancellation()
                        } finally {
                            call.cancel()
                        }
                    }
                    try {
                        call.execute()
                    } finally {
                        cancelWatcher.cancel()
                    }
                }

                response.use { resp ->
                    val code = resp.code
                    if (code in 200..299) {
                        val bytes = resp.body.bytes()
                        val count = bytes.size.toLong()
                        if (count > 0L) {
                            speedLimiter.acquire(count.coerceAtMost(Int.MAX_VALUE.toLong()).toInt())
                            speedMeter.recordBytes(count)
                        }
                        return BytesOutcome.Success(bytes)
                    }
                    when (code) {
                        401, 403 -> return BytesOutcome.Failed(context.getString(R.string.error_access_denied))
                        404 -> return BytesOutcome.Failed(context.getString(R.string.error_not_found))
                        410 -> return BytesOutcome.Failed(context.getString(R.string.error_link_expired))
                        408, 429, in 500..599 -> {
                            val retryAfter = resp.header("Retry-After")?.toLongOrNull()
                            if (attempt >= RETRY_DELAYS_MS.size) {
                                return BytesOutcome.Failed(context.getString(R.string.error_server_code, code))
                            }
                            val waitMs = if (retryAfter != null && retryAfter in 1L..60L) {
                                retryAfter * 1000L
                            } else {
                                RETRY_DELAYS_MS[attempt]
                            }
                            attempt++
                            delay(waitMs)
                        }
                        else -> return BytesOutcome.Failed(context.getString(R.string.error_server_code, code))
                    }
                }
            } catch (e: CancellationException) {
                throw e
            } catch (_: IOException) {
                if (!connectivityObserver.isNetworkAvailable(wifiOnly())) {
                    if (connectivityObserver.awaitNetworkAvailable(wifiOnly())) {
                        continue
                    }
                    return BytesOutcome.NetworkLost
                }
                if (attempt >= RETRY_DELAYS_MS.size) {
                    return BytesOutcome.Failed(context.getString(R.string.error_unexpected))
                }
                delay(RETRY_DELAYS_MS[attempt])
                attempt++
            }
        }
        throw CancellationException()
    }

    private suspend fun fetchTextWithRetry(
        url: String,
        headers: Map<String, String>,
        wifiOnly: () -> Boolean,
    ): String {
        val outcome = downloadSingleToBytes(url, null, headers, wifiOnly, SpeedMeter())
        return when (outcome) {
            is BytesOutcome.Success -> outcome.bytes.toString(Charsets.UTF_8)
            is BytesOutcome.Failed -> throw HlsFatalException(outcome.message)
            BytesOutcome.NetworkLost -> throw HlsNetworkLostException()
        }
    }

    private suspend fun estimatePlaylistSizeBytes(
        playlist: M3u8Playlist.Media,
        headers: Map<String, String>,
    ): Long {
        val rangedLengths = playlist.segments.mapNotNull { it.byteRange?.length }
        if (rangedLengths.isNotEmpty()) {
            val avg = rangedLengths.sum() / rangedLengths.size
            return avg * playlist.segments.size
        }

        val sampleSegments = playlist.segments.take(3)
        val sampledSizes = withContext(ioDispatcher) {
            sampleSegments.mapNotNull { seg ->
                runCatching {
                    val reqBuilder = Request.Builder().url(seg.uri).head()
                    headers.forEach { (k, v) -> reqBuilder.header(k, v) }
                    okHttpClient.newCall(reqBuilder.build()).execute().use { resp ->
                        if (resp.isSuccessful) {
                            resp.header("Content-Length")?.toLongOrNull()?.takeIf { it > 0L }
                        } else {
                            null
                        }
                    }
                }.getOrNull()
            }
        }
        if (sampledSizes.isEmpty()) return -1L
        val averageSegmentSize = sampledSizes.sum() / sampledSizes.size
        return averageSegmentSize * playlist.segments.size
    }

    private fun fetchText(url: String, headers: Map<String, String>): String? {
        return runCatching {
            val requestBuilder = Request.Builder().url(url).get()
            headers.forEach { (k, v) -> requestBuilder.header(k, v) }
            okHttpClient.newCall(requestBuilder.build()).execute().use { resp ->
                if (!resp.isSuccessful) return@use null
                resp.body.string()
            }
        }.getOrNull()
    }

    private fun resolveIv(ivHex: String?, sequenceNumber: Long): ByteArray {
        if (!ivHex.isNullOrBlank()) {
            val clean = ivHex.removePrefix("0x").removePrefix("0X").padStart(32, '0')
            if (clean.length == 32) {
                val out = ByteArray(16)
                for (i in 0 until 16) {
                    out[i] = clean.substring(i * 2, i * 2 + 2).toInt(16).toByte()
                }
                return out
            }
        }
        return ByteBuffer.allocate(16).putLong(0L).putLong(sequenceNumber).array()
    }

    private fun segmentFile(cacheDir: File, index: Int, ext: String): File {
        return File(cacheDir, "seg_${index.toString().padStart(5, '0')}.$ext")
    }

    private fun copyStream(source: File, out: FileOutputStream, buffer: ByteArray) {
        FileInputStream(source).use { input ->
            while (true) {
                val read = input.read(buffer)
                if (read <= 0) break
                out.write(buffer, 0, read)
            }
        }
    }

    private fun parseHeaders(json: String): Map<String, String> {
        if (json.isBlank() || json == "{}") return emptyMap()
        return runCatching { Json.decodeFromString<Map<String, String>>(json) }.getOrDefault(emptyMap())
    }

    private class HlsFatalException(message: String) : Exception(message)
    private class HlsNetworkLostException : Exception()

    private sealed interface BytesOutcome {
        data class Success(val bytes: ByteArray) : BytesOutcome
        data class Failed(val message: String) : BytesOutcome
        data object NetworkLost : BytesOutcome
    }

    private sealed interface SegmentResult {
        data class Success(val bytesWritten: Long) : SegmentResult
        data class Failed(val message: String) : SegmentResult
        data object NetworkLost : SegmentResult
    }

    private companion object {
        const val MAX_HLS_CONNECTIONS = 8
        const val COPY_BUFFER_SIZE = 64 * 1024
        val RETRY_DELAYS_MS = longArrayOf(2_000L, 4_000L, 8_000L, 16_000L, 30_000L)
    }
}
