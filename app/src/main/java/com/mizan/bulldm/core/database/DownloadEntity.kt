package com.mizan.bulldm.core.database

import androidx.room.Entity
import androidx.room.PrimaryKey
import com.mizan.bulldm.core.model.Category
import com.mizan.bulldm.core.model.ChecksumResult
import com.mizan.bulldm.core.model.ChecksumType
import com.mizan.bulldm.core.model.DestinationType
import com.mizan.bulldm.core.model.DownloadStatus
import com.mizan.bulldm.core.model.DownloadTask
import com.mizan.bulldm.core.model.DownloadType

@Entity(tableName = "downloads")
data class DownloadEntity(
    @PrimaryKey
    val id: String,
    val type: DownloadType,
    val url: String,
    val finalUrl: String?,
    val fileName: String,
    val mimeType: String?,
    val category: Category,
    val totalBytes: Long,
    val downloadedBytes: Long,
    val status: DownloadStatus,
    val errorMessage: String?,
    val supportsRanges: Boolean,
    val etag: String?,
    val lastModified: String?,
    val connections: Int,
    val headersJson: String,
    val destinationType: DestinationType,
    val destinationUri: String?,
    val treeUri: String?,
    val checksumType: ChecksumType,
    val checksumExpected: String?,
    val checksumResult: ChecksumResult,
    val queueOrder: Long,
    val createdAt: Long,
    val completedAt: Long?,
    val infoHash: String? = null,
    val selectedFilesJson: String? = null,
    val hlsVariantUrl: String? = null,
    val hlsTotalSegments: Int = 0,
    val hlsDoneSegments: Int = 0,
)

fun DownloadEntity.toDomain(): DownloadTask = DownloadTask(
    id = id,
    type = type,
    url = url,
    finalUrl = finalUrl,
    fileName = fileName,
    mimeType = mimeType,
    category = category,
    totalBytes = totalBytes,
    downloadedBytes = downloadedBytes,
    status = status,
    errorMessage = errorMessage,
    supportsRanges = supportsRanges,
    etag = etag,
    lastModified = lastModified,
    connections = connections,
    headersJson = headersJson,
    destinationType = destinationType,
    destinationUri = destinationUri,
    treeUri = treeUri,
    checksumType = checksumType,
    checksumExpected = checksumExpected,
    checksumResult = checksumResult,
    queueOrder = queueOrder,
    createdAt = createdAt,
    completedAt = completedAt,
    infoHash = infoHash,
    selectedFilesJson = selectedFilesJson,
    hlsVariantUrl = hlsVariantUrl,
    hlsTotalSegments = hlsTotalSegments,
    hlsDoneSegments = hlsDoneSegments,
)

fun DownloadTask.toEntity(): DownloadEntity = DownloadEntity(
    id = id,
    type = type,
    url = url,
    finalUrl = finalUrl,
    fileName = fileName,
    mimeType = mimeType,
    category = category,
    totalBytes = totalBytes,
    downloadedBytes = downloadedBytes,
    status = status,
    errorMessage = errorMessage,
    supportsRanges = supportsRanges,
    etag = etag,
    lastModified = lastModified,
    connections = connections,
    headersJson = headersJson,
    destinationType = destinationType,
    destinationUri = destinationUri,
    treeUri = treeUri,
    checksumType = checksumType,
    checksumExpected = checksumExpected,
    checksumResult = checksumResult,
    queueOrder = queueOrder,
    createdAt = createdAt,
    completedAt = completedAt,
    infoHash = infoHash,
    selectedFilesJson = selectedFilesJson,
    hlsVariantUrl = hlsVariantUrl,
    hlsTotalSegments = hlsTotalSegments,
    hlsDoneSegments = hlsDoneSegments,
)
