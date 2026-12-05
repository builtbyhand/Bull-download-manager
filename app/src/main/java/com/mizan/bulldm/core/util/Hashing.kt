package com.mizan.bulldm.core.util

import android.content.Context
import android.net.Uri
import com.mizan.bulldm.core.model.ChecksumResult
import com.mizan.bulldm.core.model.ChecksumType
import com.mizan.bulldm.core.model.DestinationType
import com.mizan.bulldm.di.DefaultDispatcher
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.withContext
import java.io.File
import java.io.FileInputStream
import java.io.InputStream
import java.security.MessageDigest
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class Hashing @Inject constructor(
    @ApplicationContext private val context: Context,
    @param:DefaultDispatcher private val defaultDispatcher: CoroutineDispatcher,
) {
    suspend fun verify(
        destinationType: DestinationType,
        destinationUri: String,
        checksumType: ChecksumType,
        expectedHex: String,
    ): ChecksumResult = withContext(defaultDispatcher) {
        val algorithm = when (checksumType) {
            ChecksumType.NONE -> return@withContext ChecksumResult.NOT_CHECKED
            ChecksumType.MD5 -> "MD5"
            ChecksumType.SHA1 -> "SHA-1"
            ChecksumType.SHA256 -> "SHA-256"
        }

        val input: InputStream? = when (destinationType) {
            DestinationType.MEDIASTORE,
            DestinationType.SAF_TREE,
            -> context.contentResolver.openInputStream(Uri.parse(destinationUri))
            DestinationType.LEGACY_FILE -> {
                val file = File(destinationUri)
                if (file.exists()) FileInputStream(file) else null
            }
        }

        if (input == null) {
            return@withContext ChecksumResult.MISMATCH
        }

        val digest = MessageDigest.getInstance(algorithm)
        val buffer = ByteArray(64 * 1024)
        input.use { stream ->
            while (true) {
                val read = stream.read(buffer)
                if (read == -1) break
                if (read > 0) {
                    digest.update(buffer, 0, read)
                }
            }
        }

        val actualHex = digest.digest().joinToString("") { byte ->
            "%02x".format(byte)
        }
        if (actualHex.equals(expectedHex.trim(), ignoreCase = true)) {
            ChecksumResult.MATCH
        } else {
            ChecksumResult.MISMATCH
        }
    }

    companion object {
        fun expectedHexLength(type: ChecksumType): Int = when (type) {
            ChecksumType.NONE -> 0
            ChecksumType.MD5 -> 32
            ChecksumType.SHA1 -> 40
            ChecksumType.SHA256 -> 64
        }

        fun isValidHex(value: String, type: ChecksumType): Boolean {
            if (type == ChecksumType.NONE) return true
            val trimmed = value.trim()
            val expectedLen = expectedHexLength(type)
            return trimmed.length == expectedLen && trimmed.all { it in '0'..'9' || it in 'a'..'f' || it in 'A'..'F' }
        }
    }
}
