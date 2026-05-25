package com.example

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.animation.*
import androidx.compose.animation.core.*
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material.icons.outlined.*
import androidx.compose.material.icons.rounded.Watch
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.data.database.AppDatabase
import com.example.data.model.CloudFile
import com.example.data.model.SettingsEntity
import com.example.data.model.SyncLog
import com.example.data.repository.CloudRepository
import com.example.ui.components.RenderMediaContent
import com.example.ui.theme.MyApplicationTheme
import com.example.ui.viewmodel.CloudViewModel
import com.example.ui.viewmodel.CloudViewModelFactory
import java.text.SimpleDateFormat
import java.util.*
import androidx.compose.ui.draw.rotate
import androidx.compose.material3.TabRowDefaults.tabIndicatorOffset

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()

        // Core MVVM wiring
        val database = AppDatabase.getDatabase(this)
        val repository = CloudRepository(database.cloudDao())
        val factory = CloudViewModelFactory(repository)
        val viewModel = ViewModelProvider(this, factory)[CloudViewModel::class.java]

        setContent {
            MyApplicationTheme {
                Scaffold(modifier = Modifier.fillMaxSize()) { innerPadding ->
                    MainNavigationHub(
                        viewModel = viewModel,
                        modifier = Modifier.padding(innerPadding)
                    )
                }
            }
        }
    }
}

@Composable
fun MainNavigationHub(
    viewModel: CloudViewModel,
    modifier: Modifier = Modifier
) {
    val isLocked by viewModel.isLocked.collectAsStateWithLifecycle()
    val settings by viewModel.settings.collectAsStateWithLifecycle()

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(Color(0xFF1A1C1E))
    ) {
        if (isLocked) {
            // Full screen Safe Vault Security keypad
            PasscodeLockScreen(
                viewModel = viewModel,
                correctPin = settings.securityPin
            )
        } else {
            // Main Secure Panel with device tabs
            SecureDashboard(viewModel = viewModel)
        }
    }
}

/**
 * Keypad PIN lock panel satisfying the requested Customizable PIN requirement.
 */
