package com.mizan.bulldm.engine.ftp

import java.net.URI
import java.net.URLDecoder
import java.util.Locale

data class ParsedFtpUrl(
    val scheme: String,
    val isFtps: Boolean,
    val host: String,
    val explicitPort: Int,
    val remotePath: String,
    val fileName: String,
    val username: String?,
    val password: String?,
    val sanitizedUrl: String,
)

object FtpUrlParser {
    fun isFtpUrl(rawUrl: String): Boolean {
        val trimmed = rawUrl.trim().lowercase(Locale.ROOT)
        return trimmed.startsWith("ftp://") || trimmed.startsWith("ftps://")
    }

    fun isUnencryptedFtpUrl(rawUrl: String): Boolean {
        return rawUrl.trim().lowercase(Locale.ROOT).startsWith("ftp://")
    }

    fun parse(
        rawUrl: String,
        overrideUsername: String? = null,
        overridePassword: String? = null,
    ): ParsedFtpUrl? {
        val trimmed = rawUrl.trim()
        if (!isFtpUrl(trimmed)) return null
        val uri = runCatching { URI(trimmed) }.getOrNull() ?: return null
        val scheme = uri.scheme?.lowercase(Locale.ROOT) ?: return null
        if (scheme != "ftp" && scheme != "ftps") return null
        val host = uri.host?.takeIf { it.isNotBlank() } ?: return null
        val path = uri.rawPath?.takeIf { it.isNotBlank() } ?: "/"
        if (path == "/") return null

        val rawUserInfo = uri.rawUserInfo
        var urlUser: String? = null
        var urlPass: String? = null
        if (!rawUserInfo.isNullOrEmpty()) {
            val colonIdx = rawUserInfo.indexOf(':')
            if (colonIdx >= 0) {
                urlUser = decodePart(rawUserInfo.substring(0, colonIdx)).takeIf { it.isNotEmpty() }
                urlPass = decodePart(rawUserInfo.substring(colonIdx + 1))
            } else {
                urlUser = decodePart(rawUserInfo).takeIf { it.isNotEmpty() }
            }
        }

        val finalUser = overrideUsername?.trim()?.takeIf { it.isNotEmpty() } ?: urlUser
        val finalPass = if (overrideUsername?.trim()?.isNotEmpty() == true) {
            overridePassword ?: ""
        } else {
            overridePassword?.takeIf { it.isNotEmpty() } ?: urlPass
        }

        val decodedPath = decodePart(path)
        val fileName = decodedPath.substringAfterLast('/').ifBlank { "download" }
        val portSuffix = if (uri.port > 0) ":${uri.port}" else ""
        val sanitizedUrl = "$scheme://$host$portSuffix$path"

        return ParsedFtpUrl(
            scheme = scheme,
            isFtps = scheme == "ftps",
            host = host,
            explicitPort = uri.port,
            remotePath = decodedPath,
            fileName = fileName,
            username = finalUser,
            password = finalPass,
            sanitizedUrl = sanitizedUrl,
        )
    }

    private fun decodePart(value: String): String {
        return runCatching { URLDecoder.decode(value, "UTF-8") }.getOrDefault(value)
    }
}
