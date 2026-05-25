package com.example.data.model

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "cloud_files")
data class CloudFile(
    @PrimaryKey(autoGenerate = true) val id: Int = 0,
    val name: String,
    val type: String, // "IMAGE" or "VIDEO"
    val size: Long, // in bytes
    val uri: String, // path/identifier
    val timestamp: Long = System.currentTimeMillis(),
    val isEncrypted: Boolean = true,
    val syncMethod: String = "Wi-Fi", // "Wi-Fi" or "Bluetooth"
    val duration: String? = null, // for video playback
    val contentDescription: String? = null
)

@Entity(tableName = "sync_logs")
data class SyncLog(
    @PrimaryKey(autoGenerate = true) val id: Int = 0,
    val timestamp: Long = System.currentTimeMillis(),
    val connectionType: String, // "Wi-Fi" or "Bluetooth"
    val filesCount: Int,
    val status: String, // "SUCCESS" or "FAILED"
    val details: String
)

@Entity(tableName = "app_settings")
data class SettingsEntity(
    @PrimaryKey val id: Int = 1,
    val securityPin: String = "",
    val isPinEnabled: Boolean = false,
    val isE2eeEnabled: Boolean = true,
    val autoSyncEnabled: Boolean = true,
    val syncViaWifi: Boolean = true,
    val syncViaBluetooth: Boolean = false
)
