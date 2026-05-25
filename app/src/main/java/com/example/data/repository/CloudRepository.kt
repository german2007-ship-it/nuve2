package com.example.data.repository

import com.example.data.database.CloudDao
import com.example.data.model.CloudFile
import com.example.data.model.SettingsEntity
import com.example.data.model.SyncLog
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first

class CloudRepository(private val cloudDao: CloudDao) {

    val allFiles: Flow<List<CloudFile>> = cloudDao.getAllFiles()
    val syncLogs: Flow<List<SyncLog>> = cloudDao.getSyncLogs()
    val settings: Flow<SettingsEntity?> = cloudDao.getSettingsFlow()

    suspend fun insertFile(file: CloudFile) {
        cloudDao.insertFile(file)
    }

    suspend fun deleteFile(id: Int) {
        cloudDao.deleteFileById(id)
    }

    suspend fun clearAllFiles() {
        cloudDao.clearAllFiles()
    }

    suspend fun insertLog(log: SyncLog) {
        cloudDao.insertLog(log)
    }

    suspend fun clearLogs() {
        cloudDao.clearAllLogs()
    }

    suspend fun getSettingsDirect(): SettingsEntity {
        return cloudDao.getSettingsDirect() ?: SettingsEntity()
    }

    suspend fun saveSettings(settings: SettingsEntity) {
        cloudDao.insertSettings(settings)
    }

    suspend fun initializeDatabase() {
        // Initialize default settings if absent
        val existingSettings = cloudDao.getSettingsDirect()
        if (existingSettings == null) {
            cloudDao.insertSettings(SettingsEntity())
        }

        // Populate sample files simulating smartwatch data already synced in the cloud
        val currentFiles = cloudDao.getAllFiles().first()
        if (currentFiles.isEmpty()) {
            val demoFiles = listOf(
                CloudFile(
                    name = "WearOS_Foto_Ruta.jpg",
                    type = "IMAGE",
                    size = 1845000,
                    uri = "image1",
                    isEncrypted = true,
                    syncMethod = "Wi-Fi",
                    contentDescription = "Foto tomada desde el reloj en la ruta de senderismo."
                ),
                CloudFile(
                    name = "WearOS_Cardio_Atardecer.jpg",
                    type = "IMAGE",
                    size = 2310000,
                    uri = "image2",
                    isEncrypted = true,
                    syncMethod = "Bluetooth",
                    contentDescription = "Estadísticas cardiacas guardadas al atardecer."
                ),
                CloudFile(
                    name = "WearOS_Video_Carrera.mp4",
                    type = "VIDEO",
                    size = 14200000,
                    uri = "video1",
                    isEncrypted = true,
                    syncMethod = "Wi-Fi",
                    duration = "0:14",
                    contentDescription = "Video corto de la sesión de entrenamiento grabado por Wear OS."
                ),
                CloudFile(
                    name = "WearOS_Video_MapaGps.mp4",
                    type = "VIDEO",
                    size = 8500000,
                    uri = "video2",
                    isEncrypted = true,
                    syncMethod = "Bluetooth",
                    duration = "0:09",
                    contentDescription = "Video interactivo dinámico de la ruta GPS en el reloj."
                )
            )

            demoFiles.forEach { file ->
                cloudDao.insertFile(file)
            }

            cloudDao.insertLog(
                SyncLog(
                    connectionType = "Wi-Fi",
                    filesCount = 4,
                    status = "SUCCESS",
                    details = "Inicialización automática de la nube: Emparejado sincronizado de forma segura."
                )
            )
        }
    }
}
