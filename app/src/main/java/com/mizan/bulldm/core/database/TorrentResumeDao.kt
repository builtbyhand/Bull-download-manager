package com.mizan.bulldm.core.database

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query

@Dao
interface TorrentResumeDao {
    @Query("SELECT resumeData FROM torrent_resume WHERE downloadId = :downloadId LIMIT 1")
    suspend fun getResumeData(downloadId: String): ByteArray?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(entity: TorrentResumeEntity)

    @Query("DELETE FROM torrent_resume WHERE downloadId = :downloadId")
    suspend fun delete(downloadId: String)
}
