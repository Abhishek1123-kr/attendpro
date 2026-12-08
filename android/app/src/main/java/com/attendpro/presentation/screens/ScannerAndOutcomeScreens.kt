package com.attendpro.presentation.screens

import android.Manifest
import android.content.pm.PackageManager
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.annotation.OptIn
import androidx.camera.core.Camera
import androidx.camera.core.CameraSelector
import androidx.camera.core.ExperimentalGetImage
import androidx.camera.core.ImageAnalysis
import androidx.camera.core.Preview
import androidx.camera.lifecycle.ProcessCameraProvider
import androidx.camera.view.PreviewView
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.core.content.ContextCompat
import androidx.lifecycle.compose.LocalLifecycleOwner
import com.attendpro.domain.model.LectureSessionItem
import com.attendpro.domain.model.LectureStatus
import com.attendpro.domain.model.ScanOutcome
import com.attendpro.domain.model.ScanResultModel
import com.attendpro.presentation.components.*
import com.attendpro.presentation.theme.*
import com.attendpro.presentation.viewmodel.AttendanceUiState
import com.google.mlkit.vision.barcode.BarcodeScannerOptions
import com.google.mlkit.vision.barcode.BarcodeScanning
import com.google.mlkit.vision.barcode.common.Barcode
import com.google.mlkit.vision.common.InputImage
import java.util.concurrent.Executors

