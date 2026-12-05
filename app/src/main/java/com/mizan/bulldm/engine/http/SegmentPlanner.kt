package com.mizan.bulldm.engine.http

import com.mizan.bulldm.core.model.Segment
import kotlin.math.max
import kotlin.math.min

object SegmentPlanner {
    const val MIN_SEGMENT_BYTES = 1024L * 1024L // 1 MiB
    const val MIN_DYNAMIC_SPLIT_BYTES = 2L * 1024L * 1024L // 2 MiB

    fun planSegments(
        downloadId: String,
        totalBytes: Long,
        supportsRanges: Boolean,
        connectionsSetting: Int,
    ): List<Segment> {
        if (!supportsRanges || totalBytes <= 0L) {
            val endByte = if (totalBytes > 0L) totalBytes - 1L else -1L
            return listOf(
                Segment(
                    downloadId = downloadId,
                    segmentIndex = 0,
                    startByte = 0L,
                    endByte = endByte,
                    downloadedBytes = 0L,
                ),
            )
        }

        val maxBySize = max(1L, totalBytes / MIN_SEGMENT_BYTES).toInt()
        val count = min(connectionsSetting.coerceIn(1, 16), maxBySize)
        val chunkSize = totalBytes / count

        return List(count) { index ->
            val start = index * chunkSize
            val end = if (index == count - 1) totalBytes - 1L else ((index + 1) * chunkSize) - 1L
            Segment(
                downloadId = downloadId,
                segmentIndex = index,
                startByte = start,
                endByte = end,
                downloadedBytes = 0L,
            )
        }
    }

    fun computeDynamicSplitMidpoint(segment: Segment): Long? {
        if (segment.endByte < segment.startByte) return null
        val total = segment.endByte - segment.startByte + 1L
        val remaining = (total - segment.downloadedBytes).coerceAtLeast(0L)
        if (remaining < MIN_DYNAMIC_SPLIT_BYTES) return null

        val currentPos = segment.startByte + segment.downloadedBytes
        val mid = currentPos + (remaining / 2L)
        if (mid <= currentPos || mid > segment.endByte) return null
        return mid
    }
}