@Composable
fun PasscodeLockScreen(
    viewModel: CloudViewModel,
    correctPin: String
) {
    var enteredText by remember { mutableStateOf("") }
    val pinError by viewModel.pinError.collectAsStateWithLifecycle()

    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(24.dp)
            .verticalScroll(rememberScrollState()),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
    ) {
        Icon(
            imageVector = Icons.Default.Lock,
            contentDescription = "Pantalla Bloqueada",
            tint = Color(0xFFD0BCFF),
            modifier = Modifier.size(64.dp)
        )
        
        Spacer(modifier = Modifier.height(16.dp))
        
        Text(
            text = "Nube Wear OS Bloqueada",
            color = Color.White,
            fontSize = 22.sp,
            fontWeight = FontWeight.Bold,
            modifier = Modifier.padding(bottom = 4.dp)
        )
        
        Text(
            text = "Ingrese su código PIN personal para descifrar el almacén de datos",
            color = Color(0xFF939099),
            fontSize = 13.sp,
            textAlign = TextAlign.Center,
            modifier = Modifier.padding(horizontal = 16.dp)
        )

        Spacer(modifier = Modifier.height(24.dp))

        // Bullet representation of entered code
        Row(
            horizontalArrangement = Arrangement.spacedBy(16.dp),
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier.height(30.dp)
        ) {
            for (i in 0..3) {
                val filled = i < enteredText.length
                Box(
                    modifier = Modifier
                        .size(16.dp)
                        .clip(CircleShape)
                        .background(if (filled) Color(0xFFD0BCFF) else Color(0x33FFFFFF))
                        .border(
                            1.dp,
                            if (filled) Color(0xFFD0BCFF) else Color(0x66FFFFFF),
                            CircleShape
                        )
                )
            }
        }

        if (pinError != null) {
            Text(
                text = pinError!!,
                color = MaterialTheme.colorScheme.error,
                fontSize = 12.sp,
                fontWeight = FontWeight.SemiBold,
                modifier = Modifier.padding(top = 12.dp)
            )
        }

        Spacer(modifier = Modifier.height(32.dp))

        // Clean modern numeric grid layout
        val buttons = listOf(
            listOf("1", "2", "3"),
            listOf("4", "5", "6"),
            listOf("7", "8", "9"),
            listOf("C", "0", "⌫")
        )

        Column(
            verticalArrangement = Arrangement.spacedBy(12.dp),
            modifier = Modifier.widthIn(max = 280.dp)
        ) {
            for (row in buttons) {
                Row(
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    for (char in row) {
                        Button(
                            onClick = {
                                when (char) {
                                    "⌫" -> {
                                        if (enteredText.isNotEmpty()) {
                                            enteredText = enteredText.dropLast(1)
                                        }
                                    }
                                    "C" -> enteredText = ""
                                    else -> {
                                        if (enteredText.length < 4) {
                                            enteredText += char
                                        }
                                        if (enteredText.length == 4) {
                                            // Auto action triggers verify
                                            val ok = viewModel.unlockApp(enteredText)
                                            if (!ok) {
                                                enteredText = ""
                                            }
                                        }
                                    }
                                }
                            },
                            colors = ButtonDefaults.buttonColors(
                                containerColor = if (char == "⌫" || char == "C") Color(0x3349454F) else Color(0xFF353439),
                                contentColor = Color.White
                            ),
                            elevation = ButtonDefaults.buttonElevation(defaultElevation = 2.dp),
                            modifier = Modifier
                                .weight(1f)
                                .height(60.dp),
                            shape = RoundedCornerShape(12.dp)
                        ) {
                            Text(
                                text = char,
                                fontSize = 20.sp,
                                fontWeight = FontWeight.Bold,
                                fontFamily = FontFamily.Monospace
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun SecureDashboard(viewModel: CloudViewModel) {
    var activeRoleByTab by remember { mutableStateOf(0) } // 0 = Phone Server Core, 1 = Wear OS watch Client
    val settings by viewModel.settings.collectAsStateWithLifecycle()

    Column(modifier = Modifier.fillMaxSize()) {
        // App Header Banner
        Surface(
            color = Color(0xFF1A1C1E),
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(vertical = 14.dp, horizontal = 18.dp)
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            Icon(
                                imageVector = if (settings.isE2eeEnabled) Icons.Filled.Security else Icons.Filled.CloudSync,
                                contentDescription = "Shield",
                                tint = if (settings.isE2eeEnabled) Color(0xFF00FF66) else Color(0xFFD0BCFF),
                                modifier = Modifier.size(20.dp)
                            )
                            Text(
                                text = "NUBE COOPERATIVA WEAR OS",
                                color = Color.White,
                                fontSize = 14.sp,
                                fontWeight = FontWeight.Black,
                                letterSpacing = 1.sp
                            )
                        }
                        Text(
                            text = "Teléfono como nube local • Cifrado AES-256 E2EE",
                            color = Color(0xFF939099),
                            fontSize = 11.sp
                        )
                    }

                    if (settings.isPinEnabled) {
                        IconButton(
                            onClick = { viewModel.lockApp() },
                            colors = IconButtonDefaults.iconButtonColors(
                                containerColor = Color(0xFF381E72)
                            ),
                            modifier = Modifier.size(36.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Default.Lock,
                                contentDescription = "Bloquear",
                                tint = Color(0xFFD0BCFF),
                                modifier = Modifier.size(18.dp)
                            )
                        }
                    }
                }
            }
        }

        // Custom Navigation Switch
        TabRow(
            selectedTabIndex = activeRoleByTab,
            containerColor = Color(0xFF211F26),
            contentColor = Color(0xFFD0BCFF),
            indicator = { tabPositions ->
                TabRowDefaults.Indicator(
                    modifier = Modifier.tabIndicatorOffset(tabPositions[activeRoleByTab]),
                    color = Color(0xFFD0BCFF)
                )
            }
        ) {
            val phoneColor = if (activeRoleByTab == 0) Color(0xFFD0BCFF) else Color(0xFF939099)
            Tab(
                selected = activeRoleByTab == 0,
                onClick = { activeRoleByTab = 0 },
                modifier = Modifier.height(48.dp)
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Icon(imageVector = Icons.Default.PhoneAndroid, contentDescription = "Phone", tint = phoneColor)
                    Text(text = "Teléfono Nube Host", fontWeight = FontWeight.Bold, fontSize = 13.sp, color = phoneColor)
                }
            }
            val watchColor = if (activeRoleByTab == 1) Color(0xFFD0BCFF) else Color(0xFF939099)
            Tab(
                selected = activeRoleByTab == 1,
                onClick = { activeRoleByTab = 1 },
                modifier = Modifier.height(48.dp)
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Icon(imageVector = Icons.Rounded.Watch, contentDescription = "WearOS", tint = watchColor)
                    Text(text = "Reloj Wear OS", fontWeight = FontWeight.Bold, fontSize = 13.sp, color = watchColor)
                }
            }
        }

        // Active Viewport rendering
        Box(
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth()
        ) {
            when (activeRoleByTab) {
                0 -> PhoneNubeServerView(viewModel = viewModel)
                1 -> WearOsSmartwatchClientView(viewModel = viewModel)
            }
        }
    }

    // Floating Stream player handler
    val streamingFile by viewModel.selectedFileForStream.collectAsStateWithLifecycle()
    if (streamingFile != null) {
        StreamingMediaOverlayDialog(
            file = streamingFile!!,
            viewModel = viewModel
        )
    }
}

/**
 * Main panel representing the SmartPhone acting as Cloud Storage for the watch.
 */
@Composable
fun PhoneNubeServerView(viewModel: CloudViewModel) {
    val files by viewModel.allFiles.collectAsStateWithLifecycle()
    val settings by viewModel.settings.collectAsStateWithLifecycle()
    val logs by viewModel.syncLogs.collectAsStateWithLifecycle()

    var showPinDialog by remember { mutableStateOf(false) }

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .padding(horizontal = 16.dp),
        contentPadding = PaddingValues(top = 16.dp, bottom = 32.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        // Core Statistics Stats Row
        item {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(Color(0xFF2D2F31), RoundedCornerShape(16.dp))
                    .border(1.dp, Color(0x4D49454F), RoundedCornerShape(16.dp))
                    .padding(16.dp)
            ) {
                Text(
                    text = "Estado General de la Nube",
                    color = Color.White,
                    fontWeight = FontWeight.Bold,
                    fontSize = 15.sp,
                    modifier = Modifier.padding(bottom = 12.dp)
                )

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    CardStatItem(
                        title = "Espacio Local",
                        value = "4.2 GB",
                        sub = "En Wear OS",
                        modifier = Modifier.weight(1f),
                        color = Color(0xFF00E676),
                        icon = Icons.Default.CloudDone
                    )
                    CardStatItem(
                        title = "Nube Teléfono",
                        value = formatFileSize(files.fold(0L) { acc, f -> acc + f.size }),
                        sub = "${files.size} archivos",
                        modifier = Modifier.weight(1f),
                        color = Color(0xFFD0BCFF),
                        icon = Icons.Default.CloudSync
                    )
                }
            }
        }

        // Host security and cryptographic E2EE config panel
        item {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(Color(0xFF2D2F31), RoundedCornerShape(16.dp))
                    .border(1.dp, Color(0x4D49454F), RoundedCornerShape(16.dp))
                    .padding(16.dp)
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier.padding(bottom = 12.dp)
                ) {
                    Icon(imageVector = Icons.Default.Security, contentDescription = "", tint = Color(0xFFD0BCFF))
                    Text(
                        text = "Configuración de Seguridad y Cifrado",
                        color = Color.White,
                        fontWeight = FontWeight.Bold,
                        fontSize = 15.sp
                    )
                }

                Divider(color = Color(0x3349454F), modifier = Modifier.padding(bottom = 12.dp))

                // E2EE Switch
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "Cifrado Extremo a Extremo (E2EE)",
                            color = Color.White,
                            fontSize = 13.sp,
                            fontWeight = FontWeight.SemiBold
                        )
                        Text(
                            text = "Encripta fotos/videos simétricamente antes de transferir mediante AES-256.",
                            color = Color(0xFF939099),
                            fontSize = 11.sp
                        )
                    }
                    Switch(
                        checked = settings.isE2eeEnabled,
                        onCheckedChange = { viewModel.toggleE2ee(it) },
                        colors = SwitchDefaults.colors(
                            checkedThumbColor = Color(0xFF00E676),
                            checkedTrackColor = Color(0xFF1B5E20)
                        )
                    )
                }

                Spacer(modifier = Modifier.height(16.dp))

                // Programmable security PIN setup row
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "Bloqueo por Código PIN",
                            color = Color.White,
                            fontSize = 13.sp,
                            fontWeight = FontWeight.SemiBold
                        )
                        val subtitleText = if (settings.isPinEnabled) {
                            "Activo • PIN actual: **${settings.securityPin}**"
                        } else {
                            "Inactivo • Protege el almacén al abrir la nube."
                        }
                        Text(
                            text = subtitleText,
                            color = if (settings.isPinEnabled) Color(0xFFD0BCFF) else Color(0xFF939099),
                            fontSize = 11.sp
                        )
                    }
                    Button(
                        onClick = { showPinDialog = true },
                        colors = ButtonDefaults.buttonColors(
                            containerColor = if (settings.isPinEnabled) Color(0xFF381E72) else Color(0xFFD0BCFF),
                            contentColor = if (settings.isPinEnabled) Color(0xFFD0BCFF) else Color(0xFF381E72)
                        ),
                        shape = RoundedCornerShape(8.dp),
                        contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp)
                    ) {
                        Text(
                            text = if (settings.isPinEnabled) "Editar PIN" else "Configurar",
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Bold
                        )
                    }
                }
            }
        }

        // Automatic synchronization settings
        item {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(Color(0xFF2D2F31), RoundedCornerShape(16.dp))
                    .border(1.dp, Color(0x4D49454F), RoundedCornerShape(16.dp))
                    .padding(16.dp)
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier.padding(bottom = 12.dp)
                ) {
                    Icon(imageVector = Icons.Default.Sync, contentDescription = "", tint = Color(0xFF00E676))
                    Text(
                        text = "Canales de Sincronización Automática",
                        color = Color.White,
                        fontWeight = FontWeight.Bold,
                        fontSize = 15.sp
                    )
                }

                Divider(color = Color(0x3349454F), modifier = Modifier.padding(bottom = 12.dp))

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "Auto-sincronizar Wear OS",
                            color = Color.White,
                            fontSize = 13.sp,
                            fontWeight = FontWeight.SemiBold
                        )
                        Text(
                            text = "Sincroniza archivos en segundo plano de manera automática.",
                            color = Color(0xFF939099),
                            fontSize = 11.sp
                        )
                    }
                    Switch(
                        checked = settings.autoSyncEnabled,
                        onCheckedChange = { viewModel.toggleAutoSync(it) },
                        colors = SwitchDefaults.colors(
                            checkedThumbColor = Color(0xFF00E676),
                            checkedTrackColor = Color(0xFF1B5E20)
                        )
                    )
                }

                Spacer(modifier = Modifier.height(14.dp))

                Text(
                    text = "Sincronizar mediante:",
                    color = Color.White,
                    fontSize = 12.sp,
                    fontWeight = FontWeight.SemiBold,
                    modifier = Modifier.padding(bottom = 6.dp)
                )

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(16.dp)
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier.clickable {
                            viewModel.updateSyncPreferences(!settings.syncViaWifi, settings.syncViaBluetooth)
                        }
                    ) {
                        Checkbox(
                            checked = settings.syncViaWifi,
                            onCheckedChange = { viewModel.updateSyncPreferences(it, settings.syncViaBluetooth) },
                            colors = CheckboxDefaults.colors(
                                checkedColor = Color(0xFFD0BCFF),
                                checkmarkColor = Color(0xFF381E72)
                            )
                        )
                        Text(text = "Wi-Fi local", color = Color.White, fontSize = 12.sp)
                    }

                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier.clickable {
                            viewModel.updateSyncPreferences(settings.syncViaWifi, !settings.syncViaBluetooth)
                        }
                    ) {
                        Checkbox(
                            checked = settings.syncViaBluetooth,
                            onCheckedChange = { viewModel.updateSyncPreferences(settings.syncViaWifi, it) },
                            colors = CheckboxDefaults.colors(
                                checkedColor = Color(0xFFD0BCFF),
                                checkmarkColor = Color(0xFF381E72)
                            )
                        )
                        Text(text = "Bluetooth BLE", color = Color.White, fontSize = 12.sp)
                    }
                }
            }
        }

        // Section header for Cloud Directories
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "Archivos del Reloj en la Nube (${files.size})",
                    color = Color.White,
                    fontWeight = FontWeight.Bold,
                    fontSize = 16.sp
                )

                if (files.isNotEmpty()) {
                    TextButton(
                        onClick = { viewModel.clearCloudStorage() },
                        colors = ButtonDefaults.textButtonColors(contentColor = Color(0xFFFF5252))
                    ) {
                        Icon(imageVector = Icons.Default.Delete, contentDescription = "", modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(4.dp))
                        Text(text = "Vaciar todo", fontSize = 12.sp)
                    }
                }
            }
        }

        // Cloud items vertical list query
        if (files.isEmpty()) {
            item {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(24.dp)
                        .background(Color(0xFF2D2F31), RoundedCornerShape(12.dp))
                        .border(1.dp, Color(0x4D49454F), RoundedCornerShape(12.dp))
                        .padding(32.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Icon(
                            imageVector = Icons.Outlined.CloudSync,
                            contentDescription = "Vacio",
                            tint = Color(0xFF939099),
                            modifier = Modifier.size(48.dp)
                        )
                        Spacer(modifier = Modifier.height(12.dp))
                        Text(
                            text = "Nube de Wear OS sin archivos",
                            color = Color.White,
                            fontWeight = FontWeight.Bold,
                            fontSize = 14.sp
                        )
                        Spacer(modifier = Modifier.height(4.dp))
                        Text(
                            text = "Sincroniza tus fotos o videos desde la pestaña del reloj para ocupar este espacio local.",
                            color = Color(0xFF939099),
                            fontSize = 11.sp,
                            textAlign = TextAlign.Center
                        )
                    }
                }
            }
        } else {
            items(files, key = { it.id }) { file ->
                CloudFileItem(
                    file = file,
                    onStreamClick = { viewModel.startStreaming(file) },
                    onDeleteClick = { viewModel.deleteCloudFile(file.id) }
                )
            }
        }

        // Audit sync logs header
        item {
            Text(
                text = "Historial de Emparejamiento y Sincronizaciones",
                color = Color.White,
                fontWeight = FontWeight.Bold,
                fontSize = 16.sp,
                modifier = Modifier.padding(top = 12.dp)
            )
        }

        // Synchronize activity log query
        if (logs.isEmpty()) {
            item {
                Text(
                    text = "Aún no se han registrado eventos de sincronización.",
                    color = Color.Gray,
                    fontSize = 12.sp,
                    modifier = Modifier.padding(vertical = 8.dp)
                )
            }
        } else {
            items(logs) { log ->
                SyncLogItem(log = log)
            }
            item {
                TextButton(
                    onClick = { viewModel.clearSyncHistory() },
                    colors = ButtonDefaults.textButtonColors(contentColor = Color.Gray),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(text = "Limpiar historial de registros", fontSize = 11.sp)
                }
            }
        }
    }

    // Interactive custom popup dialogue to configure the secure access code/PIN
    if (showPinDialog) {
        Dialog(onDismissRequest = { showPinDialog = false }) {
            Surface(
                modifier = Modifier.width(300.dp),
                shape = RoundedCornerShape(16.dp),
                color = Color(0xFF2D2F31),
                tonalElevation = 8.dp
            ) {
                var pinCode by remember { mutableStateOf("") }
                var statusError by remember { mutableStateOf<String?>(null) }

                Column(
                    modifier = Modifier.padding(20.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Icon(
                        imageVector = Icons.Default.Lock,
                        contentDescription = "",
                        tint = Color(0xFFD0BCFF),
                        modifier = Modifier.size(36.dp)
                    )
                    Spacer(modifier = Modifier.height(8.dp))
                    Text(
                        text = "Configurar PIN de Seguridad",
                        color = Color.White,
                        fontWeight = FontWeight.Bold,
                        fontSize = 16.sp
                    )
                    Spacer(modifier = Modifier.height(4.dp))
                    Text(
                        text = "El PIN debe tener exactamente 4 dígitos para proteger toda la información.",
                        color = Color(0xFF939099),
                        fontSize = 11.sp,
                        textAlign = TextAlign.Center
                    )

                    Spacer(modifier = Modifier.height(16.dp))

                    TextField(
                        value = pinCode,
                        onValueChange = { input ->
                            if (input.all { it.isDigit() } && input.length <= 4) {
                                pinCode = input
                            }
                        },
                        colors = TextFieldDefaults.colors(
                            focusedTextColor = Color.White,
                            unfocusedTextColor = Color.White,
                            focusedContainerColor = Color(0xFF1A1C1E),
                            unfocusedContainerColor = Color(0xFF1A1C1E),
                            focusedIndicatorColor = Color(0xFFD0BCFF)
                        ),
                        placeholder = { Text("Escriba su PIN", fontSize = 13.sp) },
                        visualTransformation = PasswordVisualTransformation(),
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth(),
                        textStyle = FontFamily.Monospace.let { LocalTextStyle.current.copy(fontFamily = it, textAlign = TextAlign.Center, fontSize = 18.sp) }
                    )

                    if (statusError != null) {
                        Text(
                            text = statusError!!,
                            color = Color.Red,
                            fontSize = 11.sp,
                            modifier = Modifier.padding(top = 8.dp)
                        )
                    }

                    Spacer(modifier = Modifier.height(24.dp))

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        if (settings.isPinEnabled) {
                            TextButton(
                                onClick = {
                                    viewModel.configurePin("", enable = false)
                                    showPinDialog = false
                                },
                                colors = ButtonDefaults.textButtonColors(contentColor = Color.Red)
                            ) {
                                Text("Desactivar", fontSize = 12.sp)
                            }
                        }

                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            TextButton(onClick = { showPinDialog = false }) {
                                Text("Cancelar", color = Color(0xFF939099), fontSize = 12.sp)
                            }
                            Button(
                                onClick = {
                                    if (pinCode.length == 4) {
                                        viewModel.configurePin(pinCode, enable = true)
                                        showPinDialog = false
                                    } else {
                                        statusError = "Debe tener 4 dígitos exactos."
                                    }
                                },
                                colors = ButtonDefaults.buttonColors(containerColor = Color(0xFFD0BCFF), contentColor = Color(0xFF381E72))
                            ) {
                                Text("Guardar", fontSize = 12.sp, fontWeight = FontWeight.Bold)
                            }
                        }
                    }
                }
            }
        }
    }
}