@Composable
fun BarcodeScannerScreen(
    attState: AttendanceUiState,
    pendingCount: Int,
    onBack: () -> Unit,
    onSelectSession: (LectureSessionItem) -> Unit,
    onSubmitBarcode: (String) -> Unit,
    onSyncOffline: () -> Unit,
    onClearError: () -> Unit
) {
    val context = LocalContext.current
    var hasCameraPermission by remember {
        mutableStateOf(
            ContextCompat.checkSelfPermission(context, Manifest.permission.CAMERA) == PackageManager.PERMISSION_GRANTED
        )
    }
    val permissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { granted -> hasCameraPermission = granted }

    LaunchedEffect(Unit) {
        if (!hasCameraPermission) permissionLauncher.launch(Manifest.permission.CAMERA)
    }

    var torchEnabled by remember { mutableStateOf(false) }
    var boundCamera by remember { mutableStateOf<Camera?>(null) }
    var showManualDialog by remember { mutableStateOf(false) }
    var lastTriggeredCode by remember { mutableStateOf<String?>(null) }
    var lastTriggerMs by remember { mutableLongStateOf(0L) }

    val openSessions = attState.sessions.filter { it.status == LectureStatus.OPEN }
    val selectedSession = attState.selectedSession

    Scaffold(
        topBar = {
            AttendProTopBar(
                title = "ID Barcode Scanner",
                subtitle = selectedSession?.let { "${it.subjectCode} • ${it.className} ${it.division}" } ?: "No lecture selected",
                onBack = onBack,
                actions = {
                    if (boundCamera?.cameraInfo?.hasFlashUnit() == true) {
                        IconButton(onClick = {
                            torchEnabled = !torchEnabled
                            boundCamera?.cameraControl?.enableTorch(torchEnabled)
                        }) {
                            Icon(
                                if (torchEnabled) Icons.Default.FlashOn else Icons.Default.FlashOff,
                                contentDescription = "Toggle Flash"
                            )
                        }
                    }
                    IconButton(onClick = { showManualDialog = true }) {
                        Icon(Icons.Default.Keyboard, contentDescription = "Enter Barcode")
                    }
                }
            )
        }
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .consumeWindowInsets(innerPadding)
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            if (attState.error != null) {
                ErrorBanner(attState.error, onDismiss = onClearError)
            }

            if (pendingCount > 0) {
                Card(colors = CardDefaults.cardColors(containerColor = PendingBlue.copy(alpha = 0.2f))) {
                    Row(
                        modifier = Modifier.fillMaxWidth().padding(10.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(Icons.Default.CloudQueue, contentDescription = null, tint = PendingBlue)
                        Spacer(modifier = Modifier.width(8.dp))
                        Text("$pendingCount offline scan(s) queued", modifier = Modifier.weight(1f))
                        TextButton(onClick = onSyncOffline) { Text("Sync") }
                    }
                }
            }

            // Active Lecture Selector
            if (openSessions.isNotEmpty()) {
                Row(
                    modifier = Modifier.horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    openSessions.forEach { s ->
                        FilterChip(
                            selected = selectedSession?.id == s.id,
                            onClick = { onSelectSession(s) },
                            label = { Text("${s.subjectCode} (${s.className} ${s.division})") }
                        )
                    }
                }
            } else {
                Card(colors = CardDefaults.cardColors(containerColor = WarningAmber.copy(alpha = 0.16f))) {
                    Text(
                        "No OPEN lecture sessions found. Open or create a lecture session first.",
                        color = WarningAmber,
                        modifier = Modifier.padding(12.dp)
                    )
                }
            }

            // CameraX + ML Kit Viewport
            Box(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(24.dp))
                    .background(DeepNavy),
                contentAlignment = Alignment.Center
            ) {
                if (hasCameraPermission) {
                    CameraBarcodePreview(
                        onCameraBound = { boundCamera = it },
                        onBarcodeDetected = { rawCode ->
                            val now = System.currentTimeMillis()
                            if (!attState.isScanningInFlight &&
                                (rawCode != lastTriggeredCode || now - lastTriggerMs > 3000L)
                            ) {
                                lastTriggeredCode = rawCode
                                lastTriggerMs = now
                                onSubmitBarcode(rawCode)
                            }
                        }
                    )
                    ScannerOverlayFrame()
                } else {
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        modifier = Modifier.padding(24.dp)
                    ) {
                        Icon(Icons.Default.CameraAlt, contentDescription = null, tint = IndigoLight, modifier = Modifier.size(56.dp))
                        Spacer(modifier = Modifier.height(12.dp))
                        Text(
                            "Camera permission is required to scan student ID barcodes.",
                            textAlign = TextAlign.Center,
                            color = WhiteText
                        )
                        Spacer(modifier = Modifier.height(12.dp))
                        Button(onClick = { permissionLauncher.launch(Manifest.permission.CAMERA) }) {
                            Text("Grant Camera Permission")
                        }
                    }
                }

                if (attState.isScanningInFlight) {
                    Surface(
                        color = DeepNavy.copy(alpha = 0.85f),
                        shape = RoundedCornerShape(16.dp)
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 18.dp, vertical = 12.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            CircularProgressIndicator(modifier = Modifier.size(22.dp), strokeWidth = 2.5.dp)
                            Spacer(modifier = Modifier.width(12.dp))
                            Text("Verifying ID with server...", color = WhiteText)
                        }
                    }
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                OutlinedButton(
                    onClick = { showManualDialog = true },
                    modifier = Modifier.weight(1f).height(48.dp)
                ) {
                    Icon(Icons.Default.Keyboard, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("Manual Code Entry")
                }
            }
        }
    }

    if (showManualDialog) {
        var codeInput by remember { mutableStateOf("") }
        AlertDialog(
            onDismissRequest = { showManualDialog = false },
            title = { Text("Enter Student ID Barcode") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(
                        "Fallback when barcode print is worn or testing without physical card (e.g., AP-ID-CSE01). Validated strictly by server.",
                        style = MaterialTheme.typography.bodyMedium
                    )
                    OutlinedTextField(
                        value = codeInput,
                        onValueChange = { codeInput = it },
                        label = { Text("Barcode Identifier") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            },
            confirmButton = {
                Button(
                    enabled = codeInput.isNotBlank() && !attState.isScanningInFlight,
                    onClick = {
                        showManualDialog = false
                        onSubmitBarcode(codeInput.trim())
                    }
                ) { Text("Verify & Mark") }
            },
            dismissButton = { TextButton(onClick = { showManualDialog = false }) { Text("Cancel") } }
        )
    }
}

@OptIn(ExperimentalGetImage::class)
@Composable
private fun CameraBarcodePreview(
    onCameraBound: (Camera) -> Unit,
    onBarcodeDetected: (String) -> Unit
) {
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current
    val analysisExecutor = remember { Executors.newSingleThreadExecutor() }
    val barcodeScanner = remember {
        val options = BarcodeScannerOptions.Builder()
            .setBarcodeFormats(Barcode.FORMAT_ALL_FORMATS)
            .build()
        BarcodeScanning.getClient(options)
    }

    DisposableEffect(Unit) {
        onDispose {
            analysisExecutor.shutdown()
            barcodeScanner.close()
        }
    }

    AndroidView(
        modifier = Modifier.fillMaxSize(),
        factory = { ctx ->
            val previewView = PreviewView(ctx)
            val cameraProviderFuture = ProcessCameraProvider.getInstance(ctx)
            cameraProviderFuture.addListener({
                val cameraProvider = cameraProviderFuture.get()
                val preview = Preview.Builder().build().also {
                    it.surfaceProvider = previewView.surfaceProvider
                }
                val imageAnalysis = ImageAnalysis.Builder()
                    .setBackpressureStrategy(ImageAnalysis.STRATEGY_KEEP_ONLY_LATEST)
                    .build()

                imageAnalysis.setAnalyzer(analysisExecutor) { imageProxy ->
                    val mediaImage = imageProxy.image
                    if (mediaImage != null) {
                        val image = InputImage.fromMediaImage(mediaImage, imageProxy.imageInfo.rotationDegrees)
                        barcodeScanner.process(image)
                            .addOnSuccessListener { barcodes ->
                                val value = barcodes.firstOrNull()?.rawValue?.trim()
                                if (!value.isNullOrBlank()) {
                                    onBarcodeDetected(value)
                                }
                            }
                            .addOnCompleteListener {
                                imageProxy.close()
                            }
                    } else {
                        imageProxy.close()
                    }
                }

                runCatching {
                    cameraProvider.unbindAll()
                    val camera = cameraProvider.bindToLifecycle(
                        lifecycleOwner,
                        CameraSelector.DEFAULT_BACK_CAMERA,
                        preview,
                        imageAnalysis
                    )
                    onCameraBound(camera)
                }
            }, ContextCompat.getMainExecutor(ctx))
            previewView
        }
    )
}

@Composable
private fun ScannerOverlayFrame() {
    Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
        Canvas(modifier = Modifier.size(240.dp, 160.dp)) {
            val stroke = 8f
            val corner = 40f
            val c = IndigoLight
            // Top-left
            drawLine(c, Offset(0f, 0f), Offset(corner, 0f), stroke)
            drawLine(c, Offset(0f, 0f), Offset(0f, corner), stroke)
            // Top-right
            drawLine(c, Offset(size.width - corner, 0f), Offset(size.width, 0f), stroke)
            drawLine(c, Offset(size.width, 0f), Offset(size.width, corner), stroke)
            // Bottom-left
            drawLine(c, Offset(0f, size.height - corner), Offset(0f, size.height), stroke)
            drawLine(c, Offset(0f, size.height), Offset(corner, size.height), stroke)
            // Bottom-right
            drawLine(c, Offset(size.width - corner, size.height), Offset(size.width, size.height), stroke)
            drawLine(c, Offset(size.width, size.height - corner), Offset(size.width, size.height), stroke)
            // Laser line
            drawLine(CyanBeam.copy(alpha = 0.85f), Offset(14f, size.height / 2f), Offset(size.width - 14f, size.height / 2f), 4f)
        }
        Surface(
            color = DeepNavy.copy(alpha = 0.7f),
            shape = RoundedCornerShape(50),
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .padding(bottom = 18.dp)
        ) {
            Text(
                "Align student college ID barcode/QR inside frame",
                color = WhiteText,
                style = MaterialTheme.typography.labelSmall,
                modifier = Modifier.padding(horizontal = 14.dp, vertical = 6.dp)
            )
        }
    }
}

