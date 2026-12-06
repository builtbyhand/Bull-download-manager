package com.mizan.bulldm.core.database

import androidx.room.Database
import androidx.room.RoomDatabase
import androidx.room.TypeConverters

@Database(
    entities = [DownloadEntity::class, SegmentEntity::class, TorrentResumeEntity::class, HostLimitEntity::class],
    version = 6,
    exportSchema = true,
)
@TypeConverters(Converters::class)
abstract class BullDatabase : RoomDatabase() {
    abstract fun downloadDao(): DownloadDao
    abstract fun segmentDao(): SegmentDao
    abstract fun torrentResumeDao(): TorrentResumeDao
    abstract fun hostLimitDao(): HostLimitDao
}
