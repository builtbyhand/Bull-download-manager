package com.mizan.bulldm.engine.dash

import android.util.Xml
import okhttp3.HttpUrl.Companion.toHttpUrlOrNull
import org.xmlpull.v1.XmlPullParser
import java.io.StringReader
import java.util.Locale
import kotlin.math.ceil

data class DashVideoRepresentation(
    val id: String,
    val width: Int,
    val height: Int,
    val bandwidth: Long,
    val codecs: String,
    val initUrl: String?,
    val segmentUrls: List<String>,
    val singleFileUrl: String?,
    val estimatedBytes: Long,
)

data class DashAudioRepresentation(
    val id: String,
    val language: String?,
    val bandwidth: Long,
    val codecs: String,
    val initUrl: String?,
    val segmentUrls: List<String>,
    val singleFileUrl: String?,
    val estimatedBytes: Long,
)

data class DashManifest(
    val durationSeconds: Double,
    val videoRepresentations: List<DashVideoRepresentation>,
    val audioRepresentations: List<DashAudioRepresentation>,
)

enum class DashParseError {
    LIVE_UNSUPPORTED,
    MULTI_PERIOD_UNSUPPORTED,
    DRM_UNSUPPORTED,
    UNSUPPORTED_CODECS,
    NO_USABLE_REPRESENTATION,
}

sealed interface MpdParseOutcome {
    data class Success(val manifest: DashManifest) : MpdParseOutcome
    data class Error(val error: DashParseError) : MpdParseOutcome
}

private data class SegmentTimelineEntry(
    val t: Long?,
    val d: Long,
    val r: Int,
)

private data class SegmentTemplateSpec(
    val initialization: String? = null,
    val media: String? = null,
    val startNumber: Long = 1L,
    val timescale: Long = 1L,
    val duration: Long = 0L,
    val timeline: List<SegmentTimelineEntry> = emptyList(),
)

private data class SegmentListSpec(
    val initSourceUrl: String? = null,
    val segmentUrls: List<String> = emptyList(),
)

private data class RawRepresentation(
    val id: String,
    val bandwidth: Long,
    val width: Int,
    val height: Int,
    val codecs: String,
    val mimeType: String,
    val language: String?,
    val isVideo: Boolean,
    val isAudio: Boolean,
    val baseUrl: String,
    val hasExplicitBaseUrl: Boolean,
    val segmentTemplate: SegmentTemplateSpec?,
    val segmentList: SegmentListSpec?,
)

object MpdParser {
    fun isDash(url: String, mimeType: String?): Boolean {
        val cleanPath = url.substringBefore('?').substringBefore('#').lowercase(Locale.ROOT)
        val mime = mimeType?.substringBefore(';')?.trim()?.lowercase(Locale.ROOT).orEmpty()
        return cleanPath.endsWith(".mpd") || mime == "application/dash+xml"
    }