@Composable
fun ScanSuccessScreen(
    result: ScanResultModel?,
    onScanNext: () -> Unit,
    onViewAttendanceList: () -> Unit
) {
    val student = result?.student
    Scaffold(
        topBar = { AttendProTopBar(title = "Scan Verified", onBack = onScanNext) }
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .consumeWindowInsets(innerPadding)
                .padding(20.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.SpaceBetween
        ) {
            Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(14.dp)) {
                Box(
                    modifier = Modifier
                        .size(84.dp)
                        .clip(CircleShape)
                        .background(SuccessGreen.copy(alpha = 0.2f)),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(Icons.Default.Verified, contentDescription = null, tint = SuccessGreen, modifier = Modifier.size(50.dp))
                }
                Text("Attendance Marked PRESENT", style = MaterialTheme.typography.headlineMedium, color = SuccessGreen, fontWeight = FontWeight.Bold)
                Text(result?.message ?: "Server validated scan.", textAlign = TextAlign.Center)

                if (student != null) {
                    Card(
                        shape = RoundedCornerShape(20.dp),
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(
                            modifier = Modifier.padding(20.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            StudentAvatar(student.fullName, student.photoUrl, size = 92.dp)
                            Text(student.fullName, style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
                            Text("Roll No: ${student.rollNumber}", style = MaterialTheme.typography.titleMedium, color = IndigoLight)
                            Text("Enrollment: ${student.enrollmentNumber}", style = MaterialTheme.typography.bodyMedium)
                            Text("${student.className} Div ${student.division} • Sem ${student.semester}", style = MaterialTheme.typography.bodyMedium)
                            Text("Barcode: ${student.barcodeIdentifier}", style = MaterialTheme.typography.labelSmall)
                            if (!result.serverTimestamp.isNullOrBlank()) {
                                Text("Server Timestamp: ${result.serverTimestamp}", style = MaterialTheme.typography.labelSmall, color = SuccessGreen)
                            }
                        }
                    }
                }

                Card(colors = CardDefaults.cardColors(containerColor = PendingBlue.copy(alpha = 0.14f))) {
                    Row(modifier = Modifier.padding(12.dp), verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Default.Visibility, contentDescription = null, tint = PendingBlue)
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            "Supervised check: Confirm the student holding the card matches the displayed ID photograph.",
                            style = MaterialTheme.typography.bodyMedium
                        )
                    }
                }
            }

            Column(verticalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
                Button(onClick = onScanNext, modifier = Modifier.fillMaxWidth().height(52.dp), shape = RoundedCornerShape(14.dp)) {
                    Icon(Icons.Default.QrCodeScanner, contentDescription = null)
                    Spacer(modifier = Modifier.width(8.dp))
                    Text("Scan Next Student")
                }
                OutlinedButton(onClick = onViewAttendanceList, modifier = Modifier.fillMaxWidth().height(48.dp)) {
                    Text("View Class Attendance List")
                }
            }
        }
    }
}

