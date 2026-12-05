package com.mizan.bulldm.core.model

data class LiveProgress(
    val downloadId: String,
    val downloadedBytes: Long,
    val totalBytes: Long,
    val speedBytesPerSec: Long,
    val etaSeconds: Long?,
    val segmentProgress: List<Float> = emptyList(),
)
