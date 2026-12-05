package com.mizan.bulldm.engine.torrent

import android.content.Context
import android.net.Uri
import android.webkit.MimeTypeMap
import com.mizan.bulldm.R
import com.mizan.bulldm.core.datastore.SettingsRepository
import com.mizan.bulldm.core.model.DownloadStatus
import com.mizan.bulldm.core.model.DownloadTask
import com.mizan.bulldm.core.model.TorrentFileProgress
import com.mizan.bulldm.core.storage.DestinationWriter
import com.mizan.bulldm.core.storage.FileNameResolver
import com.mizan.bulldm.core.storage.SafAccessException
import com.mizan.bulldm.core.storage.StorageManager
import com.mizan.bulldm.data.DownloadRepository
import com.mizan.bulldm.engine.http.DownloadOutcome
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.NonCancellable
import kotlinx.coroutines.awaitCancellation
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.delay
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import kotlinx.coroutines.withTimeoutOrNull
import kotlinx.serialization.Serializable
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json
import okhttp3.OkHttpClient
import okhttp3.Request
import org.libtorrent4j.AddTorrentParams
import org.libtorrent4j.AlertListener
import org.libtorrent4j.Priority
import org.libtorrent4j.Sha1Hash
import org.libtorrent4j.TorrentFlags
import org.libtorrent4j.TorrentHandle
import org.libtorrent4j.TorrentInfo
import org.libtorrent4j.alerts.Alert
import org.libtorrent4j.alerts.AlertType
import org.libtorrent4j.alerts.SaveResumeDataAlert
import org.libtorrent4j.alerts.TorrentErrorAlert
import java.io.File
import java.io.FileInputStream
import java.net.URLDecoder
import javax.inject.Inject
import javax.inject.Singleton
import kotlin.coroutines.coroutineContext

@Serializable
data class TorrentFileEntry(
    val index: Int,
    val path: String,
    val size: Long,
)

data class ParsedTorrentInfo(
    val name: String,
    val infoHash: String,
    val totalSize: Long,
    val files: List<TorrentFileEntry>,
    val torrentBytes: ByteArray,
)

data class MagnetBasicInfo(
    val infoHash: String,
    val displayName: String?,
)