@Composable
fun InvalidBarcodeScreen(
    result: ScanResultModel?,
    onRetryScan: () -> Unit,
    onBackHome: () -> Unit
) {
    val isPendingOffline = result?.outcome == ScanOutcome.PENDING_SYNC
    val accent = if (isPendingOffline) PendingBlue else ErrorRed
    val icon = if (isPendingOffline) Icons.Default.CloudUpload else Icons.Default.GppBad
    val headline = if (isPendingOffline) "Queued for Sync (Offline)" else "Scan Rejected"

    Scaffold(
        topBar = { AttendProTopBar(title = headline, onBack = onRetryScan) }
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .consumeWindowInsets(innerPadding)
                .padding(24.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.SpaceBetween
        ) {
            Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(14.dp)) {
                Spacer(modifier = Modifier.height(16.dp))
                Box(
                    modifier = Modifier
                        .size(92.dp)
                        .clip(CircleShape)
                        .background(accent.copy(alpha = 0.2f)),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(icon, contentDescription = null, tint = accent, modifier = Modifier.size(54.dp))
                }
                Text(headline, style = MaterialTheme.typography.headlineMedium, color = accent, fontWeight = FontWeight.Bold)
                Surface(color = accent.copy(alpha = 0.16f), shape = RoundedCornerShape(50)) {
                    Text(
                        result?.outcome?.name ?: "REJECTED",
                        color = accent,
                        style = MaterialTheme.typography.labelLarge,
                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 6.dp)
                    )
                }
                Card(
                    shape = RoundedCornerShape(16.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Text("Barcode Attempted: ${result?.barcodeAttempted ?: "-"}", style = MaterialTheme.typography.labelLarge)
                        Text(result?.message ?: "Barcode rejected by server validation.", style = MaterialTheme.typography.bodyLarge)
                        result?.student?.let { st ->
                            HorizontalDivider(modifier = Modifier.padding(vertical = 6.dp))
                            Text("Student: ${st.fullName} (Roll ${st.rollNumber}, ${st.className} ${st.division})")
                        }
                    }
                }
            }

            Column(verticalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
                Button(onClick = onRetryScan, modifier = Modifier.fillMaxWidth().height(52.dp)) {
                    Text("Back to Scanner")
                }
                OutlinedButton(onClick = onBackHome, modifier = Modifier.fillMaxWidth().height(48.dp)) {
                    Text("Dashboard")
                }
            }
        }
    }
}

