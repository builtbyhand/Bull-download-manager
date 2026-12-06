package com.mizan.bulldm.engine.ftp

import android.content.Context
import com.mizan.bulldm.R
import com.mizan.bulldm.core.model.ChecksumResult
import com.mizan.bulldm.core.model.ChecksumType
import com.mizan.bulldm.core.model.DownloadStatus
import com.mizan.bulldm.core.model.DownloadTask
import com.mizan.bulldm.core.network.ConnectivityObserver
import com.mizan.bulldm.core.storage.DestinationWriter
import com.mizan.bulldm.core.storage.SafAccessException
import com.mizan.bulldm.core.storage.StorageManager
import com.mizan.bulldm.core.util.Hashing
import com.mizan.bulldm.data.DownloadRepository
import com.mizan.bulldm.di.IoDispatcher
import com.mizan.bulldm.engine.SpeedLimiter
import com.mizan.bulldm.engine.SpeedMeter
import com.mizan.bulldm.engine.http.DownloadOutcome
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
import org.apache.commons.net.ftp.FTPClient
import java.io.IOException
import java.io.InputStream
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class FtpDownloader @Inject constructor(
    @param:ApplicationContext private val context: Context,
    private val ftpConnector: FtpConnector,
    private val repository: DownloadRepository,
    private val storageManager: StorageManager,
    private val destinationWriter: DestinationWriter,
    private val connectivityObserver: ConnectivityObserver,
    private val speedLimiter: SpeedLimiter,
    private val hashing: Hashing,
    @param:IoDispatcher private val ioDispatcher: CoroutineDispatcher,
) {
    private val retryDelaysMs = longArrayOf(2_000L, 4_000L, 8_000L, 16_000L, 30_000L)

    suspend fun download(
        initialTask: DownloadTask,
        wifiOnly: () -> Boolean,
        speedMeter: SpeedMeter,
        onProgress: (downloadedBytes: Long, totalBytes: Long, segmentFractions: List<Float>) -> Unit,
        onTransferringChanged: (Boolean) -> Unit,
    ): DownloadOutcome = withContext(ioDispatcher) {
        var task = initialTask
        val parsed = FtpUrlParser.parse(
            rawUrl = task.url,
            overrideUsername = task.ftpUsername,
            overridePassword = task.ftpPassword,
        ) ?: return@withContext DownloadOutcome.Failed(context.getString(R.string.error_invalid_url))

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

        val destUri = task.destinationUri ?: return@withContext DownloadOutcome.Failed(
            context.getString(R.string.error_unexpected),
        )
        var writtenBytes = if (task.supportsRanges) task.downloadedBytes.coerceAtLeast(0L) else 0L
        var attempt = 0

        while (true) {
            currentCoroutineContext().ensureActive()
            if (!connectivityObserver.isNetworkAvailable(wifiOnly())) {
                return@withContext DownloadOutcome.NetworkLost
            }

            if (task.totalBytes > 0L && writtenBytes >= task.totalBytes) {
                break
            }

            val bytesAtAttemptStart = writtenBytes
            var activeClient: FTPClient? = null
            var activeStream: InputStream? = null
            try {
                coroutineScope {
                    val cancelWatcher = launch {
                        try {
                            awaitCancellation()
                        } finally {
                            runCatching { activeStream?.close() }
                            ftpConnector.disconnectQuietly(activeClient)
                        }
                    }
                    try {
                        val client = ftpConnector.connectAndLogin(parsed)
                        activeClient = client

                        if (writtenBytes > 0L && task.supportsRanges) {
                            client.restartOffset = writtenBytes
                        } else if (!task.supportsRanges) {
                            writtenBytes = 0L
                        }

                        val stream = client.retrieveFileStream(parsed.remotePath)
                        if (stream == null) {
                            if (client.replyCode == 550) {
                                throw FtpFatalException.FileNotFound()
                            }
                            if (client.replyCode == 530) {
                                throw FtpFatalException.AuthFailed()
                            }
                            throw IOException("FTP retrieve failed: ${client.replyCode}")
                        }
                        activeStream = stream

                        val buffer = ByteArray(64 * 1024)
                        onTransferringChanged(true)
                        try {
                            destinationWriter.open(task.destinationType, destUri).use { handle ->
                                var lastDbFlushAt = System.currentTimeMillis()
                                while (true) {
                                    currentCoroutineContext().ensureActive()
                                    val read = stream.read(buffer)
                                    if (read == -1) break
                                    if (read > 0) {
                                        destinationWriter.writeAt(handle, writtenBytes, buffer, read)
                                        writtenBytes += read
                                        speedMeter.recordBytes(read.toLong())
                                        val fraction = if (task.totalBytes > 0L) {
                                            (writtenBytes.toFloat() / task.totalBytes.toFloat()).coerceIn(0f, 1f)
                                        } else {
                                            0f
                                        }
                                        onProgress(writtenBytes, task.totalBytes, listOf(fraction))
                                        speedLimiter.acquire(read)

                                        val now = System.currentTimeMillis()
                                        if (now - lastDbFlushAt >= 1_000L) {
                                            lastDbFlushAt = now
                                            repository.updateProgress(task.id, writtenBytes)
                                        }
                                    }
                                }
                            }
                        } finally {
                            onTransferringChanged(false)
                            withContext(NonCancellable) {
                                repository.updateProgress(task.id, writtenBytes)
                            }
                        }

                        runCatching { stream.close() }
                        if (!client.completePendingCommand()) {
                            if (client.replyCode == 550) {
                                throw FtpFatalException.FileNotFound()
                            }
                            throw IOException("FTP transfer incomplete: ${client.replyCode}")
                        }
                        runCatching { client.logout() }
                    } finally {
                        cancelWatcher.cancel()
                        runCatching { activeStream?.close() }
                        ftpConnector.disconnectQuietly(activeClient)
                    }
                }

                if (task.totalBytes > 0L && writtenBytes < task.totalBytes) {
                    if (!connectivityObserver.isNetworkAvailable(wifiOnly())) {
                        if (connectivityObserver.awaitNetworkAvailable(wifiOnly())) {
                            if (writtenBytes > bytesAtAttemptStart) attempt = 0
                            continue
                        }
                        return@withContext DownloadOutcome.NetworkLost
                    }
                    if (writtenBytes > bytesAtAttemptStart) attempt = 0
                    attempt++
                    if (attempt > retryDelaysMs.size) {
                        return@withContext DownloadOutcome.Failed(
                            context.getString(R.string.error_server_no_response),
                        )
                    }
                    delay(retryDelaysMs[attempt - 1])
                    continue
                }
                break
            } catch (e: CancellationException) {
                throw e
            } catch (e: SafAccessException) {
                return@withContext DownloadOutcome.Failed(
                    e.message ?: storageManager.safInaccessibleMessage(),
                )
            } catch (_: FtpFatalException.AuthFailed) {
                return@withContext DownloadOutcome.Failed(context.getString(R.string.error_ftp_auth))
            } catch (_: FtpFatalException.FileNotFound) {
                return@withContext DownloadOutcome.Failed(context.getString(R.string.error_not_found))
            } catch (_: FtpFatalException.UntrustedCertificate) {
                return@withContext DownloadOutcome.Failed(
                    context.getString(R.string.error_ftp_untrusted_cert),
                )
            } catch (_: IOException) {
                withContext(NonCancellable) {
                    repository.updateProgress(task.id, writtenBytes)
                }
                if (!connectivityObserver.isNetworkAvailable(wifiOnly())) {
                    if (connectivityObserver.awaitNetworkAvailable(wifiOnly())) {
                        if (writtenBytes > bytesAtAttemptStart) attempt = 0
                        continue
                    }
                    return@withContext DownloadOutcome.NetworkLost
                }
                if (writtenBytes > bytesAtAttemptStart) attempt = 0
                attempt++
                if (attempt > retryDelaysMs.size) {
                    return@withContext DownloadOutcome.Failed(
                        context.getString(R.string.error_server_no_response),
                    )
                }
                delay(retryDelaysMs[attempt - 1])
            }
        }

        if (task.totalBytes > 0L && writtenBytes != task.totalBytes) {
            return@withContext DownloadOutcome.Failed(context.getString(R.string.error_unexpected))
        }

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
        val finalTotal = if (task.totalBytes > 0L) task.totalBytes else writtenBytes
        DownloadOutcome.Completed(finalTotal)
    }
}
