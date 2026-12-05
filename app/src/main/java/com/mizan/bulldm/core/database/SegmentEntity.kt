package com.mizan.bulldm.core.database

import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index
import androidx.room.PrimaryKey
import com.mizan.bulldm.core.model.Segment

@Entity(
    tableName = "segments",
    foreignKeys = [
        ForeignKey(
            entity = DownloadEntity::class,
            parentColumns = ["id"],
            childColumns = ["downloadId"],
            onDelete = ForeignKey.CASCADE,
        ),
    ],
    indices = [Index(value = ["downloadId"])],
)
data class SegmentEntity(
    @PrimaryKey(autoGenerate = true)
    val id: Long = 0L,
    val downloadId: String,
    val segmentIndex: Int,
    val startByte: Long,
    val endByte: Long,
    val downloadedBytes: Long,
)

fun SegmentEntity.toDomain(): Segment = Segment(
    id = id,
    downloadId = downloadId,
    segmentIndex = segmentIndex,
    startByte = startByte,
    endByte = endByte,
    downloadedBytes = downloadedBytes,
)

fun Segment.toEntity(): SegmentEntity = SegmentEntity(
    id = id,
    downloadId = downloadId,
    segmentIndex = segmentIndex,
    startByte = startByte,
    endByte = endByte,
    downloadedBytes = downloadedBytes,
)
