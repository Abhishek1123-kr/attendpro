package com.attendpro.presentation.screens

import android.widget.Toast
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Logout
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.attendpro.data.local.PendingScanEntity
import com.attendpro.domain.model.NotificationItem
import com.attendpro.domain.model.StudentItem
import com.attendpro.domain.model.ThemeMode
import com.attendpro.domain.model.UserProfile
import com.attendpro.presentation.components.*
import com.attendpro.presentation.theme.*

@Composable
fun NotificationsScreen(
    notifications: List<NotificationItem>,
    onBack: () -> Unit,
    onRefresh: () -> Unit,
    onMarkRead: (Long) -> Unit
) {
    Scaffold(
        topBar = {
            AttendProTopBar(
                title = "Notifications",
                subtitle = "${notifications.count { !it.read }} unread",
                onBack = onBack,
                actions = { IconButton(onClick = onRefresh) { Icon(Icons.Default.Refresh, contentDescription = "Refresh") } }
            )
        }
    ) { innerPadding ->
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .consumeWindowInsets(innerPadding),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            if (notifications.isEmpty()) {
                item {
                    Card(colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant)) {
                        Text("No notifications yet.", modifier = Modifier.padding(18.dp))
                    }
                }
            }
            items(notifications, key = { it.id }) { item ->
                Card(
                    shape = RoundedCornerShape(16.dp),
                    colors = CardDefaults.cardColors(
                        containerColor = if (item.read) MaterialTheme.colorScheme.surfaceVariant
                        else IndigoPrimary.copy(alpha = 0.2f)
                    ),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Text(item.title, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold, modifier = Modifier.weight(1f))
                            if (!item.read) {
                                TextButton(onClick = { onMarkRead(item.id) }) { Text("Mark read") }
                            }
                        }
                        Text(item.message, style = MaterialTheme.typography.bodyMedium)
                        Text("${item.category} • ${item.createdAt}", style = MaterialTheme.typography.labelSmall)
                    }
                }
            }
        }
    }
}

