package com.mizan.bulldm.engine.hls

import okhttp3.HttpUrl.Companion.toHttpUrlOrNull
import java.net.URI

data class HlsByteRange(
    val length: Long,
    val offset: Long,
)

enum class HlsKeyMethod {
    NONE,
    AES_128,
    UNSUPPORTED,
}

data class HlsKey(
    val method: HlsKeyMethod,
    val uri: String? = null,
    val ivHex: String? = null,
)

data class HlsInitSegment(
    val uri: String,
    val byteRange: HlsByteRange? = null,
)

data class HlsVariant(
    val url: String,
    val bandwidth: Long,
    val resolution: String?,
    val codecs: String?,
)

data class HlsSegment(
    val index: Int,
    val sequenceNumber: Long,
    val uri: String,
    val byteRange: HlsByteRange?,
    val key: HlsKey,
)

sealed interface M3u8Playlist {
    data class Master(val variants: List<HlsVariant>) : M3u8Playlist
    data class Media(
        val isVod: Boolean,
        val initSegment: HlsInitSegment?,
        val segments: List<HlsSegment>,
        val hasUnsupportedKey: Boolean,
    ) : M3u8Playlist
}

object M3u8Parser {
    private val hlsMimeTypes = setOf(
        "application/vnd.apple.mpegurl",
        "application/x-mpegurl",
        "audio/mpegurl",
    )

    fun isHls(url: String, mimeType: String?): Boolean {
        val cleanPath = url.substringBefore('?').substringBefore('#')
        if (cleanPath.endsWith(".m3u8", ignoreCase = true)) return true
        val normalizedMime = mimeType?.substringBefore(';')?.trim()?.lowercase()
        return normalizedMime != null && normalizedMime in hlsMimeTypes
    }

    fun parse(playlistUrl: String, content: String): M3u8Playlist {
        val lines = content.lineSequence()
            .map { it.trim() }
            .filter { it.isNotEmpty() }
            .toList()

        val hasStreamInf = lines.any { it.startsWith("#EXT-X-STREAM-INF:", ignoreCase = true) }
        if (hasStreamInf) {
            return parseMaster(playlistUrl, lines)
        }
        return parseMedia(playlistUrl, lines)
    }

    private fun parseMaster(baseUrl: String, lines: List<String>): M3u8Playlist.Master {
        val variants = mutableListOf<HlsVariant>()
        var pendingAttrs: Map<String, String>? = null

        for (line in lines) {
            if (line.startsWith("#EXT-X-STREAM-INF:", ignoreCase = true)) {
                pendingAttrs = parseAttributes(line.substringAfter(':'))
            } else if (!line.startsWith("#") && pendingAttrs != null) {
                val resolvedUrl = resolveUrl(baseUrl, line)
                val bandwidth = pendingAttrs["BANDWIDTH"]?.toLongOrNull() ?: 0L
                val resolution = pendingAttrs["RESOLUTION"]
                val codecs = pendingAttrs["CODECS"]
                variants.add(
                    HlsVariant(
                        url = resolvedUrl,
                        bandwidth = bandwidth,
                        resolution = resolution,
                        codecs = codecs,
                    ),
                )
                pendingAttrs = null
            }
        }

        return M3u8Playlist.Master(variants.sortedByDescending { it.bandwidth })
    }

