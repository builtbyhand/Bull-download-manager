package com.mizan.bulldm.core.database

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import kotlinx.coroutines.flow.Flow

@Dao
interface HostLimitDao {
    @Query("SELECT * FROM host_limits WHERE host = :host LIMIT 1")
    suspend fun getByHost(host: String): HostLimitEntity?

    @Query("SELECT * FROM host_limits WHERE host = :host LIMIT 1")
    fun observeByHost(host: String): Flow<HostLimitEntity?>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(entity: HostLimitEntity)

    @Query("DELETE FROM host_limits")
    suspend fun clearAll()

    @Query("SELECT COUNT(*) FROM host_limits")
    fun observeCount(): Flow<Int>
}