/**
 * Highly interactive viewport simulating the Wear OS smartwatch circular hardware device on-screen.
 */
@Composable
fun WearOsSmartwatchClientView(viewModel: CloudViewModel) {
    val files by viewModel.allFiles.collectAsStateWithLifecycle()
    val isSyncing by viewModel.isSyncing.collectAsStateWithLifecycle()
    val syncProgress by viewModel.syncProgress.collectAsStateWithLifecycle()
    val syncingFileName by viewModel.syncingFile.collectAsStateWithLifecycle()
    val activeSyncType by viewModel.activeSyncType.collectAsStateWithLifecycle()
    val settings by viewModel.settings.collectAsStateWithLifecycle()

    var selectedMediaTabOnWatch by remember { mutableStateOf(false) } // False = Menu / Capture, True = Read remote cloud index
    var watchNetworkPreferenceWifi by remember { mutableStateOf(true) } // True = Wi-Fi connection simulated, False = Bluetooth local link

    val infiniteRotation = rememberInfiniteTransition(label = "rotate")
    val rotationAngle by infiniteRotation.animateFloat(
        initialValue = 0f,
        targetValue = 360f,
        animationSpec = infiniteRepeatable(
            animation = tween(2000, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "rotation"
    )

    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(16.dp)
            .verticalScroll(rememberScrollState()),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Top
    ) {
        Text(
            text = "Simulador de Dispositivo Wear OS",
            color = Color.White,
            fontWeight = FontWeight.Bold,
            fontSize = 16.sp,
            modifier = Modifier.padding(bottom = 2.dp)
        )
        Text(
            text = "Sincronice o transmita fotos y videos directamente desde la muñeca",
            color = Color.Gray,
            fontSize = 11.sp,
            textAlign = TextAlign.Center,
            modifier = Modifier.padding(bottom = 16.dp)
        )

        // Physical-looking circular bezel container matching genuine Smartwatch forms
        Box(
            modifier = Modifier
                .size(290.dp)
                .background(Color(0xFF353439), CircleShape)
                .border(6.dp, Color(0xFF49454F), CircleShape)
                .border(1.dp, Color(0xFFD0BCFF), CircleShape)
                .padding(12.dp)
                .clip(CircleShape)
                .background(Color(0xFF1A1C1E)),
            contentAlignment = Alignment.Center
        ) {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(horizontal = 14.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.SpaceBetween
            ) {
                // Watch Mini Status Info
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(top = 14.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "10:10",
                        color = Color.White,
                        fontSize = 10.sp,
                        fontWeight = FontWeight.Bold,
                        fontFamily = FontFamily.Monospace,
                        modifier = Modifier.padding(start = 12.dp)
                    )

                    Row(
                        horizontalArrangement = Arrangement.spacedBy(4.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier.padding(end = 12.dp)
                    ) {
                        Icon(
                            imageVector = if (watchNetworkPreferenceWifi) Icons.Default.Wifi else Icons.Default.Bluetooth,
                            contentDescription = "",
                            tint = Color(0xFF00E676),
                            modifier = Modifier.size(11.dp)
                        )
                        Text(
                            text = "98%",
                            color = Color.White,
                            fontSize = 10.sp,
                            fontWeight = FontWeight.Bold,
                            fontFamily = FontFamily.Monospace
                        )
                    }
                }

                // Scrollable Viewport within the circular bounds
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxWidth()
                        .padding(vertical = 4.dp),
                    contentAlignment = Alignment.Center
                ) {
                    if (isSyncing) {
                        // Sync animation
                        Column(
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.Center,
                            modifier = Modifier.fillMaxSize()
                        ) {
                            Icon(
                                imageVector = Icons.Default.Sync,
                                contentDescription = "",
                                tint = Color(0xFFD0BCFF),
                                modifier = Modifier
                                    .size(36.dp)
                                    .rotate(rotationAngle)
                            )
                            Spacer(modifier = Modifier.height(10.dp))
                            Text(
                                text = "E2EE Sincronizando...",
                                color = Color.White,
                                fontWeight = FontWeight.Bold,
                                fontSize = 11.sp
                            )
                            Spacer(modifier = Modifier.height(4.dp))
                            LinearProgressIndicator(
                                progress = syncProgress,
                                color = Color(0xFF00E676),
                                trackColor = Color(0x33FFFFFF),
                                modifier = Modifier
                                    .width(100.dp)
                                    .height(4.dp)
                                    .clip(RoundedCornerShape(2.dp))
                            )
                            Spacer(modifier = Modifier.height(4.dp))
                            Text(
                                text = syncingFileName,
                                color = Color(0xFF939099),
                                fontSize = 9.sp,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                textAlign = TextAlign.Center,
                                modifier = Modifier.padding(horizontal = 8.dp)
                            )
                        }
                    } else if (selectedMediaTabOnWatch) {
                        // Watch Media Browser view ("Consumir almacenamiento: 0 MB")
                        Column(
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.Top,
                            modifier = Modifier
                                .fillMaxSize()
                                .verticalScroll(rememberScrollState())
                                .padding(vertical = 4.dp)
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                modifier = Modifier.clickable { selectedMediaTabOnWatch = false }
                            ) {
                                Icon(
                                    imageVector = Icons.Default.ArrowLeft,
                                    contentDescription = "",
                                    tint = Color(0xFFD0BCFF),
                                    modifier = Modifier.size(16.dp)
                                )
                                Text(
                                    text = "Menú Principal",
                                    color = Color(0xFFD0BCFF),
                                    fontSize = 10.sp,
                                    fontWeight = FontWeight.Bold
                                )
                            }

                            Text(
                                text = "NUBE EN RELOJ (0 MB)",
                                color = Color.White,
                                fontWeight = FontWeight.Bold,
                                fontSize = 9.sp,
                                modifier = Modifier.padding(vertical = 4.dp)
                            )

                            if (files.isEmpty()) {
                                Text(
                                    text = "Sin archivos en la nube",
                                    color = Color(0xFF939099),
                                    fontSize = 11.sp,
                                    textAlign = TextAlign.Center,
                                    modifier = Modifier.padding(top = 12.dp)
                                )
                            } else {
                                files.forEach { file ->
                                    Button(
                                        onClick = { viewModel.startStreaming(file) },
                                        colors = ButtonDefaults.buttonColors(
                                            containerColor = Color(0x1FD0BCFF),
                                            contentColor = Color.White
                                        ),
                                        shape = RoundedCornerShape(8.dp),
                                        contentPadding = PaddingValues(horizontal = 8.dp, vertical = 2.dp),
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .padding(vertical = 2.dp)
                                    ) {
                                        Row(
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.Start,
                                            modifier = Modifier.fillMaxWidth()
                                        ) {
                                            Icon(
                                                imageVector = if (file.type == "IMAGE") Icons.Default.Photo else Icons.Default.PlayArrow,
                                                contentDescription = "",
                                                tint = Color(0xFF00E676),
                                                modifier = Modifier.size(12.dp)
                                            )
                                            Spacer(modifier = Modifier.width(4.dp))
                                            Text(
                                                text = file.name,
                                                fontSize = 9.sp,
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    } else {
                        // Watch main menu options client-side
                        Column(
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.Top,
                            modifier = Modifier
                                .fillMaxSize()
                                .verticalScroll(rememberScrollState())
                        ) {
                            Text(
                                text = "Nube Wear E2EE",
                                color = Color.White,
                                fontWeight = FontWeight.Bold,
                                fontSize = 12.sp,
                                modifier = Modifier.padding(top = 2.dp, bottom = 4.dp)
                            )

                            // Quick sync link toggler
                            Row(
                                modifier = Modifier
                                    .background(Color(0x15FFFFFF), RoundedCornerShape(8.dp))
                                    .padding(vertical = 2.dp, horizontal = 6.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                Text(text = "Ruta:", color = Color(0xFF939099), fontSize = 8.sp)
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    modifier = Modifier.clickable { watchNetworkPreferenceWifi = true }
                                ) {
                                    RadioButton(
                                        selected = watchNetworkPreferenceWifi,
                                        onClick = { watchNetworkPreferenceWifi = true },
                                        colors = RadioButtonDefaults.colors(selectedColor = Color(0xFFD0BCFF)),
                                        modifier = Modifier.size(16.dp)
                                    )
                                    Text(
                                        text = "WiFi",
                                        color = if (watchNetworkPreferenceWifi) Color.White else Color(0xFF939099),
                                        fontSize = 8.sp
                                    )
                                }
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    modifier = Modifier.clickable { watchNetworkPreferenceWifi = false }
                                ) {
                                    RadioButton(
                                        selected = !watchNetworkPreferenceWifi,
                                        onClick = { watchNetworkPreferenceWifi = false },
                                        colors = RadioButtonDefaults.colors(selectedColor = Color(0xFFD0BCFF)),
                                        modifier = Modifier.size(16.dp)
                                    )
                                    Text(
                                        text = "BLE",
                                        color = if (!watchNetworkPreferenceWifi) Color.White else Color(0xFF939099),
                                        fontSize = 8.sp
                                    )
                                }
                            }

                            Spacer(modifier = Modifier.height(6.dp))

                            // Sync Action Trigger Task
                            Button(
                                onClick = {
                                    val mode = if (watchNetworkPreferenceWifi) "Wi-Fi" else "Bluetooth"
                                    viewModel.triggerWearOSSync(mode)
                                },
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = Color(0xFFD0BCFF),
                                    contentColor = Color(0xFF381E72)
                                ),
                                shape = RoundedCornerShape(12.dp),
                                contentPadding = PaddingValues(vertical = 4.dp, horizontal = 6.dp),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(30.dp)
                            ) {
                                Text(
                                    text = "Sincronizar Reloj",
                                    fontSize = 10.sp,
                                    fontWeight = FontWeight.Bold
                                )
                            }

                            Spacer(modifier = Modifier.height(4.dp))

                            // Watch local Instant capture
                            Button(
                                onClick = {
                                    val mode = if (watchNetworkPreferenceWifi) "Wi-Fi" else "Bluetooth"
                                    viewModel.capturePhotoOnWearOS(mode)
                                },
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = Color(0xFF00E676),
                                    contentColor = Color.Black
                                ),
                                shape = RoundedCornerShape(12.dp),
                                contentPadding = PaddingValues(vertical = 4.dp, horizontal = 6.dp),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(30.dp)
                            ) {
                                Text(
                                    text = "Captura Rápida",
                                    fontSize = 10.sp,
                                    fontWeight = FontWeight.Bold
                                )
                            }

                            Spacer(modifier = Modifier.height(4.dp))

                            // Explore Remote files from the wrist button
                            Button(
                                onClick = { selectedMediaTabOnWatch = true },
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = Color(0x33FFFFFF),
                                    contentColor = Color.White
                                ),
                                shape = RoundedCornerShape(12.dp),
                                contentPadding = PaddingValues(vertical = 4.dp, horizontal = 6.dp),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(30.dp)
                            ) {
                                Text(
                                    text = "Nube Remota (${files.size})",
                                    fontSize = 10.sp,
                                    fontWeight = FontWeight.Bold
                                )
                            }
                        }
                    }
                }

                // Bezel design circle logo spacer
                Text(
                    text = "Wear OS Secure",
                    color = Color(0xFF49454F),
                    fontSize = 9.sp,
                    fontWeight = FontWeight.Bold,
                    modifier = Modifier.padding(bottom = 12.dp)
                )
            }
        }
        
        Spacer(modifier = Modifier.height(16.dp))
        
        // Manual tip instructing how sync process behaves
        Card(
            colors = CardDefaults.cardColors(containerColor = Color(0xFF2D2F31)),
            border = BorderStroke(1.dp, Color(0x4D49454F)),
            shape = RoundedCornerShape(12.dp),
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(modifier = Modifier.padding(14.dp)) {
                Text(
                    text = "💡 Entendiendo el flujo de sincronización:",
                    color = Color.White,
                    fontWeight = FontWeight.Bold,
                    fontSize = 13.sp,
                    modifier = Modifier.padding(bottom = 6.dp)
                )
                Text(
                    text = "• Al presionar 'Sincronizar Reloj' se simula la extracción automática cifrada de fotos y videos tomadas por sensores del reloj Wear OS hacia el teléfono.\n" +
                           "• Al presionar 'Captura Rápida' se toma una foto instantánea en el reloj y se envía directamente a la nube móvil.\n" +
                           "• El almacenamiento local del Wear OS queda libre (0 MB), operando toda la visualización de manera remota compartida.",
                    color = Color.LightGray,
                    fontSize = 11.sp,
                    lineHeight = 16.sp
                )
            }
        }
    }
}

/**
 * Custom Cloud item list row representation.
 */
@Composable
fun CloudFileItem(
    file: CloudFile,
    onStreamClick: () -> Unit,
    onDeleteClick: () -> Unit
) {
    Card(
        shape = RoundedCornerShape(12.dp),
        colors = CardDefaults.cardColors(containerColor = Color(0xFF2D2F31)),
        border = BorderStroke(1.dp, Color(0x4D49454F)),
        modifier = Modifier.fillMaxWidth()
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(12.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            // Simulated Thumbnail icon box with dynamic formatting helper
            Box(
                modifier = Modifier
                    .size(46.dp)
                    .background(Color(0xFF1A1C1E), RoundedCornerShape(8.dp))
                    .border(1.dp, Color(0x4D49454F), RoundedCornerShape(8.dp)),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = if (file.type == "IMAGE") Icons.Default.Photo else Icons.Default.PlayArrow,
                    tint = if (file.type == "IMAGE") Color(0xFF00E676) else Color(0xFFD0BCFF),
                    contentDescription = "",
                    modifier = Modifier.size(24.dp)
                )
            }

            Spacer(modifier = Modifier.width(12.dp))

            // File Info
            Column(modifier = Modifier.weight(1f)) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                    Text(
                        text = file.name,
                        color = Color.White,
                        fontSize = 13.sp,
                        fontWeight = FontWeight.Bold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    if (file.isEncrypted) {
                        Icon(
                            imageVector = Icons.Default.Lock,
                            contentDescription = "Cifrado",
                            tint = Color(0xFFD0BCFF),
                            modifier = Modifier.size(12.dp)
                        )
                    }
                }

                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier.padding(top = 2.dp)
                ) {
                    Text(
                        text = formatFileSize(file.size),
                        color = Color(0xFF939099),
                        fontSize = 11.sp
                    )
                    Text(
                        text = "•",
                        color = Color(0xFF49454F),
                        fontSize = 11.sp
                    )
                    // Connection logo indicator
                    Icon(
                        imageVector = if (file.syncMethod == "Wi-Fi") Icons.Default.Wifi else Icons.Default.Bluetooth,
                        contentDescription = "",
                        tint = Color(0xFF939099),
                        modifier = Modifier.size(10.dp)
                    )
                    Text(
                        text = file.syncMethod,
                        color = Color(0xFF939099),
                        fontSize = 11.sp
                    )
                }
            }

            // CTA action group
            Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                // Play stream button
                IconButton(
                    onClick = onStreamClick,
                    colors = IconButtonDefaults.iconButtonColors(containerColor = Color(0x1F00E676))
                ) {
                    Icon(
                        imageVector = Icons.Default.Visibility,
                        contentDescription = "Visualizar",
                        tint = Color(0xFF00E676),
                        modifier = Modifier.size(16.dp)
                    )
                }

                // Delete file button
                IconButton(
                    onClick = onDeleteClick,
                    colors = IconButtonDefaults.iconButtonColors(containerColor = Color(0x1AFF5252))
                ) {
                    Icon(
                        imageVector = Icons.Default.Delete,
                        contentDescription = "Borrar",
                        tint = Color(0xFFFF5252),
                        modifier = Modifier.size(16.dp)
                    )
                }
            }
        }
    }
}