    fun parse(manifestUrl: String, xmlText: String): MpdParseOutcome {
        return try {
            val parser = Xml.newPullParser()
            parser.setFeature(XmlPullParser.FEATURE_PROCESS_NAMESPACES, false)
            parser.setInput(StringReader(xmlText))

            var mpdBaseUrl = manifestUrl
            var mpdDurationSec = 0.0
            var periodCount = 0
            var periodBaseUrl = manifestUrl
            var periodDurationSec = 0.0

            var inAdaptationSet = false
            var asBaseUrl = manifestUrl
            var asMimeType = ""
            var asCodecs = ""
            var asContentType = ""
            var asLanguage: String? = null
            var asTemplate: SegmentTemplateSpec? = null
            var asSegmentList: SegmentListSpec? = null

            var inRepresentation = false
            var repId = ""
            var repBandwidth = 0L
            var repWidth = 0
            var repHeight = 0
            var repCodecs = ""
            var repMimeType = ""
            var repBaseUrl = manifestUrl
            var repHasExplicitBaseUrl = false
            var repTemplate: SegmentTemplateSpec? = null
            var repSegmentList: SegmentListSpec? = null

            var activeTemplateTarget: SegmentTemplateSpec? = null
            var activeTemplateTimeline = mutableListOf<SegmentTimelineEntry>()
            var activeSegmentListTarget: SegmentListSpec? = null
            var activeSegmentListUrls = mutableListOf<String>()

            val rawReps = mutableListOf<RawRepresentation>()

            var eventType = parser.eventType
            while (eventType != XmlPullParser.END_DOCUMENT) {
                when (eventType) {
                    XmlPullParser.START_TAG -> {
                        when (parser.name) {
                            "MPD" -> {
                                val type = parser.getAttributeValue(null, "type")?.lowercase(Locale.ROOT)
                                if (type == "dynamic") {
                                    return MpdParseOutcome.Error(DashParseError.LIVE_UNSUPPORTED)
                                }
                                mpdDurationSec = parseIsoDurationSeconds(
                                    parser.getAttributeValue(null, "mediaPresentationDuration"),
                                ) ?: 0.0
                            }
                            "ContentProtection" -> {
                                return MpdParseOutcome.Error(DashParseError.DRM_UNSUPPORTED)
                            }
                            "Period" -> {
                                periodCount++
                                if (periodCount > 1) {
                                    return MpdParseOutcome.Error(DashParseError.MULTI_PERIOD_UNSUPPORTED)
                                }
                                periodBaseUrl = mpdBaseUrl
                                periodDurationSec = parseIsoDurationSeconds(
                                    parser.getAttributeValue(null, "duration"),
                                ) ?: mpdDurationSec
                            }
                            "BaseURL" -> {
                                val text = parser.nextText().trim()
                                if (text.isNotEmpty()) {
                                    when {
                                        inRepresentation -> {
                                            repBaseUrl = resolveUrl(repBaseUrl, text)
                                            repHasExplicitBaseUrl = true
                                        }
                                        inAdaptationSet -> asBaseUrl = resolveUrl(asBaseUrl, text)
                                        periodCount > 0 -> periodBaseUrl = resolveUrl(periodBaseUrl, text)
                                        else -> {
                                            mpdBaseUrl = resolveUrl(mpdBaseUrl, text)
                                            periodBaseUrl = mpdBaseUrl
                                        }
                                    }
                                }
                            }
                            "AdaptationSet" -> {
                                inAdaptationSet = true
                                asBaseUrl = periodBaseUrl
                                asMimeType = parser.getAttributeValue(null, "mimeType").orEmpty()
                                asCodecs = parser.getAttributeValue(null, "codecs").orEmpty()
                                asContentType = parser.getAttributeValue(null, "contentType").orEmpty()
                                asLanguage = parser.getAttributeValue(null, "lang")?.takeIf { it.isNotBlank() }
                                asTemplate = null
                                asSegmentList = null
                            }
                            "Representation" -> {
                                inRepresentation = true
                                repId = parser.getAttributeValue(null, "id").orEmpty()
                                repBandwidth = parser.getAttributeValue(null, "bandwidth")?.toLongOrNull() ?: 0L
                                repWidth = parser.getAttributeValue(null, "width")?.toIntOrNull() ?: 0
                                repHeight = parser.getAttributeValue(null, "height")?.toIntOrNull() ?: 0
                                repCodecs = parser.getAttributeValue(null, "codecs").orEmpty()
                                repMimeType = parser.getAttributeValue(null, "mimeType").orEmpty()
                                repBaseUrl = asBaseUrl
                                repHasExplicitBaseUrl = false
                                repTemplate = null
                                repSegmentList = null
                            }
                            "SegmentTemplate" -> {
                                activeTemplateTimeline = mutableListOf()
                                activeTemplateTarget = SegmentTemplateSpec(
                                    initialization = parser.getAttributeValue(null, "initialization"),
                                    media = parser.getAttributeValue(null, "media"),
                                    startNumber = parser.getAttributeValue(null, "startNumber")?.toLongOrNull() ?: 1L,
                                    timescale = parser.getAttributeValue(null, "timescale")?.toLongOrNull()
                                        ?.coerceAtLeast(1L) ?: 1L,
                                    duration = parser.getAttributeValue(null, "duration")?.toLongOrNull() ?: 0L,
                                )
                            }
                            "S" -> {
                                if (activeTemplateTarget != null) {
                                    activeTemplateTimeline.add(
                                        SegmentTimelineEntry(
                                            t = parser.getAttributeValue(null, "t")?.toLongOrNull(),
                                            d = parser.getAttributeValue(null, "d")?.toLongOrNull() ?: 0L,
                                            r = parser.getAttributeValue(null, "r")?.toIntOrNull() ?: 0,
                                        ),
                                    )
                                }
                            }
                            "SegmentList" -> {
                                activeSegmentListUrls = mutableListOf()
                                activeSegmentListTarget = SegmentListSpec()
                            }
                            "Initialization" -> {
                                val src = parser.getAttributeValue(null, "sourceURL")
                                if (activeSegmentListTarget != null && !src.isNullOrBlank()) {
                                    activeSegmentListTarget = activeSegmentListTarget.copy(initSourceUrl = src)
                                }
                            }
                            "SegmentURL" -> {
                                val media = parser.getAttributeValue(null, "media")
                                if (activeSegmentListTarget != null && !media.isNullOrBlank()) {
                                    activeSegmentListUrls.add(media)
                                }
                            }
                        }
                    }
                    XmlPullParser.END_TAG -> {
                        when (parser.name) {
                            "SegmentTemplate" -> {
                                val finished = activeTemplateTarget?.copy(timeline = activeTemplateTimeline.toList())
                                if (inRepresentation) {
                                    repTemplate = finished
                                } else if (inAdaptationSet) {
                                    asTemplate = finished
                                }
                                activeTemplateTarget = null
                            }
                            "SegmentList" -> {
                                val finished = activeSegmentListTarget?.copy(segmentUrls = activeSegmentListUrls.toList())
                                if (inRepresentation) {
                                    repSegmentList = finished
                                } else if (inAdaptationSet) {
                                    asSegmentList = finished
                                }
                                activeSegmentListTarget = null
                            }
                            "Representation" -> {
                                val effMime = (repMimeType.ifBlank { asMimeType }).lowercase(Locale.ROOT)
                                val effCodecs = (repCodecs.ifBlank { asCodecs }).lowercase(Locale.ROOT)
                                val effContentType = asContentType.lowercase(Locale.ROOT)
                                val isVideo = effContentType == "video" || effMime.startsWith("video/") || repWidth > 0 || repHeight > 0
                                val isAudio = effContentType == "audio" || effMime.startsWith("audio/")

                                rawReps.add(
                                    RawRepresentation(
                                        id = repId.ifBlank { "rep_${rawReps.size}" },
                                        bandwidth = repBandwidth,
                                        width = repWidth,
                                        height = repHeight,
                                        codecs = effCodecs,
                                        mimeType = effMime,
                                        language = asLanguage,
                                        isVideo = isVideo,
                                        isAudio = isAudio,
                                        baseUrl = repBaseUrl,
                                        hasExplicitBaseUrl = repHasExplicitBaseUrl,
                                        segmentTemplate = mergeTemplates(asTemplate, repTemplate),
                                        segmentList = repSegmentList ?: asSegmentList,
                                    ),
                                )
                                inRepresentation = false
                            }
                            "AdaptationSet" -> {
                                inAdaptationSet = false
                            }
                        }
                    }
                }
                eventType = parser.next()
            }

            if (rawReps.isEmpty()) {
                return MpdParseOutcome.Error(DashParseError.NO_USABLE_REPRESENTATION)
            }

            val totalDuration = if (periodDurationSec > 0.0) periodDurationSec else mpdDurationSec
            val videos = mutableListOf<DashVideoRepresentation>()
            val audios = mutableListOf<DashAudioRepresentation>()

            for (rep in rawReps) {
                if (rep.isVideo && isSupportedVideoCodec(rep.codecs, rep.mimeType)) {
                    val built = buildSegments(rep, totalDuration) ?: continue
                    val estBytes = estimateBytes(rep.bandwidth, totalDuration)
                    videos.add(
                        DashVideoRepresentation(
                            id = rep.id,
                            width = rep.width,
                            height = rep.height,
                            bandwidth = rep.bandwidth,
                            codecs = rep.codecs,
                            initUrl = built.first,
                            segmentUrls = built.second,
                            singleFileUrl = built.third,
                            estimatedBytes = estBytes,
                        ),
                    )
                } else if (rep.isAudio && isSupportedAudioCodec(rep.codecs, rep.mimeType)) {
                    val built = buildSegments(rep, totalDuration) ?: continue
                    val estBytes = estimateBytes(rep.bandwidth, totalDuration)
                    audios.add(
                        DashAudioRepresentation(
                            id = rep.id,
                            language = rep.language,
                            bandwidth = rep.bandwidth,
                            codecs = rep.codecs,
                            initUrl = built.first,
                            segmentUrls = built.second,
                            singleFileUrl = built.third,
                            estimatedBytes = estBytes,
                        ),
                    )
                }
            }

            if (videos.isEmpty() && audios.isEmpty()) {
                return MpdParseOutcome.Error(DashParseError.UNSUPPORTED_CODECS)
            }

            videos.sortWith(compareByDescending<DashVideoRepresentation> { it.height }.thenByDescending { it.bandwidth })
            audios.sortByDescending { it.bandwidth }

            MpdParseOutcome.Success(
                DashManifest(
                    durationSeconds = totalDuration,
                    videoRepresentations = videos,
                    audioRepresentations = audios,
                ),
            )
        } catch (_: Exception) {
            MpdParseOutcome.Error(DashParseError.NO_USABLE_REPRESENTATION)
        }
    }

