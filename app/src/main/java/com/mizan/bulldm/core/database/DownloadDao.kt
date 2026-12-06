package com.mizan.bulldm.core.database

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Update
import com.mizan.bulldm.core.model.DestinationType
import com.mizan.bulldm.core.model.DownloadStatus
import kotlinx.coroutines.flow.Flow

@Dao
interface DownloadDao {
    @Query("SELECT * FROM downloads ORDER BY createdAt DESC")
    fun observeAll(): Flow<List<DownloadEntity>>

    @Query("SELECT * FROM downloads WHERE id = :id")
    fun observeById(id: String): Flow<DownloadEntity?>

    @Query("SELECT * FROM downloads WHERE id = :id")
    suspend fun getById(id: String): DownloadEntity?

    @Query("SELECT * FROM downloads WHERE status = :status ORDER BY queueOrder ASC LIMIT 1")
    suspend fun getNextQueued(status: DownloadStatus = DownloadStatus.QUEUED): DownloadEntity?

    @Query("SELECT * FROM downloads WHERE status IN (:statuses)")
    suspend fun getByStatuses(statuses: List<DownloadStatus>): List<DownloadEntity>

    @Query("SELECT * FROM downloads WHERE url = :url AND status != :excludedStatus LIMIT 1")
    suspend fun findActiveOrCompletedByUrl(
        url: String,
        excludedStatus: DownloadStatus = DownloadStatus.FAILED,
    ): DownloadEntity?

    @Query("SELECT fileName FROM downloads WHERE status != :completedStatus")
    suspend fun getUnfinishedFileNames(
        completedStatus: DownloadStatus = DownloadStatus.COMPLETED,
    ): List<String>

    @Query("SELECT COALESCE(MAX(queueOrder), 0) + 1 FROM downloads")
    suspend fun nextQueueOrder(): Long

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(entity: DownloadEntity)

    @Update
    suspend fun update(entity: DownloadEntity)

    @Query("UPDATE downloads SET status = :status, errorMessage = :errorMessage WHERE id = :id")
    suspend fun updateStatus(id: String, status: DownloadStatus, errorMessage: String? = null)

    @Query("UPDATE downloads SET checksumResult = :result WHERE id = :id")
    suspend fun updateChecksumResult(id: String, result: com.mizan.bulldm.core.model.ChecksumResult)

    @Query("UPDATE downloads SET downloadedBytes = :downloadedBytes WHERE id = :id")
    suspend fun updateProgress(id: String, downloadedBytes: Long)

    @Query(
        "UPDATE downloads SET downloadedBytes = :downloadedBytes, hlsDoneSegments = :doneSegments, hlsTotalSegments = :totalSegments WHERE id = :id",
    )
    suspend fun updateHlsProgress(
        id: String,
        downloadedBytes: Long,
        doneSegments: Int,
        totalSegments: Int,
    )

    @Query(
        "UPDATE downloads SET status = :status, downloadedBytes = :downloadedBytes, totalBytes = :totalBytes, completedAt = :completedAt, errorMessage = NULL WHERE id = :id",
    )
    suspend fun markCompleted(
        id: String,
        status: DownloadStatus = DownloadStatus.COMPLETED,
        downloadedBytes: Long,
        totalBytes: Long,
        completedAt: Long,
    )

    @Query("UPDATE downloads SET connections = :connections WHERE id = :id")
    suspend fun updateConnections(id: String, connections: Int)

    @Query(
        "UPDATE downloads SET destinationType = :destinationType, destinationUri = :destinationUri, fileName = :fileName WHERE id = :id",
    )
    suspend fun updateDestination(
        id: String,
        destinationType: DestinationType,
        destinationUri: String,
        fileName: String,
    )

    @Query(
        "UPDATE downloads SET destinationType = :destinationType, destinationUri = :destinationUri, fileName = :fileName, downloadedBytes = 0, supportsRanges = 0 WHERE id = :id",
    )
    suspend fun resetForSingleConnectionRestart(
        id: String,
        destinationType: DestinationType,
        destinationUri: String,
        fileName: String,
    )

    @Query(
        "UPDATE downloads SET fileName = :fileName, mimeType = :mimeType, destinationType = :destinationType, destinationUri = :destinationUri, downloadedBytes = :downloadedBytes, hlsDoneSegments = :hlsDoneSegments, hlsTotalSegments = :hlsTotalSegments WHERE id = :id",
    )
    suspend fun updateHlsOutput(
        id: String,
        fileName: String,
        mimeType: String,
        destinationType: DestinationType,
        destinationUri: String,
        downloadedBytes: Long,
        hlsDoneSegments: Int,
        hlsTotalSegments: Int,
    )

    @Query(
        "UPDATE downloads SET fileName = :fileName, infoHash = :infoHash, totalBytes = :totalBytes, selectedFilesJson = :selectedFilesJson WHERE id = :id",
    )
    suspend fun updateTorrentMetadata(
        id: String,
        fileName: String,
        infoHash: String,
        totalBytes: Long,
        selectedFilesJson: String,
    )

    @Query(
        "UPDATE downloads SET destinationUri = :destinationUri, downloadedBytes = :downloadedBytes, totalBytes = :totalBytes WHERE id = :id",
    )
    suspend fun updateTorrentCompletedOutput(
        id: String,
        destinationUri: String,
        downloadedBytes: Long,
        totalBytes: Long,
    )

    @Query("UPDATE downloads SET status = :newStatus WHERE status IN (:oldStatuses)")
    suspend fun updateStatusesBulk(oldStatuses: List<DownloadStatus>, newStatus: DownloadStatus): Int

    @Query(
        "UPDATE downloads SET status = :queuedStatus, startedBySchedule = 1, errorMessage = NULL WHERE status = :scheduledStatus",
    )
    suspend fun startScheduledDownloads(
        scheduledStatus: DownloadStatus = DownloadStatus.SCHEDULED,
        queuedStatus: DownloadStatus = DownloadStatus.QUEUED,
    ): Int

    @Query(
        "UPDATE downloads SET status = :queuedStatus, startedBySchedule = 0, errorMessage = NULL WHERE id = :id",
    )
    suspend fun startScheduledDownloadById(
        id: String,
        queuedStatus: DownloadStatus = DownloadStatus.QUEUED,
    )

    @Query("SELECT id FROM downloads WHERE startedBySchedule = 1 AND status IN (:statuses)")
    suspend fun getScheduleStartedIds(statuses: List<DownloadStatus>): List<String>

    @Query("UPDATE downloads SET status = :scheduledStatus, startedBySchedule = 0 WHERE id = :id")
    suspend fun returnToScheduled(
        id: String,
        scheduledStatus: DownloadStatus = DownloadStatus.SCHEDULED,
    )

    @Query("UPDATE downloads SET startedBySchedule = 0 WHERE startedBySchedule = 1")
    suspend fun clearStartedBySchedule()

    @Query("DELETE FROM downloads WHERE id = :id")
    suspend fun deleteById(id: String)

    @Query("DELETE FROM downloads WHERE status = :completedStatus")
    suspend fun clearCompleted(completedStatus: DownloadStatus = DownloadStatus.COMPLETED)
}