/**
 * Logger list row representation of previous sync processes.
 */
@Composable
fun SyncLogItem(log: SyncLog) {
    val formatter = remember { SimpleDateFormat("dd/MM/yyyy HH:mm:ss", Locale.getDefault()) }
    val formattedDate = remember(log.timestamp) { formatter.format(Date(log.timestamp)) }

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .background(Color(0xFF2D2F31), RoundedCornerShape(8.dp))
            .border(1.dp, Color(0x4D49454F), RoundedCornerShape(8.dp))
            .padding(10.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                Icon(
                    imageVector = if (log.connectionType == "Wi-Fi") Icons.Default.Wifi else if (log.connectionType == "Bluetooth") Icons.Default.Bluetooth else Icons.Default.Settings,
                    contentDescription = "",
                    tint = Color(0xFFD0BCFF),
                    modifier = Modifier.size(12.dp)
                )
                Text(
                    text = "${log.connectionType} Sync",
                    color = Color.White,
                    fontWeight = FontWeight.Bold,
                    fontSize = 12.sp
                )
            }

            Text(
                text = formattedDate,
                color = Color(0xFF939099),
                fontSize = 10.sp
            )
        }

        Spacer(modifier = Modifier.height(4.dp))

        Text(
            text = log.details,
            color = Color(0xFF939099),
            fontSize = 11.sp,
            lineHeight = 15.sp
        )

        Row(
            modifier = Modifier.fillMaxWidth().padding(top = 4.dp),
            horizontalArrangement = Arrangement.End
        ) {
            Box(
                modifier = Modifier
                    .background(
                        if (log.status == "SUCCESS") Color(0x3300FF66) else Color(0x33FF5252),
                        RoundedCornerShape(4.dp)
                    )
                    .padding(horizontal = 6.dp, vertical = 2.dp)
            ) {
                Text(
                    text = if (log.status == "SUCCESS") "ÉXITO" else "FALLIDO",
                    color = if (log.status == "SUCCESS") Color(0xFF00FF66) else Color(0xFFFF5252),
                    fontSize = 9.sp,
                    fontWeight = FontWeight.Bold
                )
            }
        }
    }
}