    private fun isSupportedVideoCodec(codecs: String, mimeType: String): Boolean {
        if (codecs.isBlank()) {
            return mimeType.isBlank() || mimeType.contains("mp4")
        }
        return codecs.split(',').any { part ->
            val c = part.trim().lowercase(Locale.ROOT)
            c.startsWith("avc1") || c.startsWith("hvc1") || c.startsWith("hev1")
        }
    }

    private fun isSupportedAudioCodec(codecs: String, mimeType: String): Boolean {
        if (codecs.isBlank()) {
            return mimeType.isBlank() || mimeType.contains("mp4")
        }
        return codecs.split(',').any { part ->
            part.trim().lowercase(Locale.ROOT).startsWith("mp4a")
        }
    }

    private fun mergeTemplates(parent: SegmentTemplateSpec?, child: SegmentTemplateSpec?): SegmentTemplateSpec? {
        if (parent == null) return child
        if (child == null) return parent
        return SegmentTemplateSpec(
            initialization = child.initialization ?: parent.initialization,
            media = child.media ?: parent.media,
            startNumber = if (child.startNumber != 1L) child.startNumber else parent.startNumber,
            timescale = if (child.timescale != 1L) child.timescale else parent.timescale,
            duration = if (child.duration > 0L) child.duration else parent.duration,
            timeline = child.timeline.ifEmpty { parent.timeline },
        )
    }