    private fun parseMedia(baseUrl: String, lines: List<String>): M3u8Playlist.Media {
        var isVod = false
        var mediaSequence = 0L
        var currentKey = HlsKey(HlsKeyMethod.NONE)
        var hasUnsupportedKey = false
        var initSegment: HlsInitSegment? = null
        var pendingExtInf = false
        var pendingByteRange: HlsByteRange? = null
        var lastByteRangeEnd: Long? = null
        var lastSegmentUri: String? = null
        val segments = mutableListOf<HlsSegment>()

        for (line in lines) {
            when {
                line.equals("#EXT-X-ENDLIST", ignoreCase = true) -> {
                    isVod = true
                }
                line.startsWith("#EXT-X-MEDIA-SEQUENCE:", ignoreCase = true) -> {
                    mediaSequence = line.substringAfter(':').trim().toLongOrNull() ?: 0L
                }
                line.startsWith("#EXT-X-KEY:", ignoreCase = true) -> {
                    val attrs = parseAttributes(line.substringAfter(':'))
                    val methodStr = attrs["METHOD"]?.uppercase() ?: "NONE"
                    currentKey = when (methodStr) {
                        "NONE" -> HlsKey(HlsKeyMethod.NONE)
                        "AES-128" -> {
                            val keyUri = attrs["URI"]?.let { resolveUrl(baseUrl, it) }
                            val ivHex = attrs["IV"]
                            HlsKey(method = HlsKeyMethod.AES_128, uri = keyUri, ivHex = ivHex)
                        }
                        else -> {
                            hasUnsupportedKey = true
                            HlsKey(method = HlsKeyMethod.UNSUPPORTED)
                        }
                    }
                }
                line.startsWith("#EXT-X-MAP:", ignoreCase = true) -> {
                    val attrs = parseAttributes(line.substringAfter(':'))
                    val mapUri = attrs["URI"]?.let { resolveUrl(baseUrl, it) }
                    if (mapUri != null) {
                        val mapRange = attrs["BYTERANGE"]?.let { parseByteRange(it, null) }
                        initSegment = HlsInitSegment(uri = mapUri, byteRange = mapRange)
                    }
                }
                line.startsWith("#EXT-X-BYTERANGE:", ignoreCase = true) -> {
                    pendingByteRange = parseByteRange(line.substringAfter(':').trim(), lastByteRangeEnd)
                }
                line.startsWith("#EXTINF:", ignoreCase = true) -> {
                    pendingExtInf = true
                }
                !line.startsWith("#") && pendingExtInf -> {
                    val segUri = resolveUrl(baseUrl, line)
                    val resolvedRange = pendingByteRange?.let { range ->
                        if (lastSegmentUri != null && lastSegmentUri != segUri && range.offset == lastByteRangeEnd) {
                            HlsByteRange(range.length, 0L)
                        } else {
                            range
                        }
                    }
                    if (resolvedRange != null) {
                        lastByteRangeEnd = resolvedRange.offset + resolvedRange.length
                        lastSegmentUri = segUri
                    } else {
                        lastByteRangeEnd = null
                        lastSegmentUri = null
                    }

                    val index = segments.size
                    segments.add(
                        HlsSegment(
                            index = index,
                            sequenceNumber = mediaSequence + index,
                            uri = segUri,
                            byteRange = resolvedRange,
                            key = currentKey,
                        ),
                    )
                    pendingExtInf = false
                    pendingByteRange = null
                }
            }
        }

        return M3u8Playlist.Media(
            isVod = isVod,
            initSegment = initSegment,
            segments = segments,
            hasUnsupportedKey = hasUnsupportedKey,
        )
    }

    private fun parseByteRange(raw: String, previousEnd: Long?): HlsByteRange? {
        val parts = raw.split('@')
        val length = parts.getOrNull(0)?.trim()?.toLongOrNull() ?: return null
        val offset = parts.getOrNull(1)?.trim()?.toLongOrNull() ?: previousEnd ?: 0L
        return HlsByteRange(length = length, offset = offset)
    }

    private fun parseAttributes(input: String): Map<String, String> {
        val result = linkedMapOf<String, String>()
        var i = 0
        while (i < input.length) {
            while (i < input.length && (input[i] == ',' || input[i].isWhitespace())) i++
            if (i >= input.length) break
            val eq = input.indexOf('=', i)
            if (eq <= i) break
            val key = input.substring(i, eq).trim().uppercase()
            var valStart = eq + 1
            while (valStart < input.length && input[valStart].isWhitespace()) valStart++
            if (valStart < input.length && input[valStart] == '"') {
                val closeQuote = input.indexOf('"', valStart + 1)
                if (closeQuote > valStart) {
                    result[key] = input.substring(valStart + 1, closeQuote)
                    i = closeQuote + 1
                } else {
                    result[key] = input.substring(valStart + 1)
                    break
                }
            } else {
                val comma = input.indexOf(',', valStart)
                if (comma >= 0) {
                    result[key] = input.substring(valStart, comma).trim()
                    i = comma + 1
                } else {
                    result[key] = input.substring(valStart).trim()
                    break
                }
            }
        }
        return result
    }

    private fun resolveUrl(baseUrl: String, target: String): String {
        val baseHttp = baseUrl.toHttpUrlOrNull()
        if (baseHttp != null) {
            val resolved = baseHttp.resolve(target)
            if (resolved != null) return resolved.toString()
        }
        return runCatching { URI(baseUrl).resolve(target).toString() }.getOrDefault(target)
    }
}
