package com.mizan.bulldm.core.database

import androidx.room.Entity
import androidx.room.PrimaryKey
import okhttp3.HttpUrl.Companion.toHttpUrlOrNull
import java.util.Locale

@Entity(tableName = "host_limits")
data class HostLimitEntity(
    @PrimaryKey
    val host: String,
    val maxConnections: Int,
    val updatedAt: Long,
) {
    companion object {
        const val STALE_THRESHOLD_MS = 7L * 24L * 60L * 60L * 1_000L

        fun extractHost(url: String?): String? {
            if (url.isNullOrBlank()) return null
            return url.trim().toHttpUrlOrNull()?.host?.lowercase(Locale.ROOT)
        }
    }
}
