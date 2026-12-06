package com.mizan.bulldm.core.storage

import android.app.DownloadManager
import android.content.ActivityNotFoundException
import android.content.ContentUris
import android.content.ContentValues
import android.content.Context
import android.content.Intent
import android.media.MediaScannerConnection
import android.net.Uri
import android.os.Build
import android.os.Environment
import android.os.StatFs
import android.provider.DocumentsContract
import android.provider.MediaStore
import android.system.Os
import androidx.core.content.FileProvider
import com.mizan.bulldm.R
import com.mizan.bulldm.core.model.DestinationType
import com.mizan.bulldm.core.model.DownloadTask
import dagger.hilt.android.qualifiers.ApplicationContext
import java.io.File
import java.io.FileOutputStream
import java.io.IOException
import java.io.RandomAccessFile
import java.nio.channels.FileChannel
import javax.inject.Inject
import javax.inject.Singleton

class SafAccessException(message: String) : IOException(message)

data class PreparedDestination(
    val destinationType: DestinationType,
    val destinationUri: String,
    val resolvedFileName: String,
)

class DestinationHandle(
    val channel: FileChannel,
    private val closeAction: () -> Unit,
) : AutoCloseable {
    override fun close() {
        runCatching { channel.force(false) }
        runCatching { channel.close() }
        closeAction()
    }
}

