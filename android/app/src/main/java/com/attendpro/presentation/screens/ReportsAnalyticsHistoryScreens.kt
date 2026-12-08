package com.attendpro.presentation.screens

import android.widget.Toast
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.attendpro.core.ExportUtils
import com.attendpro.data.remote.dto.UpdateInstitutionPolicyRequestDto
import com.attendpro.domain.model.*
import com.attendpro.presentation.components.*
import com.attendpro.presentation.theme.*
import com.attendpro.presentation.viewmodel.AttendanceUiState
import com.attendpro.presentation.viewmodel.ManagementUiState

@Composable
fun AttendanceHistoryScreen(
    attState: AttendanceUiState,
    onBack: () -> Unit,
    onRefresh: () -> Unit
) {
    var selectedFilter by remember { mutableIntStateOf(0) }
    val filters = listOf("All", "Classroom Present", "Event Approved", "Absent", "Locked")

    val filtered = remember(attState.historyRecords, selectedFilter) {
        when (selectedFilter) {
            1 -> attState.historyRecords.filter { it.status == AttendanceStatus.PRESENT_SCANNED }
            2 -> attState.historyRecords.filter { it.status == AttendanceStatus.EVENT_APPROVED }
            3 -> attState.historyRecords.filter { it.status == AttendanceStatus.ABSENT }
            4 -> attState.historyRecords.filter { it.locked }
            else -> attState.historyRecords
        }
    }

    Scaffold(
        topBar = {
            AttendProTopBar(
                title = "Attendance History",
                subtitle = "${filtered.size} record(s)",
                onBack = onBack,
                actions = {
                    IconButton(onClick = onRefresh) { Icon(Icons.Default.Refresh, contentDescription = "Refresh") }
                }
            )
        }
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .consumeWindowInsets(innerPadding)
        ) {
            Row(
                modifier = Modifier.horizontalScroll(rememberScrollState()).padding(horizontal = 16.dp, vertical = 10.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                filters.forEachIndexed { idx, label ->
                    FilterChip(selected = selectedFilter == idx, onClick = { selectedFilter = idx }, label = { Text(label) })
                }
            }

            if (attState.isLoading) LinearProgressIndicator(modifier = Modifier.fillMaxWidth())

            LazyColumn(
                contentPadding = PaddingValues(16.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                items(filtered, key = { it.id }) { rec ->
                    Card(
                        shape = RoundedCornerShape(16.dp),
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text("${rec.subjectCode} — ${rec.subjectName}", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                                    Text("${rec.studentName} (Roll ${rec.rollNumber}) • ${rec.className} ${rec.division}", style = MaterialTheme.typography.bodyMedium)
                                }
                                if (rec.locked) {
                                    Icon(Icons.Default.Lock, contentDescription = "Locked", tint = ErrorRed)
                                }
                            }
                            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                AttendanceStatusBadge(rec.status)
                                Text(rec.sessionDate, style = MaterialTheme.typography.labelSmall)
                            }
                            if (!rec.remarks.isNullOrBlank()) {
                                Text(rec.remarks, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            }
                            if (!rec.correctionReason.isNullOrBlank()) {
                                Text("Correction reason: ${rec.correctionReason}", style = MaterialTheme.typography.labelSmall, color = WarningAmber)
                            }
                            if (rec.lockedAt != null) {
                                Text("Locked at ${rec.lockedAt}", style = MaterialTheme.typography.labelSmall, color = ErrorRed)
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun AttendanceAnalyticsScreen(
    userRole: UserRole,
    mgmtState: ManagementUiState,
    onBack: () -> Unit,
    onRefresh: () -> Unit,
    onUpdatePolicy: (UpdateInstitutionPolicyRequestDto) -> Unit,
    onClearMessages: () -> Unit
) {
    val analytics = mgmtState.analytics
    var showPolicyDialog by remember { mutableStateOf(false) }

    Scaffold(
        topBar = {
            AttendProTopBar(
                title = "Analytics & Insights",
                subtitle = analytics?.let { "Min threshold: ${it.configuredMinThreshold}%" },
                onBack = onBack,
                actions = {
                    if (userRole == UserRole.ADMIN || userRole == UserRole.FACULTY) {
                        IconButton(onClick = { showPolicyDialog = true }) {
                            Icon(Icons.Default.Tune, contentDescription = "Policy Settings")
                        }
                    }
                    IconButton(onClick = onRefresh) { Icon(Icons.Default.Refresh, contentDescription = "Refresh") }
                }
            )
        }
    ) { innerPadding ->
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .consumeWindowInsets(innerPadding),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            if (mgmtState.error != null) {
                item { ErrorBanner(mgmtState.error, onClearMessages) }
            }
            if (mgmtState.statusMessage != null) {
                item {
                    Card(colors = CardDefaults.cardColors(containerColor = SuccessGreen.copy(alpha = 0.16f))) {
                        Text(mgmtState.statusMessage, color = SuccessGreen, modifier = Modifier.padding(12.dp))
                    }
                }
            }
            if (analytics != null) {
                item {
                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
                        StatMetricCard(
                            label = "Classroom %",
                            value = "${analytics.overallClassroomPercentage}%",
                            accent = SuccessGreen,
                            icon = Icons.Default.School,
                            modifier = Modifier.weight(1f)
                        )
                        StatMetricCard(
                            label = "With Events %",
                            value = "${analytics.overallEffectivePercentage}%",
                            accent = PurpleGlow,
                            icon = Icons.Default.EmojiEvents,
                            modifier = Modifier.weight(1f)
                        )
                    }
                }
                item {
                    Card(colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant)) {
                        Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                            Text("Institutional Policy Snapshot", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                            Text("Classroom scans (${analytics.presentScannedCount}) and approved event credits (${analytics.eventApprovedCount}) are tracked separately.")
                            Text(
                                if (analytics.autoCountEventAsPresent) "Policy: Event credits count toward effective threshold"
                                else "Policy: Strict classroom percentage (${analytics.configuredMinThreshold}% minimum)",
                                style = MaterialTheme.typography.labelLarge,
                                color = IndigoLight
                            )
                        }
                    }
                }
                item {
                    Text("Subject-Wise Breakdown", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                }
                items(analytics.subjectBreakdown) { sub ->
                    Card(
                        shape = RoundedCornerShape(16.dp),
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Text("${sub.subjectCode} — ${sub.subjectName}", modifier = Modifier.weight(1f), style = MaterialTheme.typography.titleMedium)
                                Text("${sub.classroomAttendancePercentage}%", fontWeight = FontWeight.Bold, color = SuccessGreen)
                            }
                            LinearProgressIndicator(
                                progress = { (sub.classroomAttendancePercentage / 100.0).toFloat().coerceIn(0f, 1f) },
                                modifier = Modifier.fillMaxWidth().height(8.dp)
                            )
                            Text(
                                "Classroom Present: ${sub.presentScannedCount} • Event Approved: ${sub.eventApprovedCount} • Absent: ${sub.absentCount} • Effective: ${sub.combinedEffectivePercentage}%",
                                style = MaterialTheme.typography.labelSmall
                            )
                        }
                    }
                }

                if (analytics.monthlyTrends.isNotEmpty()) {
                    item { Text("Monthly Attendance Trends", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold) }
                    items(analytics.monthlyTrends) { m ->
                        Card(colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)) {
                            Row(modifier = Modifier.fillMaxWidth().padding(12.dp), verticalAlignment = Alignment.CenterVertically) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(m.month, style = MaterialTheme.typography.titleMedium)
                                    Text("Present ${m.presentScannedCount} • Event ${m.eventApprovedCount} • Absent ${m.absentCount}", style = MaterialTheme.typography.labelSmall)
                                }
                                Text("${m.percentage}%", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold, color = IndigoLight)
                            }
                        }
                    }
                }

                if (analytics.studentsBelowThreshold.isNotEmpty()) {
                    item {
                        Text(
                            "Students Below ${analytics.configuredMinThreshold}% Threshold",
                            style = MaterialTheme.typography.titleMedium,
                            color = ErrorRed,
                            fontWeight = FontWeight.Bold
                        )
                    }
                    items(analytics.studentsBelowThreshold) { st ->
                        Card(colors = CardDefaults.cardColors(containerColor = ErrorRed.copy(alpha = 0.14f))) {
                            Row(modifier = Modifier.fillMaxWidth().padding(12.dp), verticalAlignment = Alignment.CenterVertically) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text("${st.rollNumber} • ${st.fullName}", fontWeight = FontWeight.Bold)
                                    Text("${st.className} • ${st.enrollmentNumber} • Present ${st.presentScannedCount}/${st.totalLectures}")
                                }
                                Text("${st.attendancePercentage}%", color = ErrorRed, fontWeight = FontWeight.Bold)
                            }
                        }
                    }
                }
            }
        }
    }

    if (showPolicyDialog && mgmtState.policy != null) {
        val p = mgmtState.policy
        var minPct by remember { mutableStateOf(p.minAttendancePercentage.toString()) }
        var regex by remember { mutableStateOf(p.barcodeRegex) }
        var autoCount by remember { mutableStateOf(p.autoCountEventAsPresent) }
        var allowCrEvent by remember { mutableStateOf(p.allowCrEventSubmission) }

        AlertDialog(
            onDismissRequest = { showPolicyDialog = false },
            title = { Text("Institutional Policy Config") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(minPct, { minPct = it }, label = { Text("Min Attendance Threshold %") }, singleLine = true)
                    OutlinedTextField(regex, { regex = it }, label = { Text("Configurable Barcode Regex") }, singleLine = true)
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Checkbox(checked = autoCount, onCheckedChange = { autoCount = it })
                        Text("Count Event Approved toward threshold", modifier = Modifier.weight(1f))
                    }
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Checkbox(checked = allowCrEvent, onCheckedChange = { allowCrEvent = it })
                        Text("Allow CR event participant submission", modifier = Modifier.weight(1f))
                    }
                }
            },
            confirmButton = {
                Button(onClick = {
                    val threshold = minPct.toDoubleOrNull() ?: p.minAttendancePercentage
                    onUpdatePolicy(
                        UpdateInstitutionPolicyRequestDto(
                            name = p.name,
                            timezone = p.timezone,
                            lockTime = p.lockTime,
                            minAttendancePercentage = threshold,
                            barcodeRegex = regex.trim(),
                            autoCountEventAsPresent = autoCount,
                            allowCrEventSubmission = allowCrEvent,
                            midnightSpanningPolicy = p.midnightSpanningPolicy
                        )
                    )
                    showPolicyDialog = false
                }) { Text("Save Policy") }
            },
            dismissButton = { TextButton(onClick = { showPolicyDialog = false }) { Text("Cancel") } }
        )
    }
}

