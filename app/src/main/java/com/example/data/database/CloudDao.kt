package com.example.data.database

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import com.example.data.model.CloudFile
import com.example.data.model.SettingsEntity
import com.example.data.model.SyncLog
import kotlinx.coroutines.flow.Flow

@Dao
interface CloudDao {
    // Cloud Files
    @Query("SELECT * FROM cloud_files ORDER BY timestamp DESC")
    fun getAllFiles(): Flow<List<CloudFile>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertFile(file: CloudFile)

    @Query("DELETE FROM cloud_files WHERE id = :id")
    suspend fun deleteFileById(id: Int)

    @Query("DELETE FROM cloud_files")
    suspend fun clearAllFiles()

    // Sync History Logs
    @Query("SELECT * FROM sync_logs ORDER BY timestamp DESC LIMIT 50")
    fun getSyncLogs(): Flow<List<SyncLog>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertLog(log: SyncLog)

    @Query("DELETE FROM sync_logs")
    suspend fun clearAllLogs()

    // Global Settings
    @Query("SELECT * FROM app_settings WHERE id = 1")
    fun getSettingsFlow(): Flow<SettingsEntity?>

    @Query("SELECT * FROM app_settings WHERE id = 1")
    suspend fun getSettingsDirect(): SettingsEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertSettings(settings: SettingsEntity)
}
