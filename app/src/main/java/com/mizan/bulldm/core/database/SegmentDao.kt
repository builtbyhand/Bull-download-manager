package com.mizan.bulldm.core.database

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import kotlinx.coroutines.flow.Flow

@Dao
interface SegmentDao {
    @Query("SELECT * FROM segments WHERE downloadId = :downloadId ORDER BY segmentIndex ASC")
    fun observeByDownloadId(downloadId: String): Flow<List<SegmentEntity>>

    @Query("SELECT * FROM segments WHERE downloadId = :downloadId ORDER BY segmentIndex ASC")
    suspend fun getByDownloadId(downloadId: String): List<SegmentEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(segment: SegmentEntity): Long

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertAll(segments: List<SegmentEntity>)

    @Query("UPDATE segments SET endByte = :endByte WHERE id = :segmentId")
    suspend fun updateEndByte(segmentId: Long, endByte: Long)

    @Query("UPDATE segments SET downloadedBytes = :downloadedBytes WHERE id = :segmentId")
    suspend fun updateProgress(segmentId: Long, downloadedBytes: Long)

    @Query("DELETE FROM segments WHERE downloadId = :downloadId")
    suspend fun deleteByDownloadId(downloadId: String)
}