@Composable
fun DuplicateScanScreen(
    result: ScanResultModel?,
    onScanNext: () -> Unit,
    onViewAttendanceList: () -> Unit
) {
    val student = result?.student
    Scaffold(
        topBar = { AttendProTopBar(title = "Duplicate Scan Detected", onBack = onScanNext) }
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .consumeWindowInsets(innerPadding)
                .padding(24.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.SpaceBetween
        ) {
            Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(14.dp)) {
                Spacer(modifier = Modifier.height(12.dp))
                Box(
                    modifier = Modifier
                        .size(88.dp)
                        .clip(CircleShape)
                        .background(WarningAmber.copy(alpha = 0.2f)),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(Icons.Default.WarningAmber, contentDescription = null, tint = WarningAmber, modifier = Modifier.size(52.dp))
                }
                Text("Already Marked Present", style = MaterialTheme.typography.headlineMedium, color = WarningAmber, fontWeight = FontWeight.Bold)
                Text(result?.message ?: "Duplicate scan ignored by server idempotency check.", textAlign = TextAlign.Center)

                if (student != null) {
                    Card(
                        shape = RoundedCornerShape(18.dp),
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(modifier = Modifier.padding(16.dp), verticalAlignment = Alignment.CenterVertically) {
                            StudentAvatar(student.fullName, student.photoUrl, size = 60.dp)
                            Spacer(modifier = Modifier.width(12.dp))
                            Column {
                                Text(student.fullName, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                                Text("Roll ${student.rollNumber} • ${student.enrollmentNumber}")
                                result.record?.scannedAt?.let {
                                    Text("First scanned at: $it", style = MaterialTheme.typography.labelSmall, color = WarningAmber)
                                }
                            }
                        }
                    }
                }
            }

            Column(verticalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
                Button(onClick = onScanNext, modifier = Modifier.fillMaxWidth().height(52.dp)) {
                    Text("Scan Next Student")
                }
                OutlinedButton(onClick = onViewAttendanceList, modifier = Modifier.fillMaxWidth().height(48.dp)) {
                    Text("View Attendance List")
                }
            }
        }
    }
}
