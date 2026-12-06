package com.mizan.bulldm.engine.ftp

import android.content.Context
import com.mizan.bulldm.R
import com.mizan.bulldm.core.network.ProbeOutcome
import com.mizan.bulldm.core.network.ProbeResult
import com.mizan.bulldm.core.storage.CategoryResolver
import com.mizan.bulldm.di.IoDispatcher
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.TimeoutCancellationException
import kotlinx.coroutines.awaitCancellation
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import kotlinx.coroutines.withTimeout
import org.apache.commons.net.ftp.FTPClient
import org.apache.commons.net.ftp.FTPReply
import java.io.IOException
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class FtpProbe @Inject constructor(
    @param:ApplicationContext private val context: Context,
    private val ftpConnector: FtpConnector,
    @param:IoDispatcher private val ioDispatcher: CoroutineDispatcher,
) {
    suspend fun probe(
        rawUrl: String,
        username: String? = null,
        password: String? = null,
    ): ProbeOutcome = withContext(ioDispatcher) {
        val parsed = FtpUrlParser.parse(rawUrl, username, password)
            ?: return@withContext ProbeOutcome.Failure(context.getString(R.string.error_invalid_url))

        try {
            withTimeout(25_000L) {
                executeProbe(parsed)
            }
        } catch (_: TimeoutCancellationException) {
            ProbeOutcome.Failure(context.getString(R.string.error_server_no_response))
        } catch (e: CancellationException) {
            throw e
        } catch (_: FtpFatalException.AuthFailed) {
            ProbeOutcome.Failure(context.getString(R.string.error_ftp_auth))
        } catch (_: FtpFatalException.FileNotFound) {
            ProbeOutcome.Failure(context.getString(R.string.error_not_found))
        } catch (_: FtpFatalException.UntrustedCertificate) {
            ProbeOutcome.Failure(context.getString(R.string.error_ftp_untrusted_cert))
        } catch (_: IOException) {
            ProbeOutcome.Failure(context.getString(R.string.error_server_no_response))
        }
    }

    private suspend fun executeProbe(parsed: ParsedFtpUrl): ProbeOutcome = coroutineScope {
        var activeClient: FTPClient? = null
        val cancelWatcher = launch {
            try {
                awaitCancellation()
            } finally {
                ftpConnector.disconnectQuietly(activeClient)
            }
        }
        try {
            val client = ftpConnector.connectAndLogin(parsed)
            activeClient = client

            val sizeReply = client.sendCommand("SIZE", parsed.remotePath)
            val totalBytes = if (FTPReply.isPositiveCompletion(sizeReply)) {
                client.replyString
                    ?.substringAfter(' ')
                    ?.trim()
                    ?.toLongOrNull()
                    ?: -1L
            } else {
                if (sizeReply == 550) {
                    // Check if MLST/LIST sees it or if 550 means missing file
                    val list = client.listFiles(parsed.remotePath)
                    if (list.isEmpty()) {
                        throw FtpFatalException.FileNotFound()
                    }
                    list.firstOrNull()?.size ?: -1L
                } else {
                    -1L
                }
            }

            val mdtm = runCatching { client.getModificationTime(parsed.remotePath) }.getOrNull()
            val restReply = runCatching { client.rest("0") }.getOrDefault(-1)
            val supportsRanges = FTPReply.isPositiveIntermediate(restReply) ||
                FTPReply.isPositiveCompletion(restReply)

            runCatching { client.logout() }
            ProbeOutcome.Success(
                ProbeResult(
                    finalUrl = parsed.sanitizedUrl,
                    totalBytes = totalBytes,
                    supportsRanges = supportsRanges,
                    etag = null,
                    lastModified = mdtm,
                    mimeType = null,
                    suggestedFileName = parsed.fileName,
                    category = CategoryResolver.resolve(parsed.fileName, null),
                ),
            )
        } finally {
            cancelWatcher.cancel()
            ftpConnector.disconnectQuietly(activeClient)
        }
    }
}
