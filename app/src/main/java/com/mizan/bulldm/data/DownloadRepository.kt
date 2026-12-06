package com.mizan.bulldm.data

import com.mizan.bulldm.core.database.BullDatabase
import com.mizan.bulldm.core.database.DownloadDao
import com.mizan.bulldm.core.database.SegmentDao
import com.mizan.bulldm.core.database.TorrentResumeDao
import com.mizan.bulldm.core.database.TorrentResumeEntity
import com.mizan.bulldm.core.database.toDomain
import com.mizan.bulldm.core.database.toEntity
import com.mizan.bulldm.core.model.DownloadStatus
import com.mizan.bulldm.core.model.DownloadTask
import com.mizan.bulldm.core.model.Segment
import androidx.room.withTransaction
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class DownloadRepository @Inject constructor(
    private val database: BullDatabase,
    private val downloadDao: DownloadDao,
    private val segmentDao: SegmentDao,
    private val torrentResumeDao: TorrentResumeDao,
) {
    fun observeAll(): Flow<List<DownloadTask>> =
        downloadDao.observeAll().map { list -> list.map { it.toDomain() } }

    fun observeById(id: String): Flow<DownloadTask?> =
        downloadDao.observeById(id).map { it?.toDomain() }

    fun observeSegments(downloadId: String): Flow<List<Segment>> =
        segmentDao.observeByDownloadId(downloadId).map { list -> list.map { it.toDomain() } }

    suspend fun getById(id: String): DownloadTask? =
        downloadDao.getById(id)?.toDomain()

    suspend fun getNextQueued(): DownloadTask? =
        downloadDao.getNextQueued()?.toDomain()

    suspend fun getByStatuses(statuses: List<DownloadStatus>): List<DownloadTask> =
        downloadDao.getByStatuses(statuses).map { it.toDomain() }

    suspend fun findActiveOrCompletedByUrl(url: String): DownloadTask? =
        downloadDao.findActiveOrCompletedByUrl(url)?.toDomain()

    suspend fun getUnfinishedFileNames(): Set<String> =
        downloadDao.getUnfinishedFileNames().toSet()

    suspend fun nextQueueOrder(): Long = downloadDao.nextQueueOrder()

    suspend fun insert(task: DownloadTask) {
        downloadDao.insert(task.toEntity())
    }

    suspend fun update(task: DownloadTask) {
        downloadDao.update(task.toEntity())
    }

    suspend fun updateStatus(id: String, status: DownloadStatus, errorMessage: String? = null) {
        downloadDao.updateStatus(id, status, errorMessage)
    }

    suspend fun updateProgress(id: String, downloadedBytes: Long) {
        downloadDao.updateProgress(id, downloadedBytes)
    }

    suspend fun updateHlsProgress(
        id: String,
        downloadedBytes: Long,
        doneSegments: Int,
        totalSegments: Int,
    ) {
        downloadDao.updateHlsProgress(id, downloadedBytes, doneSegments, totalSegments)
    }

    suspend fun updateConnections(id: String, connections: Int) {
        downloadDao.updateConnections(id, connections)
    }

    suspend fun updateDestination(
        id: String,
        destinationType: com.mizan.bulldm.core.model.DestinationType,
        destinationUri: String,
        fileName: String,
    ) {
        downloadDao.updateDestination(id, destinationType, destinationUri, fileName)
    }

    suspend fun resetForSingleConnectionRestart(
        id: String,
        destinationType: com.mizan.bulldm.core.model.DestinationType,
        destinationUri: String,
        fileName: String,
    ) {
        downloadDao.resetForSingleConnectionRestart(id, destinationType, destinationUri, fileName)
    }

    suspend fun updateHlsOutput(
        id: String,
        fileName: String,
        mimeType: String,
        destinationType: com.mizan.bulldm.core.model.DestinationType,
        destinationUri: String,
        downloadedBytes: Long,
        hlsDoneSegments: Int,
        hlsTotalSegments: Int,
    ) {
        downloadDao.updateHlsOutput(
            id = id,
            fileName = fileName,
            mimeType = mimeType,
            destinationType = destinationType,
            destinationUri = destinationUri,
            downloadedBytes = downloadedBytes,
            hlsDoneSegments = hlsDoneSegments,
            hlsTotalSegments = hlsTotalSegments,
        )
    }

    suspend fun updateTorrentMetadata(
        id: String,
        fileName: String,
        infoHash: String,
        totalBytes: Long,
        selectedFilesJson: String,
    ) {
        downloadDao.updateTorrentMetadata(id, fileName, infoHash, totalBytes, selectedFilesJson)
    }

    suspend fun updateTorrentCompletedOutput(
        id: String,
        destinationUri: String,
        downloadedBytes: Long,
        totalBytes: Long,
    ) {
        downloadDao.updateTorrentCompletedOutput(id, destinationUri, downloadedBytes, totalBytes)
    }

    suspend fun markCompleted(id: String, downloadedBytes: Long, totalBytes: Long, completedAt: Long) {
        downloadDao.markCompleted(
            id = id,
            downloadedBytes = downloadedBytes,
            totalBytes = totalBytes,
            completedAt = completedAt,
        )
    }

    suspend fun updateStatusesBulk(oldStatuses: List<DownloadStatus>, newStatus: DownloadStatus): Int =
        downloadDao.updateStatusesBulk(oldStatuses, newStatus)

    suspend fun startScheduledDownloads(): Int =
        downloadDao.startScheduledDownloads()

    suspend fun startScheduledDownloadById(id: String) {
        downloadDao.startScheduledDownloadById(id)
    }

    suspend fun getScheduleStartedIds(statuses: List<DownloadStatus>): List<String> =
        downloadDao.getScheduleStartedIds(statuses)

    suspend fun returnToScheduled(id: String) {
        downloadDao.returnToScheduled(id)
    }

    suspend fun clearStartedBySchedule() {
        downloadDao.clearStartedBySchedule()
    }

    suspend fun deleteById(id: String) {
        downloadDao.deleteById(id)
    }

    suspend fun clearCompleted() {
        downloadDao.clearCompleted()
    }

    suspend fun getSegments(downloadId: String): List<Segment> =
        segmentDao.getByDownloadId(downloadId).map { it.toDomain() }

    suspend fun replaceSegments(downloadId: String, segments: List<Segment>) {
        database.withTransaction {
            segmentDao.deleteByDownloadId(downloadId)
            if (segments.isNotEmpty()) {
                segmentDao.insertAll(segments.map { it.toEntity() })
            }
        }
    }

    suspend fun updateSegmentProgress(segmentId: Long, downloadedBytes: Long) {
        segmentDao.updateProgress(segmentId, downloadedBytes)
    }

    suspend fun updateChecksumResult(id: String, result: com.mizan.bulldm.core.model.ChecksumResult) {
        downloadDao.updateChecksumResult(id, result)
    }

    suspend fun splitSegment(
        existingSegmentId: Long,
        newEndByteForExisting: Long,
        newSegment: Segment,
    ): Segment {
        return database.withTransaction {
            segmentDao.updateEndByte(existingSegmentId, newEndByteForExisting)
            val newId = segmentDao.insert(newSegment.toEntity())
            newSegment.copy(id = newId)
        }
    }

    suspend fun getTorrentResumeData(downloadId: String): ByteArray? =
        torrentResumeDao.getResumeData(downloadId)

    suspend fun saveTorrentResumeData(downloadId: String, resumeData: ByteArray) {
        torrentResumeDao.upsert(TorrentResumeEntity(downloadId = downloadId, resumeData = resumeData))
    }

    suspend fun deleteTorrentResumeData(downloadId: String) {
        torrentResumeDao.delete(downloadId)
    }
}