@Composable
fun ReportsAndExportScreen(
    attState: AttendanceUiState,
    onBack: () -> Unit,
    onRefresh: () -> Unit,
    onSelectSession: (LectureSessionItem) -> Unit
) {
    val context = LocalContext.current
    val export = attState.exportReport

    Scaffold(
        topBar = {
            AttendProTopBar(
                title = "Export to Subject Teacher",
                subtitle = export?.let { "${it.subjectCode} • ${it.sessionDate}" },
                onBack = onBack,
                actions = {
                    IconButton(onClick = onRefresh) { Icon(Icons.Default.Refresh, contentDescription = "Refresh") }
                }
            )
        }
    ) { innerPadding ->
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .consumeWindowInsets(innerPadding),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            item {
                Card(colors = CardDefaults.cardColors(containerColor = PendingBlue.copy(alpha = 0.16f))) {
                    Row(modifier = Modifier.padding(12.dp), verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Default.Info, contentDescription = null, tint = PendingBlue)
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            "Standalone prototype: Use one-tap roll-number copy/share to update your college's official portal until official institutional API access is enabled.",
                            style = MaterialTheme.typography.bodyMedium
                        )
                    }
                }
            }

            if (attState.sessions.isNotEmpty()) {
                item {
                    Row(
                        modifier = Modifier.horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        attState.sessions.forEach { s ->
                            FilterChip(
                                selected = attState.selectedSession?.id == s.id,
                                onClick = { onSelectSession(s) },
                                label = { Text("${s.subjectCode} • ${s.sessionDate}") }
                            )
                        }
                    }
                }
            }

            if (attState.isLoading) {
                item { LinearProgressIndicator(modifier = Modifier.fillMaxWidth()) }
            }

            if (export != null) {
                item {
                    Card(
                        shape = RoundedCornerShape(18.dp),
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            Text(export.institutionName, style = MaterialTheme.typography.labelLarge, color = IndigoLight)
                            Text("${export.subjectCode} — ${export.subjectName}", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                            Text("${export.className} Div ${export.division} (Sem ${export.semester})")
                            Text("Faculty: ${export.facultyName}")
                            Text("Date: ${export.sessionDate} • ${export.lectureTimeRange} • Status: ${export.sessionStatus}")
                            Text("Total Students: ${export.totalStudents}")
                        }
                    }
                }

                item {
                    RollListCard(
                        title = "Present Roll Numbers (${export.presentRollNumbers.size})",
                        rolls = export.presentRollNumbers,
                        accent = SuccessGreen,
                        onCopy = {
                            ExportUtils.copyToClipboard(context, "Present Roll Numbers", export.presentRollNumbers.joinToString(", "))
                            Toast.makeText(context, "Copied Present roll numbers", Toast.LENGTH_SHORT).show()
                        }
                    )
                }
                item {
                    RollListCard(
                        title = "Event-Approved Roll Numbers (${export.eventApprovedRollNumbers.size})",
                        rolls = export.eventApprovedRollNumbers,
                        accent = PurpleGlow,
                        onCopy = {
                            ExportUtils.copyToClipboard(context, "Event Roll Numbers", export.eventApprovedRollNumbers.joinToString(", "))
                            Toast.makeText(context, "Copied Event-Approved roll numbers", Toast.LENGTH_SHORT).show()
                        }
                    )
                }
                item {
                    RollListCard(
                        title = "Absent Roll Numbers (${export.absentRollNumbers.size})",
                        rolls = export.absentRollNumbers,
                        accent = ErrorRed,
                        onCopy = {
                            ExportUtils.copyToClipboard(context, "Absent Roll Numbers", export.absentRollNumbers.joinToString(", "))
                            Toast.makeText(context, "Copied Absent roll numbers", Toast.LENGTH_SHORT).show()
                        }
                    )
                }

                item {
                    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        Button(
                            onClick = {
                                ExportUtils.copyToClipboard(context, "AttendPro Report", export.formattedShareText)
                                Toast.makeText(context, "Complete attendance report copied", Toast.LENGTH_SHORT).show()
                            },
                            modifier = Modifier.fillMaxWidth().height(52.dp),
                            shape = RoundedCornerShape(14.dp)
                        ) {
                            Icon(Icons.Default.ContentCopy, contentDescription = null)
                            Spacer(modifier = Modifier.width(8.dp))
                            Text("Copy Complete Report")
                        }
                        Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
                            OutlinedButton(
                                onClick = { ExportUtils.shareText(context, "Share Attendance Report", export.formattedShareText) },
                                modifier = Modifier.weight(1f).height(48.dp)
                            ) {
                                Icon(Icons.Default.Share, contentDescription = null, modifier = Modifier.size(18.dp))
                                Spacer(modifier = Modifier.width(6.dp))
                                Text("ShareSheet")
                            }
                            OutlinedButton(
                                onClick = { ExportUtils.exportAndShareCsv(context, export) },
                                modifier = Modifier.weight(1f).height(48.dp)
                            ) {
                                Icon(Icons.Default.TableChart, contentDescription = null, modifier = Modifier.size(18.dp))
                                Spacer(modifier = Modifier.width(6.dp))
                                Text("CSV")
                            }
                            OutlinedButton(
                                onClick = { ExportUtils.exportAndSharePdf(context, export) },
                                modifier = Modifier.weight(1f).height(48.dp)
                            ) {
                                Icon(Icons.Default.PictureAsPdf, contentDescription = null, modifier = Modifier.size(18.dp))
                                Spacer(modifier = Modifier.width(6.dp))
                                Text("PDF")
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun RollListCard(
    title: String,
    rolls: List<String>,
    accent: androidx.compose.ui.graphics.Color,
    onCopy: () -> Unit
) {
    Card(
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(title, color = accent, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold, modifier = Modifier.weight(1f))
                TextButton(onClick = onCopy) {
                    Icon(Icons.Default.ContentCopy, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(modifier = Modifier.width(4.dp))
                    Text("Copy")
                }
            }
            Text(
                text = if (rolls.isEmpty()) "None" else rolls.joinToString(", "),
                style = MaterialTheme.typography.bodyLarge
            )
        }
    }
}
