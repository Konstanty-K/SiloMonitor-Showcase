package com.kk.silomonitor.ui.screens

import android.Manifest
import android.graphics.Bitmap
import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.activity.result.launch
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.kk.silomonitor.data.DemoMcu
import com.kk.silomonitor.ui.components.McuBatteryPanel
import com.kk.silomonitor.ui.components.MinimalArrowBackIcon
import com.kk.silomonitor.ui.components.MinimalCameraIcon
import com.kk.silomonitor.ui.components.MinimalDevIcon
import com.kk.silomonitor.ui.components.MinimalGalleryIcon
import com.kk.silomonitor.ui.components.MinimalQrIcon
import com.kk.silomonitor.ui.components.MinimalSettingsIcon
import com.kk.silomonitor.ui.components.MinimalWarningIcon

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun DashboardScreen(
    locationName: String,
    mcus: List<DemoMcu>,
    isDevMode: Boolean,
    isOfflineMode: Boolean,
    onDevClick: () -> Unit,
    onSiloClick: (String) -> Unit,
    onBackClick: () -> Unit,
    onContextSettingsClick: () -> Unit,
    onEditMcuClick: (DemoMcu) -> Unit,
    onAddScannedMcu: (String) -> Unit,
    onRefreshData: () -> Unit
) {
    LaunchedEffect(Unit) {
        onRefreshData()
    }

    var showScanChoiceDialog by remember { mutableStateOf(false) }
    var mockScanResult by remember { mutableStateOf<String?>(null) }
    var showProdWarning by remember { mutableStateOf(false) }
    var isCameraActive by remember { mutableStateOf(false) }

    val dummyJson = """
        {
          "mcu_id": "KK_MCU_004",
          "auth_key": "v8m3x11",
          "model": "v1.2_MAX",
          "active_ports": [2, 3, 6, 7],
          "hw_type": "DS18B20"
        }
    """.trimIndent()

    val pickMediaLauncher = rememberLauncherForActivityResult(ActivityResultContracts.PickVisualMedia()) { uri: Uri? ->
        if (uri != null) {
            if (isDevMode) mockScanResult = dummyJson else showProdWarning = true
        }
    }

    val requestPermissionLauncher = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { isGranted: Boolean ->
        if (isGranted) {
            isCameraActive = true
        }
    }

    Scaffold(
        topBar = {
            TopAppBar(
                navigationIcon = { IconButton(onClick = onBackClick) { MinimalArrowBackIcon(color = MaterialTheme.colorScheme.onSurface) } },
                title = { Row(verticalAlignment = Alignment.CenterVertically) { Text("▲ ", color = MaterialTheme.colorScheme.primary, fontSize = 22.sp, modifier = Modifier.padding(bottom = 2.dp)); Text(locationName, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.onSurface) } },
                colors = TopAppBarDefaults.topAppBarColors(containerColor = MaterialTheme.colorScheme.surfaceVariant),
                actions = {
                    if (isDevMode) IconButton(onClick = onDevClick) { MinimalDevIcon(color = Color(0xFF72BD75)) }
                    IconButton(onClick = onContextSettingsClick) { MinimalSettingsIcon(color = MaterialTheme.colorScheme.onSurface) }
                }
            )
        },
        floatingActionButton = {
            FloatingActionButton(onClick = { showScanChoiceDialog = true }, containerColor = MaterialTheme.colorScheme.primary, contentColor = MaterialTheme.colorScheme.onPrimary) {
                MinimalQrIcon(color = MaterialTheme.colorScheme.onPrimary, modifier = Modifier.size(26.dp))
            }
        }
    ) { innerPadding ->
        LazyColumn(contentPadding = innerPadding, modifier = Modifier.padding(horizontal = 16.dp)) {
            if (isOfflineMode) {
                item {
                    Row(
                        modifier = Modifier.fillMaxWidth().padding(top = 8.dp, bottom = 16.dp),
                        horizontalArrangement = Arrangement.Center,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        MinimalWarningIcon(color = MaterialTheme.colorScheme.error, modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = "TRYB OFFLINE (Brak API) - Dane z pamięci",
                            color = MaterialTheme.colorScheme.error,
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Bold
                        )
                    }
                }
            }
            items(mcus) { mcu -> McuBatteryPanel(mcu = mcu, onSiloClick = onSiloClick, onEditMcuClick = { onEditMcuClick(mcu) }) }
        }

        if (showScanChoiceDialog) {
            AlertDialog(
                onDismissRequest = { showScanChoiceDialog = false },
                title = { Text("Zeskanuj kod QR urządzenia", fontSize = 18.sp, fontWeight = FontWeight.Bold) },
                text = {
                    Column(verticalArrangement = Arrangement.spacedBy(16.dp), modifier = Modifier.padding(vertical = 16.dp)) {
                        Row(modifier = Modifier.fillMaxWidth().clickable { requestPermissionLauncher.launch(Manifest.permission.CAMERA); showScanChoiceDialog = false }.padding(8.dp), verticalAlignment = Alignment.CenterVertically) {
                            MinimalCameraIcon(color = MaterialTheme.colorScheme.primary, modifier = Modifier.size(32.dp))
                            Spacer(modifier = Modifier.width(16.dp))
                            Text("Zrób zdjęcie", fontSize = 16.sp, fontWeight = FontWeight.Medium)
                        }
                        Row(modifier = Modifier.fillMaxWidth().clickable { pickMediaLauncher.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)); showScanChoiceDialog = false }.padding(8.dp), verticalAlignment = Alignment.CenterVertically) {
                            MinimalGalleryIcon(color = MaterialTheme.colorScheme.primary, modifier = Modifier.size(32.dp))
                            Spacer(modifier = Modifier.width(16.dp))
                            Text("Wybierz z galerii", fontSize = 16.sp, fontWeight = FontWeight.Medium)
                        }
                    }
                },
                confirmButton = { TextButton(onClick = { showScanChoiceDialog = false }) { Text("Anuluj", color = MaterialTheme.colorScheme.error) } }
            )
        }

        if (isCameraActive) {
            Dialog(
                onDismissRequest = { isCameraActive = false },
                properties = DialogProperties(usePlatformDefaultWidth = false)
            ) {
                Box(modifier = Modifier.fillMaxSize()) {
                    QrScannerScreen(
                        onQrCodeScanned = { qrResult ->
                            isCameraActive = false
                            mockScanResult = qrResult
                        }
                    )

                    IconButton(
                        onClick = { isCameraActive = false },
                        modifier = Modifier.align(Alignment.TopEnd).padding(16.dp)
                    ) {
                        Text("X", color = Color.White, fontSize = 24.sp, fontWeight = FontWeight.Bold)
                    }

                    Box(
                        modifier = Modifier
                            .align(Alignment.Center)
                            .size(250.dp)
                            .drawBehind {
                                drawRect(color = Color.Green, style = Stroke(width = 4f))
                            }
                    )
                }
            }
        }

        if (showProdWarning) {
            AlertDialog(
                onDismissRequest = { showProdWarning = false },
                title = { Text("Skaner w budowie", fontSize = 18.sp, fontWeight = FontWeight.Bold) },
                text = { Text("Włącz aparat klikając 'Zrób zdjęcie', aby zeskanować prawdziwy QR.") },
                confirmButton = { TextButton(onClick = { showProdWarning = false }) { Text("Rozumiem") } }
            )
        }

        if (mockScanResult != null) {
            AlertDialog(
                onDismissRequest = { mockScanResult = null },
                title = { Row(verticalAlignment = Alignment.CenterVertically) { MinimalQrIcon(color = MaterialTheme.colorScheme.primary, modifier = Modifier.size(24.dp)); Spacer(modifier = Modifier.width(8.dp)); Text("Zdekodowano QR", fontSize = 18.sp, fontWeight = FontWeight.Bold) } },
                text = {
                    Column {
                        Text("Rozpoznano nową baterię silosów:", fontSize = 14.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        Spacer(modifier = Modifier.height(12.dp))
                        Surface(color = MaterialTheme.colorScheme.surfaceVariant, shape = RoundedCornerShape(8.dp), modifier = Modifier.fillMaxWidth()) {
                            Text(text = mockScanResult!!, fontSize = 13.sp, fontFamily = FontFamily.Monospace, color = MaterialTheme.colorScheme.primary, modifier = Modifier.padding(12.dp))
                        }
                    }
                },
                confirmButton = {
                    Button(
                        onClick = {
                            onAddScannedMcu(mockScanResult!!)
                            mockScanResult = null
                        }
                    ) {
                        Text("Dodaj urządzenie", fontWeight = FontWeight.Bold)
                    }
                },
                dismissButton = { TextButton(onClick = { mockScanResult = null }) { Text("Odrzuć", color = MaterialTheme.colorScheme.error) } }
            )
        }
    }
}