package com.mizan.bulldm.core.storage

import android.webkit.MimeTypeMap
import okhttp3.HttpUrl.Companion.toHttpUrlOrNull
import java.net.URLDecoder
import java.nio.charset.StandardCharsets

object FileNameResolver {
    private const val MAX_NAME_LENGTH = 120
    private val invalidCharsRegex = Regex("[/\\\\:*?\"<>|\\u0000-\\u001F\\u007F]")
    private val filenameStarRegex = Regex("filename\\*\\s*=\\s*([^;]+)", RegexOption.IGNORE_CASE)
    private val filenamePlainRegex = Regex("filename\\s*=\\s*\"?([^\";]+)\"?", RegexOption.IGNORE_CASE)

    fun resolveFromHeadersAndUrl(
        contentDisposition: String?,
        finalUrl: String,
        mimeType: String?,
    ): String {
        val raw = parseContentDisposition(contentDisposition)
            ?: parseLastPathSegment(finalUrl)
            ?: "download"

        var sanitized = sanitize(raw)
        if (sanitized.isEmpty()) {
            sanitized = "download"
        }

        if (!sanitized.contains('.') && !mimeType.isNullOrBlank()) {
            val cleanMime = mimeType.substringBefore(';').trim().lowercase()
            val ext = MimeTypeMap.getSingleton().getExtensionFromMimeType(cleanMime)
            if (!ext.isNullOrBlank()) {
                sanitized = "$sanitized.$ext"
            }
        }

        return capLengthKeepingExtension(sanitized)
    }

    fun sanitize(raw: String): String {
        return raw.replace(invalidCharsRegex, "_")
            .trim { it == ' ' || it == '.' }
    }

    fun capLengthKeepingExtension(name: String): String {
        if (name.length <= MAX_NAME_LENGTH) return name
        val dotIndex = name.lastIndexOf('.')
        if (dotIndex > 0 && dotIndex < name.length - 1) {
            val ext = name.substring(dotIndex)
            if (ext.length < MAX_NAME_LENGTH - 1) {
                val base = name.substring(0, MAX_NAME_LENGTH - ext.length)
                return base + ext
            }
        }
        return name.take(MAX_NAME_LENGTH)
    }

    fun deduplicate(
        desiredName: String,
        existingNames: Set<String>,
    ): String {
        val clean = capLengthKeepingExtension(sanitize(desiredName).ifEmpty { "download" })
        if (clean !in existingNames) return clean

        val dotIndex = clean.lastIndexOf('.')
        val base: String
        val ext: String
        if (dotIndex > 0 && dotIndex < clean.length - 1) {
            base = clean.substring(0, dotIndex)
            ext = clean.substring(dotIndex)
        } else {
            base = clean
            ext = ""
        }

        var counter = 1
        while (true) {
            val suffix = " ($counter)"
            val maxBase = (MAX_NAME_LENGTH - ext.length - suffix.length).coerceAtLeast(1)
            val candidate = base.take(maxBase) + suffix + ext
            if (candidate !in existingNames) return candidate
            counter++
        }
    }

    private fun parseContentDisposition(header: String?): String? {
        if (header.isNullOrBlank()) return null

        val starMatch = filenameStarRegex.find(header)
        if (starMatch != null) {
            val value = starMatch.groupValues[1].trim().trim('"')
            val rfc5987 = value.substringAfter("''", "")
            val encoded = rfc5987.ifEmpty { value }
            val decoded = runCatching {
                URLDecoder.decode(encoded, StandardCharsets.UTF_8.name())
            }.getOrNull()
            if (!decoded.isNullOrBlank()) return decoded
        }

        val plainMatch = filenamePlainRegex.find(header)
        if (plainMatch != null) {
            val value = plainMatch.groupValues[1].trim()
            val decoded = runCatching {
                URLDecoder.decode(value, StandardCharsets.UTF_8.name())
            }.getOrNull() ?: value
            if (decoded.isNotBlank()) return decoded
        }

        return null
    }

    private fun parseLastPathSegment(url: String): String? {
        val httpUrl = url.toHttpUrlOrNull() ?: return null
        val segment = httpUrl.pathSegments.lastOrNull { it.isNotBlank() } ?: return null
        val decoded = runCatching {
            URLDecoder.decode(segment, StandardCharsets.UTF_8.name())
        }.getOrNull() ?: segment
        return decoded.takeIf { it.isNotBlank() }
    }
}
