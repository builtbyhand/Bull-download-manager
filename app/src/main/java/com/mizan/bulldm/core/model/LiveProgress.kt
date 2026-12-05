package com.mizan.bulldm.core.model

data class TorrentFileProgress(
    val index: Int,
    val path: String,
    val size: Long,
    val downloadedBytes: Long,
    val selected: Boolean,
)

data class LiveProgress(
    val downloadId: String,
    val downloadedBytes: Long,
    val totalBytes: Long,
    val speedBytesPerSec: Long,
    val etaSeconds: Long?,
    val segmentProgress: List<Float> = emptyList(),
    val peers: Int = 0,
    val seeds: Int = 0,
    val torrentFiles: List<TorrentFileProgress> = emptyList(),
    val hlsDoneSegments: Int = 0,
    val hlsTotalSegments: Int = 0,
)
