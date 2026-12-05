package com.mizan.bulldm.core.database

import androidx.room.TypeConverter
import com.mizan.bulldm.core.model.Category
import com.mizan.bulldm.core.model.ChecksumResult
import com.mizan.bulldm.core.model.ChecksumType
import com.mizan.bulldm.core.model.DestinationType
import com.mizan.bulldm.core.model.DownloadStatus
import com.mizan.bulldm.core.model.DownloadType

class Converters {
    @TypeConverter
    fun fromDownloadType(value: DownloadType): String = value.name

    @TypeConverter
    fun toDownloadType(value: String): DownloadType = DownloadType.valueOf(value)

    @TypeConverter
    fun fromDownloadStatus(value: DownloadStatus): String = value.name

    @TypeConverter
    fun toDownloadStatus(value: String): DownloadStatus = DownloadStatus.valueOf(value)

    @TypeConverter
    fun fromCategory(value: Category): String = value.name

    @TypeConverter
    fun toCategory(value: String): Category = Category.valueOf(value)

    @TypeConverter
    fun fromDestinationType(value: DestinationType): String = value.name

    @TypeConverter
    fun toDestinationType(value: String): DestinationType = DestinationType.valueOf(value)

    @TypeConverter
    fun fromChecksumType(value: ChecksumType): String = value.name

    @TypeConverter
    fun toChecksumType(value: String): ChecksumType = ChecksumType.valueOf(value)

    @TypeConverter
    fun fromChecksumResult(value: ChecksumResult): String = value.name

    @TypeConverter
    fun toChecksumResult(value: String): ChecksumResult = ChecksumResult.valueOf(value)
}