/**
 * On-demand stream render card mockup container satisfying the requested streaming media viewer requirement.
 * Shows direct decrypting step based on customizable AES keys and highlights zero storage consumed client-side.
 */
@Composable
fun StreamingMediaOverlayDialog(
    file: CloudFile,
    viewModel: CloudViewModel
) {
    val isDecrypting by viewModel.isDecryptingStream.collectAsStateWithLifecycle()
    val textLabel by viewModel.decryptedContentLabel.collectAsStateWithLifecycle()
    val settings by viewModel.settings.collectAsStateWithLifecycle()

    Dialog(onDismissRequest = { viewModel.closeStreaming() }) {
        Surface(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp),
            shape = RoundedCornerShape(20.dp),
            color = Color(0xFF12141C),
            tonalElevation = 10.dp
        ) {
            Column(
                modifier = Modifier.padding(16.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                // Header of Streaming Player
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        Icon(
                            imageVector = if (file.type == "IMAGE") Icons.Default.Photo else Icons.Default.PlayArrow,
                            contentDescription = "",
                            tint = Color(0xFF00FF66),
                            modifier = Modifier.size(16.dp)
                        )
                        Text(
                            text = "Streaming Remoto",
                            color = Color.White,
                            fontWeight = FontWeight.Bold,
                            fontSize = 14.sp
                        )
                    }

                    IconButton(
                        onClick = { viewModel.closeStreaming() },
                        modifier = Modifier.size(24.dp)
                    ) {
                        Icon(imageVector = Icons.Default.Close, contentDescription = "Cerrar", tint = Color.LightGray)
                    }
                }

                Spacer(modifier = Modifier.height(12.dp))

                // High fidelity simulated media drawer viewport
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(180.dp)
                        .clip(RoundedCornerShape(12.dp))
                        .border(1.dp, Color(0xFF283250), RoundedCornerShape(12.dp)),
                    contentAlignment = Alignment.Center
                ) {
                    if (isDecrypting) {
                        // Cypher unlock progress loop is shown
                        Column(
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.Center,
                            modifier = Modifier
                                .fillMaxSize()
                                .background(Color(0xFF1A1C1E))
                        ) {
                            Text(
                                text = "TÚNEL E2EE ENCRIPTADO",
                                color = Color(0xFFD0BCFF),
                                fontWeight = FontWeight.Bold,
                                fontSize = 11.sp,
                                modifier = Modifier.padding(bottom = 6.dp)
                            )
                            CircularProgressIndicator(
                                color = Color(0xFFD0BCFF),
                                strokeWidth = 3.dp,
                                modifier = Modifier.size(32.dp)
                            )
                        }
                    } else {
                        // Graphic simulation of photos or videos
                        RenderMediaContent(
                            uri = file.uri,
                            isPlaybackActive = true
                        )
                    }
                }

                Spacer(modifier = Modifier.height(12.dp))

                // Metadata details
                Text(
                    text = file.name,
                    color = Color.White,
                    fontWeight = FontWeight.Bold,
                    fontSize = 14.sp,
                    textAlign = TextAlign.Center
                )

                Spacer(modifier = Modifier.height(4.dp))

                Text(
                    text = textLabel,
                    color = Color(0xFF939099),
                    fontSize = 11.sp,
                    textAlign = TextAlign.Center,
                    fontWeight = FontWeight.Medium,
                    modifier = Modifier.padding(horizontal = 8.dp)
                )

                Spacer(modifier = Modifier.height(16.dp))

                // Footprint Info Banner highlighting zero memory consumption client-side
                Surface(
                    color = Color(0x1F00E676),
                    shape = RoundedCornerShape(8.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.padding(10.dp),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                            Icon(
                                imageVector = Icons.Default.CloudDone,
                                contentDescription = "",
                                tint = Color(0xFF00E676),
                                modifier = Modifier.size(14.dp)
                            )
                            Text(
                                text = "Acceso Local Libre de Almacenamiento",
                                color = Color(0xFF00E676),
                                fontWeight = FontWeight.Bold,
                                fontSize = 11.sp
                            )
                        }
                        Text(
                            text = "Tamaño: ${formatFileSize(file.size)} • Espacio consumido en Wear OS: 0 bytes",
                            color = Color(0xFF939099),
                            fontSize = 10.sp,
                            modifier = Modifier.padding(top = 2.dp)
                        )
                    }
                }

                Spacer(modifier = Modifier.height(8.dp))
            }
        }
    }
}

