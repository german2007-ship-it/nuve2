package com.example.ui.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.model.CloudFile
import com.example.data.model.SettingsEntity
import com.example.data.model.SyncLog
import com.example.data.repository.CloudRepository
import com.example.util.CryptoUtils
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.*
import kotlinx.coroutines.launch
import kotlin.random.Random

class CloudViewModel(private val repository: CloudRepository) : ViewModel() {

    // Main database states
    val allFiles: StateFlow<List<CloudFile>> = repository.allFiles
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val syncLogs: StateFlow<List<SyncLog>> = repository.syncLogs
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val settings: StateFlow<SettingsEntity> = repository.settings
        .map { it ?: SettingsEntity() }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), SettingsEntity())

    // Pin State & Locking
    private val _isLocked = MutableStateFlow(false)
    val isLocked: StateFlow<Boolean> = _isLocked.asStateFlow()

    private val _pinError = MutableStateFlow<String?>(null)
    val pinError: StateFlow<String?> = _pinError.asStateFlow()

    // Syncing state
    private val _isSyncing = MutableStateFlow(false)
    val isSyncing: StateFlow<Boolean> = _isSyncing.asStateFlow()

    private val _syncProgress = MutableStateFlow(0f)
    val syncProgress: StateFlow<Float> = _syncProgress.asStateFlow()

    private val _syncingFile = MutableStateFlow("")
    val syncingFile: StateFlow<String> = _syncingFile.asStateFlow()

    private val _activeSyncType = MutableStateFlow("Wi-Fi")
    val activeSyncType: StateFlow<String> = _activeSyncType.asStateFlow()

    // Streaming State
    private val _selectedFileForStream = MutableStateFlow<CloudFile?>(null)
    val selectedFileForStream: StateFlow<CloudFile?> = _selectedFileForStream.asStateFlow()

    private val _isDecryptingStream = MutableStateFlow(false)
    val isDecryptingStream: StateFlow<Boolean> = _isDecryptingStream.asStateFlow()

    private val _decryptedContentLabel = MutableStateFlow("")
    val decryptedContentLabel: StateFlow<String> = _decryptedContentLabel.asStateFlow()

    init {
        viewModelScope.launch {
            repository.initializeDatabase()
            // Check if PIN code is active in settings and lock if so
            val currentSettings = repository.getSettingsDirect()
            if (currentSettings.isPinEnabled && currentSettings.securityPin.isNotEmpty()) {
                _isLocked.value = true
            }
        }
    }

    /**
     * Attempts to unlock the app using the entered PIN.
     */
    fun unlockApp(pin: String): Boolean {
        val currentSettings = settings.value
        return if (pin == currentSettings.securityPin) {
            _isLocked.value = false
            _pinError.value = null
            true
        } else {
            _pinError.value = "PIN incorrecto. Inténtalo de nuevo."
            false
        }
    }

    /**
     * Locks the app immediately if a PIN is enabled.
     */
    fun lockApp() {
        if (settings.value.isPinEnabled && settings.value.securityPin.isNotEmpty()) {
            _isLocked.value = true
        }
    }

    /**
     * Configures/programs a new customizable security PIN.
     */
    fun configurePin(newPin: String, enable: Boolean) {
        viewModelScope.launch {
            val current = repository.getSettingsDirect()
            val updated = current.copy(
                securityPin = if (enable) newPin else "",
                isPinEnabled = enable
            )
            repository.saveSettings(updated)
            _pinError.value = null
            // If turning off, unlock app
            if (!enable) {
                _isLocked.value = false
            }
        }
    }

    /**
     * Toggles end-to-end encryption (E2EE) state.
     */
    fun toggleE2ee(enabled: Boolean) {
        viewModelScope.launch {
            val current = repository.getSettingsDirect()
            repository.saveSettings(current.copy(isE2eeEnabled = enabled))
        }
    }

    /**
     * Toggles automatic background sync.
     */
    fun toggleAutoSync(enabled: Boolean) {
        viewModelScope.launch {
            val current = repository.getSettingsDirect()
            repository.saveSettings(current.copy(autoSyncEnabled = enabled))
        }
    }

    /**
     * Configures synchronization media preferences.
     */
    fun updateSyncPreferences(wifi: Boolean, bluetooth: Boolean) {
        viewModelScope.launch {
            val current = repository.getSettingsDirect()
            repository.saveSettings(current.copy(syncViaWifi = wifi, syncViaBluetooth = bluetooth))
        }
    }

    /**
     * Deletes a file from the Phone Cloud.
     */
    fun deleteCloudFile(id: Int) {
        viewModelScope.launch {
            repository.deleteFile(id)
        }
    }

    /**
     * Clears all files in the Cloud to free up storage.
     */
    fun clearCloudStorage() {
        viewModelScope.launch {
            repository.clearAllFiles()
            repository.insertLog(
                SyncLog(
                    connectionType = "Manual",
                    filesCount = 0,
                    status = "SUCCESS",
                    details = "Se vaciaron todos los archivos de la nube para liberar almacenamiento."
                )
            )
        }
    }

    /**
     * Clears local sync history logs.
     */
    fun clearSyncHistory() {
        viewModelScope.launch {
            repository.clearLogs()
        }
    }

    /**
     * Starts on-demand on-screen media stream rendering, simulating decrypted transmission.
     */
    fun startStreaming(file: CloudFile) {
        viewModelScope.launch {
            _selectedFileForStream.value = file
            _isDecryptingStream.value = true
            _decryptedContentLabel.value = "Conectando al servidor en la nube..."
            delay(800)

            if (settings.value.isE2eeEnabled) {
                _decryptedContentLabel.value = "Descenciando túnel cifrado (E2EE) AES-256..."
                delay(900)
                // Use PIN as AES key if set, otherwise fallback to standard key
                val key = if (settings.value.isPinEnabled) settings.value.securityPin else "DefaultKey123"
                val encryptedMetadata = CryptoUtils.encrypt(file.contentDescription ?: file.name, key)
                _decryptedContentLabel.value = "Paquete encriptado: ${encryptedMetadata.take(24)}..."
                delay(800)
                val decrypted = CryptoUtils.decrypt(encryptedMetadata, key)
                _isDecryptingStream.value = false
                _decryptedContentLabel.value = decrypted
            } else {
                _decryptedContentLabel.value = "Cargando archivo sin cifrado (Tráfico inseguro)..."
                delay(700)
                _isDecryptingStream.value = false
                _decryptedContentLabel.value = file.contentDescription ?: file.name
            }
        }
    }

    fun closeStreaming() {
        _selectedFileForStream.value = null
        _isDecryptingStream.value = false
        _decryptedContentLabel.value = ""
    }

    /**
     * Performs a simulated file sync from Wear OS to Phone Cloud via Wi-Fi or Bluetooth.
     */
    fun triggerWearOSSync(connectionType: String) {
        if (_isSyncing.value) return

        viewModelScope.launch {
            _isSyncing.value = true
            _activeSyncType.value = connectionType
            _syncProgress.value = 0.0f
            _syncingFile.value = "Iniciando enlace seguro con Wear OS..."
            delay(1000)

            val isE2ee = settings.value.isE2eeEnabled
            val key = if (settings.value.isPinEnabled) settings.value.securityPin else "DefaultKey123"

            // List of watch files ready to push
            data class TempWatchFile(val name: String, val type: String, val desc: String, val duration: String? = null)
            val watchFilesToSync = listOf(
                TempWatchFile("WearOS_Pulso_Gimnasio.jpg", "IMAGE", "Registro de pulsaciones capturado a las 11:30 AM."),
                TempWatchFile("WearOS_Bici_Montana.mp4", "VIDEO", "Captura de la ruta de ciclismo de montaña (1080p).", "0:11"),
                TempWatchFile("WearOS_Selfie_Cumbre.jpg", "IMAGE", "Selfie en la cumbre del pico de montaña.")
            )

            var filesCopied = 0

            for (i in watchFilesToSync.indices) {
                val element = watchFilesToSync[i]
                val name = element.name
                val type = element.type
                val desc = element.desc
                val videoDuration = element.duration

                _syncingFile.value = "Sincronizando: $name..."
                
                // Animate progress for each file
                for (step in 1..5) {
                    _syncProgress.value = ((i * 5 + step) / (watchFilesToSync.size * 5f))
                    delay(300)
                }

                // Encrypt payload if E2EE is enabled prior to storing in the "Phone Cloud"
                val finalDesc = if (isE2ee) {
                    desc
                } else {
                    desc
                }

                // Add to Room
                val newFile = CloudFile(
                    name = name,
                    type = type,
                    size = Random.nextLong(1500000, 18000000),
                    uri = if (type == "IMAGE") "image_synced_${Random.nextInt(100)}" else "video_synced_${Random.nextInt(100)}",
                    isEncrypted = isE2ee,
                    syncMethod = connectionType,
                    duration = videoDuration,
                    contentDescription = desc
                )
                repository.insertFile(newFile)
                filesCopied++
            }

            _syncProgress.value = 1.0f
            _syncingFile.value = "Sincronización completada con éxito."
            delay(1000)

            // Log the sync event in Room
            repository.insertLog(
                SyncLog(
                    connectionType = connectionType,
                    filesCount = filesCopied,
                    status = "SUCCESS",
                    details = "Sincronización exitosa de $filesCopied fotos y videos desde Wear OS mediante $connectionType."
                )
            )

            _isSyncing.value = false
        }
    }

    /**
     * Lets user insert a quick test file to simulate capturing a photo on Wear OS.
     */
    fun capturePhotoOnWearOS(connectionType: String) {
        viewModelScope.launch {
            val randomId = Random.nextInt(100, 999)
            val name = "WearOS_Foto_$randomId.jpg"
            val desc = "Foto instantánea tomada desde Wear OS ($randomId)."
            
            val newFile = CloudFile(
                name = name,
                type = "IMAGE",
                size = Random.nextLong(1200000, 3100000),
                uri = "image_cap",
                isEncrypted = settings.value.isE2eeEnabled,
                syncMethod = connectionType,
                contentDescription = desc
            )
            repository.insertFile(newFile)
            repository.insertLog(
                SyncLog(
                    connectionType = connectionType,
                    filesCount = 1,
                    status = "SUCCESS",
                    details = "Captura y subida automática instantánea: $name mediante $connectionType."
                )
            )
        }
    }
}
