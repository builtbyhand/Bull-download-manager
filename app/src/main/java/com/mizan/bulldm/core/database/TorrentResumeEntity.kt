package com.mizan.bulldm.core.database

import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.PrimaryKey

@Entity(
    tableName = "torrent_resume",
    foreignKeys = [
        ForeignKey(
            entity = DownloadEntity::class,
            parentColumns = ["id"],
            childColumns = ["downloadId"],
            onDelete = ForeignKey.CASCADE,
        ),
    ],
)
data class TorrentResumeEntity(
    @PrimaryKey
    val downloadId: String,
    val resumeData: ByteArray,
) {
    override fun equals(other: Any?): Boolean {
        if (this === other) return true
        if (other !is TorrentResumeEntity) return false
        return downloadId == other.downloadId && resumeData.contentEquals(other.resumeData)
    }

    override fun hashCode(): Int {
        return 31 * downloadId.hashCode() + resumeData.contentHashCode()
    }
}