/**
 * Metric Card UI Helper element
 */
@Composable
fun CardStatItem(
    title: String,
    value: String,
    sub: String,
    modifier: Modifier = Modifier,
    color: Color = Color.White,
    icon: androidx.compose.ui.graphics.vector.ImageVector
) {
    Card(
        colors = CardDefaults.cardColors(containerColor = Color(0xFF1A1C1E)),
        border = BorderStroke(1.dp, Color(0x4D49454F)),
        shape = RoundedCornerShape(12.dp),
        modifier = modifier
    ) {
        Column(modifier = Modifier.padding(12.dp)) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
                modifier = Modifier.fillMaxWidth()
            ) {
                Icon(
                    imageVector = icon,
                    contentDescription = "",
                    tint = color,
                    modifier = Modifier.size(18.dp)
                )
                Text(
                    text = title,
                    color = Color(0xFF939099),
                    fontSize = 10.sp,
                    fontWeight = FontWeight.SemiBold
                )
            }

            Spacer(modifier = Modifier.height(8.dp))

            Text(
                text = value,
                color = color,
                fontSize = 16.sp,
                fontWeight = FontWeight.Black
            )

            Text(
                text = sub,
                color = Color(0xFF939099),
                fontSize = 10.sp
            )
        }
    }
}

/**
 * Utility method to format file sizes in human readable metrics
 */
fun formatFileSize(bytes: Long): String {
    if (bytes <= 0) return "0 KB"
    return if (bytes < 1024 * 1024) {
        String.format(Locale.getDefault(), "%.1f KB", bytes / 1024.0)
    } else {
        String.format(Locale.getDefault(), "%.1f MB", bytes / (1024.0 * 1024.0))
    }
}



@Preview(showBackground = true)
@Composable
fun PreviewPasscode() {
    MyApplicationTheme {
        Box(modifier = Modifier.background(Color(0xFF1A1C1E))) {
            PasscodeLockScreen(
                viewModel = ViewModelProvider(LocalContext.current as ComponentActivity)[CloudViewModel::class.java],
                correctPin = "1234"
            )
        }
    }
}