@Composable
fun ProfileScreen(
    user: UserProfile?,
    students: List<StudentItem>,
    onBack: () -> Unit,
    onRefreshProfile: () -> Unit,
    onLogout: () -> Unit
) {
    val studentRecord = remember(user, students) {
        user?.studentId?.let { sid -> students.find { it.id == sid } }
    }
    Scaffold(
        topBar = {
            AttendProTopBar(
                title = "Account Profile",
                onBack = onBack,
                actions = { IconButton(onClick = onRefreshProfile) { Icon(Icons.Default.Refresh, contentDescription = "Refresh") } }
            )
        }
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .consumeWindowInsets(innerPadding)
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            if (user != null) {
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
                        StudentAvatar(user.fullName, studentRecord?.photoUrl, size = 84.dp)
                        Text(user.fullName, style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
                        RoleBadge(user.role)
                        Text("${user.username} • ${user.email}", style = MaterialTheme.typography.bodyMedium)
                        Text(user.institutionName, style = MaterialTheme.typography.labelSmall, color = IndigoLight)
                        if (!user.assignedClassName.isNullOrBlank()) {
                            Text("Assigned Class: ${user.assignedClassName}", style = MaterialTheme.typography.labelLarge)
                        }
                    }
                }

                if (studentRecord != null) {
                    Card(
                        shape = RoundedCornerShape(18.dp),
                        colors = CardDefaults.cardColors(containerColor = IndigoPrimary.copy(alpha = 0.16f)),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                            Text("Official Digital ID Reference", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                            Text("Enrollment: ${studentRecord.enrollmentNumber}")
                            Text("Roll No: ${studentRecord.rollNumber} • ${studentRecord.className} Div ${studentRecord.division}")
                            Text("Opaque Barcode ID: ${studentRecord.barcodeIdentifier} (v${studentRecord.idCardVersion})")
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.weight(1f))

            Button(
                onClick = onLogout,
                colors = ButtonDefaults.buttonColors(containerColor = ErrorRed),
                modifier = Modifier.fillMaxWidth().height(52.dp),
                shape = RoundedCornerShape(14.dp)
            ) {
                Icon(Icons.AutoMirrored.Filled.Logout, contentDescription = null)
                Spacer(modifier = Modifier.width(8.dp))
                Text("Sign Out")
            }
        }
    }
}

@Composable
fun SettingsScreen(
    baseUrl: String,
    themeMode: ThemeMode,
    barcodePattern: String,
    pendingScans: List<PendingScanEntity>,
    onBack: () -> Unit,
    onSaveBaseUrl: (String) -> Unit,
    onSetThemeMode: (ThemeMode) -> Unit,
    onSaveBarcodePattern: (String) -> Unit,
    onSyncOffline: () -> Unit,
    onClearProcessed: () -> Unit
) {
    val context = LocalContext.current
    var urlInput by remember(baseUrl) { mutableStateOf(baseUrl) }
    var regexInput by remember(barcodePattern) { mutableStateOf(barcodePattern) }

    Scaffold(
        topBar = { AttendProTopBar(title = "Settings & Offline Sync", onBack = onBack) }
    ) { innerPadding ->
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .consumeWindowInsets(innerPadding),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            item {
                Card(
                    shape = RoundedCornerShape(16.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        Text("Theme Appearance", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            ThemeMode.entries.forEach { mode ->
                                FilterChip(
                                    selected = themeMode == mode,
                                    onClick = { onSetThemeMode(mode) },
                                    label = { Text(mode.name) }
                                )
                            }
                        }
                    }
                }
            }

            item {
                Card(
                    shape = RoundedCornerShape(16.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Text("Backend Server Endpoint", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                        OutlinedTextField(urlInput, { urlInput = it }, label = { Text("Spring Boot Base URL") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                        OutlinedTextField(regexInput, { regexInput = it }, label = { Text("College Barcode Regex Filter") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                        Button(onClick = {
                            onSaveBaseUrl(urlInput)
                            onSaveBarcodePattern(regexInput)
                            Toast.makeText(context, "Configuration saved", Toast.LENGTH_SHORT).show()
                        }) { Text("Save Server & Barcode Config") }
                    }
                }
            }

            item {
                Card(
                    shape = RoundedCornerShape(16.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Text("Offline Scan Queue (Room DB)", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                        Text(
                            "Offline scans remain PENDING SYNC until verified by the Spring Boot server.",
                            style = MaterialTheme.typography.bodyMedium
                        )
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            Button(onClick = onSyncOffline) { Text("Sync Pending Now") }
                            OutlinedButton(onClick = onClearProcessed) { Text("Clear Processed") }
                        }
                    }
                }
            }

            items(pendingScans, key = { it.id }) { scan ->
                val color = when (scan.syncStatus) {
                    PendingScanEntity.STATUS_SYNCED -> SuccessGreen
                    PendingScanEntity.STATUS_REJECTED -> ErrorRed
                    else -> PendingBlue
                }
                Card(colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)) {
                    Column(modifier = Modifier.fillMaxWidth().padding(12.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Text(scan.barcodeIdentifier, fontWeight = FontWeight.Bold, modifier = Modifier.weight(1f))
                            Text(scan.syncStatus, color = color, style = MaterialTheme.typography.labelSmall, fontWeight = FontWeight.Bold)
                        }
                        Text("${scan.subjectLabel} • ${scan.classLabel}", style = MaterialTheme.typography.labelSmall)
                        if (!scan.serverMessage.isNullOrBlank()) {
                            Text(scan.serverMessage, style = MaterialTheme.typography.bodyMedium)
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun HelpAndAboutScreen(onBack: () -> Unit) {
    Scaffold(
        topBar = { AttendProTopBar(title = "About AttendPro", onBack = onBack) }
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .consumeWindowInsets(innerPadding)
                .padding(20.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            Box(modifier = Modifier.fillMaxWidth(), contentAlignment = Alignment.Center) {
                AttendProLogoMark(size = 86.dp, showWordmark = true)
            }
            Card(colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant)) {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("How AttendPro Works", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                    Text("1. Classroom Attendance: CRs or faculty scan official student ID cards. The Spring Boot backend verifies student identity, class enrollment, active status, and duplicates using idempotency keys and database unique constraints.")
                    Text("2. Supervised Photo Verification: Every accepted scan displays the student's ID photograph so the scanner operator can verify the holder visually.")
                    Text("3. Event Attendance: Faculty approve official college events with a mandatory reason, kept strictly separate from physical classroom presence.")
                    Text("4. Daily 11:30 PM Auto-Lock: Attendance records lock automatically at 11:30 PM IST. Only Admins can reopen locked sessions with an audited reason.")
                    Text("5. Standalone Prototype Scope: AttendPro never claims direct integration with the college's legacy ERP portal. Use one-tap roll-number copy, ShareSheet, CSV, or PDF export.")
                }
            }
        }
    }
}