    private fun buildSegments(
        rep: RawRepresentation,
        durationSeconds: Double,
    ): Triple<String?, List<String>, String?>? {
        val tmpl = rep.segmentTemplate
        if (tmpl != null && !tmpl.media.isNullOrBlank()) {
            val initUrl = tmpl.initialization?.let {
                resolveUrl(rep.baseUrl, expandTemplate(it, rep.id, rep.bandwidth, 0L, 0L))
            }
            val segments = mutableListOf<String>()
            if (tmpl.timeline.isNotEmpty()) {
                var currentNumber = tmpl.startNumber
                var currentTime = 0L
                for ((idx, s) in tmpl.timeline.withIndex()) {
                    if (s.t != null) currentTime = s.t
                    if (s.r < 0) {
                        val nextT = tmpl.timeline.getOrNull(idx + 1)?.t
                        val endTime = nextT ?: if (durationSeconds > 0.0) {
                            (durationSeconds * tmpl.timescale.toDouble()).toLong()
                        } else {
                            currentTime + s.d
                        }
                        if (s.d <= 0L || endTime <= currentTime) {
                            val expanded = expandTemplate(tmpl.media, rep.id, rep.bandwidth, currentNumber, currentTime)
                            segments.add(resolveUrl(rep.baseUrl, expanded))
                            currentNumber++
                            currentTime += s.d
                        } else {
                            var emitted = 0
                            while (currentTime < endTime && emitted < 100_000) {
                                val expanded = expandTemplate(
                                    tmpl.media,
                                    rep.id,
                                    rep.bandwidth,
                                    currentNumber,
                                    currentTime,
                                )
                                segments.add(resolveUrl(rep.baseUrl, expanded))
                                currentNumber++
                                currentTime += s.d
                                emitted++
                            }
                        }
                    } else {
                        for (i in 0..s.r) {
                            val expanded = expandTemplate(tmpl.media, rep.id, rep.bandwidth, currentNumber, currentTime)
                            segments.add(resolveUrl(rep.baseUrl, expanded))
                            currentNumber++
                            currentTime += s.d
                        }
                    }
                }
            } else if (tmpl.duration > 0L && durationSeconds > 0.0) {
                val count = ceil(durationSeconds * tmpl.timescale.toDouble() / tmpl.duration.toDouble())
                    .toInt()
                    .coerceAtLeast(1)
                for (i in 0 until count) {
                    val number = tmpl.startNumber + i
                    val time = i.toLong() * tmpl.duration
                    val expanded = expandTemplate(tmpl.media, rep.id, rep.bandwidth, number, time)
                    segments.add(resolveUrl(rep.baseUrl, expanded))
                }
            }
            if (segments.isEmpty()) return null
            return Triple(initUrl, segments, null)
        }

        val list = rep.segmentList
        if (list != null && list.segmentUrls.isNotEmpty()) {
            val initUrl = list.initSourceUrl?.let { resolveUrl(rep.baseUrl, it) }
            val segments = list.segmentUrls.map { resolveUrl(rep.baseUrl, it) }
            return Triple(initUrl, segments, null)
        }

        if (rep.hasExplicitBaseUrl) {
            return Triple(null, emptyList(), rep.baseUrl)
        }
        return null
    }

