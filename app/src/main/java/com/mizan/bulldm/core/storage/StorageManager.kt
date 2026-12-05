package com.mizan.bulldm.core.storage

import android.content.ContentUris
import android.content.ContentValues
import android.content.Context
import android.media.MediaScannerConnection
import android.net.Uri
import android.os.Build
import android.os.Environment
import android.os.StatFs
import android.provider.MediaStore
import androidx.core.content.FileProvider
import com.mizan.bulldm.R
import com.mizan.bulldm.core.model.DestinationType
import dagger.hilt.android.qualifiers.ApplicationContext
import java.io.File
import java.io.FileOutputStream
import java.io.RandomAccessFile
import java.nio.channels.FileChannel
import javax.inject.Inject
import javax.inject.Singleton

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
    }

    fun defaultDestinationType(): DestinationType {
        return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            DestinationType.MEDIASTORE
        } else {
            DestinationType.LEGACY_FILE
        }
    }

    fun hasEnoughSpace(requiredBytes: Long): Boolean {
        if (requiredBytes <= 0L) return true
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

    fun listExistingFileNames(): Set<String> {
        val names = mutableSetOf<String>()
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
    ): PreparedDestination {
        return when (destinationType) {
            DestinationType.MEDIASTORE -> prepareMediaStore(fileName, mimeType)
            DestinationType.LEGACY_FILE -> prepareLegacyFile(fileName)
            DestinationType.SAF_TREE -> prepareMediaStore(fileName, mimeType)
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
                val pfd = context.contentResolver.openFileDescriptor(uri, "rw")
                    ?: throw IllegalStateException("Unable to open SAF descriptor")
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
            DestinationType.MEDIASTORE, DestinationType.SAF_TREE -> {
                runCatching {
                    context.contentResolver.delete(Uri.parse(destinationUri), null, null)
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

    private fun prepareMediaStore(fileName: String, mimeType: String?): PreparedDestination {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.Q) {
            return prepareLegacyFile(fileName)
        }
        val values = ContentValues().apply {
            put(MediaStore.Downloads.DISPLAY_NAME, fileName)
            put(MediaStore.Downloads.MIME_TYPE, mimeType ?: "application/octet-stream")
            put(MediaStore.Downloads.RELATIVE_PATH, PUBLIC_RELATIVE_PATH)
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

        // Ensure the returned URI is valid and has an ID
        ContentUris.parseId(uri)
        return PreparedDestination(
            destinationType = DestinationType.MEDIASTORE,
            destinationUri = uri.toString(),
            resolvedFileName = actualName,
        )
    }

    private fun prepareLegacyFile(fileName: String): PreparedDestination {
        val dir = legacyFolder()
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
