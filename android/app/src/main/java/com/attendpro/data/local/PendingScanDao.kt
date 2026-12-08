package com.attendpro.data.local

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import kotlinx.coroutines.flow.Flow

@Dao
interface PendingScanDao {

    @Insert(onConflict = OnConflictStrategy.IGNORE)
    suspend fun insert(scan: PendingScanEntity): Long

    @Query("SELECT * FROM pending_scans ORDER BY id DESC")
    fun observeAll(): Flow<List<PendingScanEntity>>

    @Query("SELECT * FROM pending_scans WHERE syncStatus = 'PENDING_SYNC' ORDER BY id ASC")
    suspend fun getPendingScans(): List<PendingScanEntity>

    @Query("SELECT COUNT(*) FROM pending_scans WHERE syncStatus = 'PENDING_SYNC'")
    fun observePendingCount(): Flow<Int>

    @Query("UPDATE pending_scans SET syncStatus = :status, serverMessage = :message WHERE idempotencyKey = :key")
    suspend fun updateSyncResult(key: String, status: String, message: String?)

    @Query("DELETE FROM pending_scans WHERE syncStatus != 'PENDING_SYNC'")
    suspend fun clearProcessed()
}
