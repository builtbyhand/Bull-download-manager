package com.mizan.bulldm.core.model

data class Segment(
    val id: Long = 0L,
    val downloadId: String,
    val segmentIndex: Int,
    val startByte: Long,
    val endByte: Long,
    val downloadedBytes: Long,
)