@Singleton
class TorrentEngine @Inject constructor(
    @param:ApplicationContext private val context: Context,
    private val sessionHolder: TorrentSessionHolder,
    private val repository: DownloadRepository,
    private val settingsRepository: SettingsRepository,
    private val storageManager: StorageManager,
    private val destinationWriter: DestinationWriter,
    private val okHttpClient: OkHttpClient,
) {
    fun parseTorrentBytes(bytes: ByteArray): ParsedTorrentInfo? {
        return runCatching {
            val ti = TorrentInfo.bdecode(bytes)
            val storage = ti.files()
            val count = storage.numFiles()
            val files = ArrayList<TorrentFileEntry>(count)
            for (i in 0 until count) {
                files.add(
                    TorrentFileEntry(
                        index = i,
                        path = storage.filePath(i),
                        size = storage.fileSize(i),
                    ),
                )
            }
            ParsedTorrentInfo(
                name = ti.name(),
                infoHash = ti.infoHash().toHex().lowercase(),
                totalSize = ti.totalSize(),
                files = files,
                torrentBytes = bytes,
            )
        }.getOrNull()
    }

    suspend fun parseTorrentUri(uriString: String): ParsedTorrentInfo? {
        val bytes = readBytesFromUri(uriString) ?: return null
        return parseTorrentBytes(bytes)
    }

    fun parseMagnetBasic(magnetUri: String): MagnetBasicInfo? {
        if (!magnetUri.startsWith("magnet:", ignoreCase = true)) return null
        val query = magnetUri.substringAfter('?', "")
        if (query.isEmpty()) return null
        var infoHash: String? = null
        var displayName: String? = null
        for (part in query.split('&')) {
            val eq = part.indexOf('=')
            if (eq <= 0) continue
            val key = part.substring(0, eq).lowercase()
            val value = part.substring(eq + 1)
            when (key) {
                "xt" -> {
                    val prefix = "urn:btih:"
                    if (value.startsWith(prefix, ignoreCase = true)) {
                        infoHash = value.substring(prefix.length).lowercase()
                    }
                }
                "dn" -> {
                    displayName = runCatching { URLDecoder.decode(value, "UTF-8") }.getOrNull()
                }
            }
        }
        val hash = infoHash?.takeIf { it.isNotBlank() } ?: return null
        return MagnetBasicInfo(infoHash = hash, displayName = displayName)
    }

    suspend fun download(
        task: DownloadTask,
        onProgress: (
            downloadedBytes: Long,
            totalBytes: Long,
            speedBytesPerSec: Long,
            peers: Int,
            seeds: Int,
            files: List<TorrentFileProgress>,
        ) -> Unit,
    ): DownloadOutcome {
        val settings = settingsRepository.getSettings()
        val session = sessionHolder.acquireSession(
            downloadLimitBytesPerSec = settings.speedLimitBytesPerSec,
            uploadLimitBytesPerSec = settings.torrentUploadLimitBytesPerSec,
        )

        var handle: TorrentHandle? = null
        var listener: AlertListener? = null
        var resumeDeferred: CompletableDeferred<ByteArray?>? = null
        var activeInfoHash = task.infoHash?.takeIf { it.isNotBlank() }
            ?: parseMagnetBasic(task.url)?.infoHash
            ?: task.id

        try {
            val stagingDir = storageManager.torrentStagingDir(activeInfoHash)
            val resumeBytes = repository.getTorrentResumeData(task.id)

            var errorFromAlert: String? = null

            val alertListener = object : AlertListener {
                override fun types(): IntArray = intArrayOf(
                    AlertType.SAVE_RESUME_DATA.swig(),
                    AlertType.TORRENT_ERROR.swig(),
                )

                override fun alert(alert: Alert<*>) {
                    when (alert.type()) {
                        AlertType.SAVE_RESUME_DATA -> {
                            val saveAlert = alert as? SaveResumeDataAlert ?: return
                            val currentHandle = handle ?: return
                            if (saveAlert.handle().infoHash() == currentHandle.infoHash()) {
                                val data = runCatching {
                                    AddTorrentParams.writeResumeDataBuf(saveAlert.params())
                                }.getOrNull()
                                resumeDeferred?.complete(data)
                            }
                        }
                        AlertType.TORRENT_ERROR -> {
                            val errAlert = alert as? TorrentErrorAlert ?: return
                            val currentHandle = handle ?: return
                            if (errAlert.handle().infoHash() == currentHandle.infoHash()) {
                                errorFromAlert = errAlert.error().message
                            }
                        }
                        else -> Unit
                    }
                }
            }
            listener = alertListener
            session.addListener(alertListener)

            val torrentInfoFromUrl: TorrentInfo? = if (task.url.startsWith("magnet:", ignoreCase = true)) {
                null
            } else {
                val bytes = readBytesFromUri(task.url)
                    ?: return DownloadOutcome.Failed(context.getString(R.string.error_torrent_invalid_file))
                runCatching { TorrentInfo.bdecode(bytes) }.getOrNull()
                    ?: return DownloadOutcome.Failed(context.getString(R.string.error_torrent_invalid_file))
            }

            if (torrentInfoFromUrl != null) {
                activeInfoHash = torrentInfoFromUrl.infoHash().toHex().lowercase()
                val tiStagingDir = storageManager.torrentStagingDir(activeInfoHash)
                val resumeFile = if (resumeBytes != null) {
                    File(tiStagingDir, ".resume.dat").apply { writeBytes(resumeBytes) }
                } else {
                    null
                }
                session.download(
                    torrentInfoFromUrl,
                    tiStagingDir,
                    resumeFile,
                    null,
                    null,
                    TorrentFlags.AUTO_MANAGED,
                )
                handle = session.find(torrentInfoFromUrl.infoHash())
            } else {
                repository.updateStatus(
                    task.id,
                    DownloadStatus.CONNECTING,
                    context.getString(R.string.torrent_fetching_info),
                )
                session.download(task.url, stagingDir, TorrentFlags.AUTO_MANAGED)
                handle = runCatching {
                    session.find(Sha1Hash.parseHex(activeInfoHash))
                }.getOrNull()
            }

            val torrentHandle = handle ?: return DownloadOutcome.Failed(
                context.getString(R.string.error_unexpected),
            )

            // Wait for metadata if magnet link
            if (torrentHandle.torrentFile() == null) {
                val metadataStart = System.currentTimeMillis()
                while (coroutineContext.isActive && torrentHandle.torrentFile() == null) {
                    if (errorFromAlert != null) {
                        return DownloadOutcome.Failed(errorFromAlert)
                    }
                    if (System.currentTimeMillis() - metadataStart >= METADATA_TIMEOUT_MS) {
                        return DownloadOutcome.Failed(
                            context.getString(R.string.error_torrent_metadata_timeout),
                        )
                    }
                    delay(POLL_INTERVAL_MS)
                }
            }

            val ti = torrentHandle.torrentFile()
                ?: return DownloadOutcome.Failed(context.getString(R.string.error_torrent_metadata_timeout))
            activeInfoHash = ti.infoHash().toHex().lowercase()

            val storage = ti.files()
            val numFiles = storage.numFiles()
            val selectedIndices = parseSelectedIndices(task.selectedFilesJson, numFiles)
            val priorities = Array(numFiles) { index ->
                if (index in selectedIndices) Priority.DEFAULT else Priority.IGNORE
            }
            torrentHandle.prioritizeFiles(priorities)

            var wantedTotal = 0L
            for (i in 0 until numFiles) {
                if (i in selectedIndices) {
                    wantedTotal += storage.fileSize(i)
                }
            }

            // Space check requires twice the wanted size (staging + final output)
            val requiredSpace = (wantedTotal * 2L).coerceAtLeast(0L)
            if (!storageManager.hasEnoughSpace(requiredSpace, task.destinationType, task.treeUri)) {
                return DownloadOutcome.Failed(storageManager.insufficientSpaceMessage())
            }

            val resolvedName = ti.name().takeIf { it.isNotBlank() } ?: task.fileName
            repository.update(
                task.copy(
                    fileName = FileNameResolver.sanitize(resolvedName),
                    infoHash = activeInfoHash,
                    totalBytes = wantedTotal,
                    status = DownloadStatus.DOWNLOADING,
                    errorMessage = null,
                    selectedFilesJson = Json.encodeToString(selectedIndices.toList()),
                ),
            )

            var lastResumeSaveMs = System.currentTimeMillis()
            var lastDbSaveMs = 0L

            while (coroutineContext.isActive) {
                if (errorFromAlert != null) {
                    return DownloadOutcome.Failed(errorFromAlert)
                }

                val status = torrentHandle.status()
                val wantedDone = status.totalWantedDone()
                val wantedNow = status.totalWanted().takeIf { it > 0L } ?: wantedTotal
                val speed = status.downloadPayloadRate().toLong().coerceAtLeast(0L)
                val peers = status.numPeers()
                val seeds = status.numSeeds()
                val fileDoneArray = torrentHandle.fileProgress()

                val fileList = ArrayList<TorrentFileProgress>(selectedIndices.size)
                for (i in 0 until numFiles) {
                    if (i in selectedIndices) {
                        val size = storage.fileSize(i)
                        val done = if (i < fileDoneArray.size) fileDoneArray[i].coerceAtMost(size) else 0L
                        fileList.add(
                            TorrentFileProgress(
                                index = i,
                                path = storage.filePath(i),
                                size = size,
                                downloadedBytes = done,
                                selected = true,
                            ),
                        )
                    }
                }

                onProgress(wantedDone, wantedNow, speed, peers, seeds, fileList)

                val now = System.currentTimeMillis()
                if (now - lastDbSaveMs >= 1_000L) {
                    repository.updateProgress(task.id, wantedDone)
                    lastDbSaveMs = now
                }

                if (now - lastResumeSaveMs >= RESUME_SAVE_INTERVAL_MS) {
                    saveResumeDataNow(torrentHandle) { deferred ->
                        resumeDeferred = deferred
                    }?.let { bytes ->
                        repository.saveTorrentResumeData(task.id, bytes)
                    }
                    lastResumeSaveMs = now
                }

                if (status.isFinished || (wantedNow > 0L && wantedDone >= wantedNow)) {
                    break
                }

                delay(POLL_INTERVAL_MS)
            }

            if (!coroutineContext.isActive) {
                throw CancellationException()
            }

            // No seeding after completion: remove from session immediately before copying out
            session.remove(torrentHandle)
            handle = null

            repository.updateStatus(task.id, DownloadStatus.PROCESSING)

            val torrentRootName = FileNameResolver.sanitize(ti.name().ifBlank { task.fileName })
            var primaryUri: String? = null

            for (i in 0 until numFiles) {
                if (i !in selectedIndices) continue
                val relPath = storage.filePath(i)
                val sourceFile = File(stagingDir, relPath)
                if (!sourceFile.exists() || !sourceFile.isFile) continue

                val pathParts = relPath.replace('\\', '/').split('/').filter { it.isNotBlank() }
                val fileName = FileNameResolver.sanitize(pathParts.lastOrNull() ?: "file_$i")
                val nestedSubfolders = if (pathParts.size > 1) pathParts.dropLast(1) else emptyList()
                val subfolders = listOf(torrentRootName) + nestedSubfolders

                val ext = fileName.substringAfterLast('.', "").lowercase()
                val mimeType = MimeTypeMap.getSingleton().getMimeTypeFromExtension(ext)
                val prepared = storageManager.prepareDestinationInSubfolder(
                    subfolderSegments = subfolders,
                    fileName = fileName,
                    mimeType = mimeType,
                    destinationType = task.destinationType,
                    treeUri = task.treeUri,
                )

                copyFileThroughDestinationWriter(sourceFile, prepared.destinationType, prepared.destinationUri)
                storageManager.markCompleted(prepared.destinationType, prepared.destinationUri, mimeType)

                if (primaryUri == null) {
                    primaryUri = prepared.destinationUri
                }
            }

            if (primaryUri != null) {
                val latest = repository.getById(task.id) ?: task
                repository.update(
                    latest.copy(
                        destinationUri = primaryUri,
                        downloadedBytes = wantedTotal,
                        totalBytes = wantedTotal,
                    ),
                )
            }

            storageManager.deleteTorrentStagingDir(activeInfoHash)
            storageManager.deletePrivateTorrentFile(activeInfoHash)
            repository.deleteTorrentResumeData(task.id)
            return DownloadOutcome.Completed(wantedTotal)
        } catch (e: SafAccessException) {
            return DownloadOutcome.Failed(e.message ?: storageManager.safInaccessibleMessage())
        } catch (e: CancellationException) {
            withContext(NonCancellable) {
                handle?.let { currentHandle ->
                    runCatching {
                        val saved = saveResumeDataNow(currentHandle) { d ->
                            resumeDeferred = d
                        }
                        if (saved != null) {
                            repository.saveTorrentResumeData(task.id, saved)
                        }
                    }
                }
            }
            throw e
        } finally {
            handle?.let { currentHandle ->
                runCatching {
                    if (currentHandle.isValid) {
                        session.remove(currentHandle)
                    }
                }
            }
            listener?.let { runCatching { session.removeListener(it) } }
            withContext(NonCancellable) {
                sessionHolder.releaseSession()
            }
        }
    }

    private suspend fun saveResumeDataNow(
        handle: TorrentHandle,
        setDeferred: (CompletableDeferred<ByteArray?>) -> Unit,
    ): ByteArray? {
        if (!handle.isValid || handle.torrentFile() == null) return null
        val deferred = CompletableDeferred<ByteArray?>()
        setDeferred(deferred)
        handle.saveResumeData()
        return withTimeoutOrNull(1_500L) {
            deferred.await()
        }
    }

    private fun copyFileThroughDestinationWriter(
        sourceFile: File,
        destinationType: com.mizan.bulldm.core.model.DestinationType,
        destinationUri: String,
    ) {
        val buffer = ByteArray(COPY_BUFFER_SIZE)
        var position = 0L
        destinationWriter.open(destinationType, destinationUri).use { handle ->
            FileInputStream(sourceFile).use { input ->
                while (true) {
                    val read = input.read(buffer)
                    if (read <= 0) break
                    destinationWriter.writeAt(handle, position, buffer, read)
                    position += read
                }
            }
        }
    }

    private fun parseSelectedIndices(json: String?, numFiles: Int): Set<Int> {
        if (!json.isNullOrBlank()) {
            val parsed = runCatching { Json.decodeFromString<List<Int>>(json) }.getOrNull()
            if (!parsed.isNullOrEmpty()) {
                return parsed.filter { it in 0 until numFiles }.toSet()
            }
        }
        return (0 until numFiles).toSet()
    }

    private suspend fun readBytesFromUri(uriString: String): ByteArray? {
        if (uriString.startsWith("http://", ignoreCase = true) ||
            uriString.startsWith("https://", ignoreCase = true)
        ) {
            return withTimeoutOrNull(HTTP_TORRENT_TIMEOUT_MS) {
                runCatching {
                    val request = Request.Builder().url(uriString).build()
                    val call = okHttpClient.newCall(request)
                    coroutineScope {
                        val cancelWatcher = launch {
                            try {
                                awaitCancellation()
                            } finally {
                                call.cancel()
                            }
                        }
                        try {
                            call.execute().use { response ->
                                if (!response.isSuccessful) return@use null
                                response.body.bytes()
                            }
                        } finally {
                            cancelWatcher.cancel()
                        }
                    }
                }.getOrNull()
            }
        }
        return runCatching {
            val directFile = File(uriString)
            if (directFile.isAbsolute && directFile.exists() && directFile.isFile) {
                return@runCatching directFile.readBytes()
            }
            val uri = Uri.parse(uriString)
            if (uri.scheme == "file") {
                File(uri.path ?: return null).readBytes()
            } else {
                context.contentResolver.openInputStream(uri)?.use { it.readBytes() }
            }
        }.getOrNull()
    }

    private companion object {
        const val POLL_INTERVAL_MS = 500L
        const val RESUME_SAVE_INTERVAL_MS = 60_000L
        const val METADATA_TIMEOUT_MS = 180_000L
        const val HTTP_TORRENT_TIMEOUT_MS = 30_000L
        const val COPY_BUFFER_SIZE = 64 * 1024
    }
}