    private fun expandTemplate(
        template: String,
        repId: String,
        bandwidth: Long,
        number: Long,
        time: Long,
    ): String {
        val sb = StringBuilder()
        var i = 0
        while (i < template.length) {
            val ch = template[i]
            if (ch == '$') {
                val end = template.indexOf('$', i + 1)
                if (end > i) {
                    val token = template.substring(i + 1, end)
                    when {
                        token.isEmpty() -> sb.append('$')
                        token == "RepresentationID" -> sb.append(repId)
                        token == "Bandwidth" -> sb.append(bandwidth)
                        token.startsWith("Number") -> sb.append(formatNumberToken(token.removePrefix("Number"), number))
                        token.startsWith("Time") -> sb.append(formatNumberToken(token.removePrefix("Time"), time))
                        else -> sb.append('$').append(token).append('$')
                    }
                    i = end + 1
                    continue
                }
            }
            sb.append(ch)
            i++
        }
        return sb.toString()
    }

    private fun formatNumberToken(formatSuffix: String, value: Long): String {
        val match = Regex("^%0(\\d+)d$").matchEntire(formatSuffix) ?: return value.toString()
        val width = match.groupValues[1].toIntOrNull() ?: return value.toString()
        return value.toString().padStart(width, '0')
    }

    private fun estimateBytes(bandwidth: Long, durationSeconds: Double): Long {
        if (bandwidth <= 0L || durationSeconds <= 0.0) return -1L
        return ((bandwidth.toDouble() / 8.0) * durationSeconds).toLong()
    }

    fun parseIsoDurationSeconds(raw: String?): Double? {
        if (raw.isNullOrBlank()) return null
        val regex = Regex(
            "^P(?:(\\d+)Y)?(?:(\\d+)M)?(?:(\\d+)D)?(?:T(?:(\\d+)H)?(?:(\\d+)M)?(?:(\\d+(?:\\.\\d+)?)S)?)?$",
            RegexOption.IGNORE_CASE,
        )
        val m = regex.matchEntire(raw.trim()) ?: return null
        val days = m.groupValues[3].toDoubleOrNull() ?: 0.0
        val hours = m.groupValues[4].toDoubleOrNull() ?: 0.0
        val mins = m.groupValues[5].toDoubleOrNull() ?: 0.0
        val secs = m.groupValues[6].toDoubleOrNull() ?: 0.0
        val total = days * 86400.0 + hours * 3600.0 + mins * 60.0 + secs
        return total.takeIf { it > 0.0 }
    }

    private fun resolveUrl(baseUrl: String, relativeOrAbsolute: String): String {
        val base = baseUrl.toHttpUrlOrNull() ?: return relativeOrAbsolute
        return base.resolve(relativeOrAbsolute)?.toString() ?: relativeOrAbsolute
    }
}