@Singleton
class StorageManager @Inject constructor(
    @param:ApplicationContext private val context: Context,
) {
    companion object {
        const val PUBLIC_RELATIVE_PATH = "Download/Bull DM/"
        const val MIN_FREE_SPACE_BYTES = 50L * 1024L * 1024L
        private const val EXTERNAL_STORAGE_DOCUMENTS_AUTHORITY = "com.android.externalstorage.documents"
        private const val PUBLIC_DOWNLOAD_DOC_ID = "primary:Download/Bull DM"
        private const val DIRECTORY_MIME_TYPE = "vnd.android.document/directory"
    }

    fun defaultDestinationType(): DestinationType {
        return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            DestinationType.MEDIASTORE
        } else {
            DestinationType.LEGACY_FILE
        }
    }

    fun safInaccessibleMessage(): String = context.getString(R.string.error_saf_inaccessible)

    fun isTreeAccessible(treeUri: String?): Boolean {
        if (treeUri.isNullOrBlank()) return false
        val target = Uri.parse(treeUri)
        val hasPerm = context.contentResolver.persistedUriPermissions.any { perm ->
            perm.uri == target && perm.isReadPermission && perm.isWritePermission
        }
        if (!hasPerm) return false
        return runCatching {
            val docId = DocumentsContract.getTreeDocumentId(target)
            val docUri = DocumentsContract.buildDocumentUriUsingTree(target, docId)
            context.contentResolver.query(
                docUri,
                arrayOf(DocumentsContract.Document.COLUMN_DOCUMENT_ID),
                null,
                null,
                null,
            )?.use { it.moveToFirst() } ?: false
        }.getOrDefault(false)
    }

    fun getTreeDisplayName(treeUri: String?): String? {
        if (treeUri.isNullOrBlank()) return null
        return runCatching {
            val parsed = Uri.parse(treeUri)
            val docId = DocumentsContract.getTreeDocumentId(parsed)
            val docUri = DocumentsContract.buildDocumentUriUsingTree(parsed, docId)
            context.contentResolver.query(
                docUri,
                arrayOf(DocumentsContract.Document.COLUMN_DISPLAY_NAME),
                null,
                null,
                null,
            )?.use { cursor ->
                if (cursor.moveToFirst()) {
                    val idx = cursor.getColumnIndex(DocumentsContract.Document.COLUMN_DISPLAY_NAME)
                    if (idx >= 0) cursor.getString(idx) else null
                } else {
                    null
                }
            }
        }.getOrNull()
    }

    fun hasEnoughSpace(
        requiredBytes: Long,
        destinationType: DestinationType = defaultDestinationType(),
        treeUri: String? = null,
    ): Boolean {
        if (requiredBytes <= 0L) return true
        if (destinationType == DestinationType.SAF_TREE && !treeUri.isNullOrBlank()) {
            val safFree = runCatching {
                val parsed = Uri.parse(treeUri)
                val docId = DocumentsContract.getTreeDocumentId(parsed)
                val docUri = DocumentsContract.buildDocumentUriUsingTree(parsed, docId)
                context.contentResolver.openFileDescriptor(docUri, "r")?.use { pfd ->
                    val stat = Os.fstatvfs(pfd.fileDescriptor)
                    stat.f_bavail * stat.f_bsize
                }
            }.getOrNull()
            if (safFree != null && safFree > 0L) {
                return requiredBytes <= (safFree - MIN_FREE_SPACE_BYTES)
            }
        }

        val statPath = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            Environment.getExternalStorageDirectory().path
        } else {
            val dir = legacyFolder()
            if (dir.exists()) dir.path else Environment.getExternalStorageDirectory().path
        }
        val stat = StatFs(statPath)
        val freeBytes = stat.availableBytes
        return requiredBytes <= (freeBytes - MIN_FREE_SPACE_BYTES)
    }

    fun insufficientSpaceMessage(): String = context.getString(R.string.error_not_enough_space)

    fun listExistingFileNames(
        destinationType: DestinationType = defaultDestinationType(),
        treeUri: String? = null,
    ): Set<String> {
        val names = mutableSetOf<String>()
        if (destinationType == DestinationType.SAF_TREE && !treeUri.isNullOrBlank()) {
            runCatching {
                val parsed = Uri.parse(treeUri)
                val docId = DocumentsContract.getTreeDocumentId(parsed)
                val childrenUri = DocumentsContract.buildChildDocumentsUriUsingTree(parsed, docId)
                context.contentResolver.query(
                    childrenUri,
                    arrayOf(DocumentsContract.Document.COLUMN_DISPLAY_NAME),
                    null,
                    null,
                    null,
                )?.use { cursor ->
                    val idx = cursor.getColumnIndex(DocumentsContract.Document.COLUMN_DISPLAY_NAME)
                    if (idx >= 0) {
                        while (cursor.moveToNext()) {
                            cursor.getString(idx)?.let(names::add)
                        }
                    }
                }
            }
            return names
        }

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            val projection = arrayOf(MediaStore.Downloads.DISPLAY_NAME)
            val selection = "${MediaStore.Downloads.RELATIVE_PATH} = ?"
            val args = arrayOf(PUBLIC_RELATIVE_PATH)
            context.contentResolver.query(
                MediaStore.Downloads.EXTERNAL_CONTENT_URI,
                projection,
                selection,
                args,
                null,
            )?.use { cursor ->
                val idx = cursor.getColumnIndex(MediaStore.Downloads.DISPLAY_NAME)
                if (idx >= 0) {
                    while (cursor.moveToNext()) {
                        cursor.getString(idx)?.let(names::add)
                    }
                }
            }
        } else {
            legacyFolder().listFiles()?.forEach { file ->
                if (file.isFile) names.add(file.name)
            }
        }
        return names
    }

    fun prepareDestination(
        fileName: String,
        mimeType: String?,
        destinationType: DestinationType = defaultDestinationType(),
        treeUri: String? = null,
    ): PreparedDestination {
        return when (destinationType) {
            DestinationType.MEDIASTORE -> prepareMediaStore(PUBLIC_RELATIVE_PATH, fileName, mimeType)
            DestinationType.LEGACY_FILE -> prepareLegacyFile(null, fileName)
            DestinationType.SAF_TREE -> prepareSafTree(emptyList(), fileName, mimeType, treeUri)
        }
    }

    fun prepareDestinationInSubfolder(
        subfolderSegments: List<String>,
        fileName: String,
        mimeType: String?,
        destinationType: DestinationType = defaultDestinationType(),
        treeUri: String? = null,
    ): PreparedDestination {
        val cleanSegments = subfolderSegments
            .map { FileNameResolver.sanitize(it).trim() }
            .filter { it.isNotEmpty() && it != "." && it != ".." }
        return when (destinationType) {
            DestinationType.MEDIASTORE -> {
                val relPath = if (cleanSegments.isEmpty()) {
                    PUBLIC_RELATIVE_PATH
                } else {
                    PUBLIC_RELATIVE_PATH + cleanSegments.joinToString("/") + "/"
                }
                prepareMediaStore(relPath, fileName, mimeType)
            }
            DestinationType.LEGACY_FILE -> prepareLegacyFile(cleanSegments, fileName)
            DestinationType.SAF_TREE -> prepareSafTree(cleanSegments, fileName, mimeType, treeUri)
        }
    }

    fun torrentStagingDir(infoHash: String): File {
        val root = File(context.getExternalFilesDir(null), "torrents")
        return File(root, infoHash.lowercase()).apply { mkdirs() }
    }

    fun deleteTorrentStagingDir(infoHash: String?) {
        if (infoHash.isNullOrBlank()) return
        runCatching {
            val dir = File(File(context.getExternalFilesDir(null), "torrents"), infoHash.lowercase())
            if (dir.exists()) {
                dir.deleteRecursively()
            }
        }
    }

    fun savePrivateTorrentFile(infoHash: String, bytes: ByteArray): File {
        val dir = File(context.filesDir, "torrents").apply { mkdirs() }
        return File(dir, "${infoHash.lowercase()}.torrent").apply {
            writeBytes(bytes)
        }
    }

    fun deletePrivateTorrentFile(infoHash: String?) {
        if (infoHash.isNullOrBlank()) return
        runCatching {
            val file = File(File(context.filesDir, "torrents"), "${infoHash.lowercase()}.torrent")
            if (file.exists()) {
                file.delete()
            }
        }
    }

    fun hlsCacheDir(downloadId: String): File {
        val root = File(context.cacheDir, "hls")
        return File(root, downloadId).apply { mkdirs() }
    }

    fun deleteHlsCacheDir(downloadId: String) {
        runCatching {
            val dir = File(File(context.cacheDir, "hls"), downloadId)
            if (dir.exists()) {
                dir.deleteRecursively()
            }
        }
    }

    fun openChannel(destinationType: DestinationType, destinationUri: String): DestinationHandle {
        return when (destinationType) {
            DestinationType.MEDIASTORE -> {
                val uri = Uri.parse(destinationUri)
                val pfd = context.contentResolver.openFileDescriptor(uri, "rw")
                    ?: throw IllegalStateException("Unable to open MediaStore descriptor")
                val fos = FileOutputStream(pfd.fileDescriptor)
                DestinationHandle(fos.channel) {
                    runCatching { fos.close() }
                    runCatching { pfd.close() }
                }
            }
            DestinationType.LEGACY_FILE -> {
                val file = File(destinationUri)
                file.parentFile?.mkdirs()
                val raf = RandomAccessFile(file, "rw")
                DestinationHandle(raf.channel) {
                    runCatching { raf.close() }
                }
            }
            DestinationType.SAF_TREE -> {
                val uri = Uri.parse(destinationUri)
                val pfd = try {
                    context.contentResolver.openFileDescriptor(uri, "rw")
                } catch (_: SecurityException) {
                    throw SafAccessException(safInaccessibleMessage())
                } catch (_: IllegalArgumentException) {
                    throw SafAccessException(safInaccessibleMessage())
                } ?: throw SafAccessException(safInaccessibleMessage())
                val fos = FileOutputStream(pfd.fileDescriptor)
                DestinationHandle(fos.channel) {
                    runCatching { fos.close() }
                    runCatching { pfd.close() }
                }
            }
        }
    }

    fun markCompleted(destinationType: DestinationType, destinationUri: String, mimeType: String?) {
        if (destinationType == DestinationType.MEDIASTORE && Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            val values = ContentValues().apply {
                put(MediaStore.Downloads.IS_PENDING, 0)
            }
            context.contentResolver.update(Uri.parse(destinationUri), values, null, null)
        } else if (destinationType == DestinationType.LEGACY_FILE) {
            MediaScannerConnection.scanFile(
                context,
                arrayOf(destinationUri),
                mimeType?.let { arrayOf(it) },
                null,
            )
        }
    }

    fun deleteOutput(destinationType: DestinationType, destinationUri: String?) {
        if (destinationUri.isNullOrBlank()) return
        when (destinationType) {
            DestinationType.MEDIASTORE -> {
                runCatching {
                    context.contentResolver.delete(Uri.parse(destinationUri), null, null)
                }
            }
            DestinationType.SAF_TREE -> {
                runCatching {
                    DocumentsContract.deleteDocument(context.contentResolver, Uri.parse(destinationUri))
                }
            }
            DestinationType.LEGACY_FILE -> {
                runCatching {
                    File(destinationUri).delete()
                }
            }
        }
    }

    fun getShareableUri(destinationType: DestinationType, destinationUri: String?): Uri? {
        if (destinationUri.isNullOrBlank()) return null
        return when (destinationType) {
            DestinationType.MEDIASTORE, DestinationType.SAF_TREE -> Uri.parse(destinationUri)
            DestinationType.LEGACY_FILE -> {
                val file = File(destinationUri)
                if (!file.exists()) return null
                FileProvider.getUriForFile(context, "${context.packageName}.fileprovider", file)
            }
        }
    }

    fun outputExists(destinationType: DestinationType, destinationUri: String?): Boolean {
        if (destinationUri.isNullOrBlank()) return false
        return when (destinationType) {
            DestinationType.LEGACY_FILE -> File(destinationUri).exists()
            DestinationType.MEDIASTORE -> runCatching {
                context.contentResolver.query(
                    Uri.parse(destinationUri),
                    arrayOf(MediaStore.MediaColumns._ID),
                    null,
                    null,
                    null,
                )?.use { it.moveToFirst() } == true
            }.getOrDefault(false)
            DestinationType.SAF_TREE -> runCatching {
                context.contentResolver.query(
                    Uri.parse(destinationUri),
                    arrayOf(DocumentsContract.Document.COLUMN_DOCUMENT_ID),
                    null,
                    null,
                    null,
                )?.use { it.moveToFirst() } == true
            }.getOrDefault(false)
        }
    }

    fun buildShowInFolderIntents(task: DownloadTask): List<Intent> {
        return when (task.destinationType) {
            DestinationType.MEDIASTORE, DestinationType.LEGACY_FILE -> {
                val folderUri = DocumentsContract.buildDocumentUri(
                    EXTERNAL_STORAGE_DOCUMENTS_AUTHORITY,
                    PUBLIC_DOWNLOAD_DOC_ID,
                )
                listOf(
                    Intent(Intent.ACTION_VIEW).apply {
                        setDataAndType(folderUri, DIRECTORY_MIME_TYPE)
                        addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
                    },
                    Intent(DownloadManager.ACTION_VIEW_DOWNLOADS),
                )
            }
            DestinationType.SAF_TREE -> {
                val rawTreeUri = task.treeUri ?: return emptyList()
                val parsedTree = Uri.parse(rawTreeUri)
                val folderDocId = runCatching {
                    DocumentsContract.getTreeDocumentId(parsedTree)
                }.getOrNull() ?: return emptyList()
                val folderUri = DocumentsContract.buildDocumentUriUsingTree(parsedTree, folderDocId)
                listOf(
                    Intent(Intent.ACTION_VIEW).apply {
                        setDataAndType(folderUri, DIRECTORY_MIME_TYPE)
                        addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
                    },
                )
            }
        }
    }

    fun launchShowInFolder(launchContext: Context, task: DownloadTask, newTask: Boolean = false): Boolean {
        for (intent in buildShowInFolderIntents(task)) {
            if (newTask) {
                intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }
            try {
                launchContext.startActivity(intent)
                return true
            } catch (_: ActivityNotFoundException) {
                // Try fallback intent.
            } catch (_: SecurityException) {
                // Try fallback intent.
            }
        }
        return false
    }

    private fun prepareSafTree(
        subfolderSegments: List<String>,
        fileName: String,
        mimeType: String?,
        treeUri: String?,
    ): PreparedDestination {
        if (!isTreeAccessible(treeUri)) {
            throw SafAccessException(safInaccessibleMessage())
        }
        val parsedTree = Uri.parse(treeUri!!)
        val createdUri = try {
            var parentDocId = DocumentsContract.getTreeDocumentId(parsedTree)
            var parentDocUri = DocumentsContract.buildDocumentUriUsingTree(parsedTree, parentDocId)
            for (segment in subfolderSegments) {
                val existingChildUri = findChildDocument(parsedTree, parentDocId, segment)
                parentDocUri = existingChildUri ?: DocumentsContract.createDocument(
                    context.contentResolver,
                    parentDocUri,
                    DocumentsContract.Document.MIME_TYPE_DIR,
                    segment,
                ) ?: throw SafAccessException(safInaccessibleMessage())
                parentDocId = DocumentsContract.getDocumentId(parentDocUri)
            }
            DocumentsContract.createDocument(
                context.contentResolver,
                parentDocUri,
                mimeType ?: "application/octet-stream",
                fileName,
            )
        } catch (_: SecurityException) {
            throw SafAccessException(safInaccessibleMessage())
        } catch (_: IllegalArgumentException) {
            throw SafAccessException(safInaccessibleMessage())
        } ?: throw SafAccessException(safInaccessibleMessage())

        val actualName = runCatching {
            context.contentResolver.query(
                createdUri,
                arrayOf(DocumentsContract.Document.COLUMN_DISPLAY_NAME),
                null,
                null,
                null,
            )?.use { cursor ->
                if (cursor.moveToFirst()) {
                    val idx = cursor.getColumnIndex(DocumentsContract.Document.COLUMN_DISPLAY_NAME)
                    if (idx >= 0) cursor.getString(idx) else null
                } else {
                    null
                }
            }
        }.getOrNull() ?: fileName

        return PreparedDestination(
            destinationType = DestinationType.SAF_TREE,
            destinationUri = createdUri.toString(),
            resolvedFileName = actualName,
        )
    }

    private fun findChildDocument(treeUri: Uri, parentDocId: String, displayName: String): Uri? {
        val childrenUri = DocumentsContract.buildChildDocumentsUriUsingTree(treeUri, parentDocId)
        context.contentResolver.query(
            childrenUri,
            arrayOf(
                DocumentsContract.Document.COLUMN_DOCUMENT_ID,
                DocumentsContract.Document.COLUMN_DISPLAY_NAME,
            ),
            null,
            null,
            null,
        )?.use { cursor ->
            val idIdx = cursor.getColumnIndex(DocumentsContract.Document.COLUMN_DOCUMENT_ID)
            val nameIdx = cursor.getColumnIndex(DocumentsContract.Document.COLUMN_DISPLAY_NAME)
            if (idIdx >= 0 && nameIdx >= 0) {
                while (cursor.moveToNext()) {
                    if (cursor.getString(nameIdx) == displayName) {
                        val childId = cursor.getString(idIdx)
                        return DocumentsContract.buildDocumentUriUsingTree(treeUri, childId)
                    }
                }
            }
        }
        return null
    }

    private fun prepareMediaStore(
        relativePath: String,
        fileName: String,
        mimeType: String?,
    ): PreparedDestination {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.Q) {
            return prepareLegacyFile(null, fileName)
        }
        val values = ContentValues().apply {
            put(MediaStore.Downloads.DISPLAY_NAME, fileName)
            put(MediaStore.Downloads.MIME_TYPE, mimeType ?: "application/octet-stream")
            put(MediaStore.Downloads.RELATIVE_PATH, relativePath)
            put(MediaStore.Downloads.IS_PENDING, 1)
        }
        val uri = context.contentResolver.insert(MediaStore.Downloads.EXTERNAL_CONTENT_URI, values)
            ?: throw IllegalStateException("Failed to create MediaStore download entry")

        var actualName = fileName
        context.contentResolver.query(
            uri,
            arrayOf(MediaStore.Downloads.DISPLAY_NAME),
            null,
            null,
            null,
        )?.use { cursor ->
            if (cursor.moveToFirst()) {
                val idx = cursor.getColumnIndex(MediaStore.Downloads.DISPLAY_NAME)
                if (idx >= 0) {
                    actualName = cursor.getString(idx) ?: fileName
                }
            }
        }

        ContentUris.parseId(uri)
        return PreparedDestination(
            destinationType = DestinationType.MEDIASTORE,
            destinationUri = uri.toString(),
            resolvedFileName = actualName,
        )
    }

    private fun prepareLegacyFile(subfolderSegments: List<String>?, fileName: String): PreparedDestination {
        var dir = legacyFolder()
        if (!subfolderSegments.isNullOrEmpty()) {
            for (segment in subfolderSegments) {
                dir = File(dir, segment)
            }
        }
        if (!dir.exists()) {
            dir.mkdirs()
        }
        val file = File(dir, fileName)
        return PreparedDestination(
            destinationType = DestinationType.LEGACY_FILE,
            destinationUri = file.absolutePath,
            resolvedFileName = fileName,
        )
    }

    private fun legacyFolder(): File {
        @Suppress("DEPRECATION")
        // API 26-28 public Downloads directory; API 29+ uses MediaStore.Downloads.
        val downloadsDir = Environment.getExternalStoragePublicDirectory(Environment.DIRECTORY_DOWNLOADS)
        return File(downloadsDir, "Bull DM")
    }
}
