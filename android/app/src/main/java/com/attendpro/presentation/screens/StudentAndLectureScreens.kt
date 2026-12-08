package com.attendpro.presentation.screens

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
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.attendpro.data.remote.dto.CreateStudentRequestDto
import com.attendpro.domain.model.*
import com.attendpro.presentation.components.*
import com.attendpro.presentation.theme.*
import com.attendpro.presentation.viewmodel.AttendanceUiState
import com.attendpro.presentation.viewmodel.ManagementUiState
import java.time.LocalDate

@Composable
fun StudentManagementScreen(
    currentUserRole: UserRole,
    attState: AttendanceUiState,
    mgmtState: ManagementUiState,
    onBack: () -> Unit,
    onSearch: (Long?, String) -> Unit,
    onCreateStudent: (CreateStudentRequestDto) -> Unit,
    onImportCsv: (String) -> Unit,
    onToggleActive: (StudentItem, Boolean, String?) -> Unit,
    onReplaceIdCard: (Long, String?, String) -> Unit,
    onLoadIdHistory: (Long) -> Unit,
    onClearMessages: () -> Unit
) {
    var query by remember { mutableStateOf("") }
    var selectedClassId by remember { mutableStateOf<Long?>(null) }
    var showCreateDialog by remember { mutableStateOf(false) }
    var showCsvDialog by remember { mutableStateOf(false) }
    var replaceTarget by remember { mutableStateOf<StudentItem?>(null) }
    var historyTarget by remember { mutableStateOf<StudentItem?>(null) }
    val isAdmin = currentUserRole == UserRole.ADMIN

    Scaffold(
        topBar = {
            AttendProTopBar(
                title = "Student Registry",
                subtitle = "${mgmtState.students.size} students",
                onBack = onBack,
                actions = {
                    if (isAdmin) {
                        IconButton(onClick = { showCsvDialog = true }) {
                            Icon(Icons.Default.UploadFile, contentDescription = "Import CSV")
                        }
                    }
                    IconButton(onClick = { onSearch(selectedClassId, query) }) {
                        Icon(Icons.Default.Refresh, contentDescription = "Refresh")
                    }
                }
            )
        },
        floatingActionButton = {
            if (isAdmin) {
                ExtendedFloatingActionButton(
                    onClick = { showCreateDialog = true },
                    icon = { Icon(Icons.Default.PersonAdd, contentDescription = null) },
                    text = { Text("Register Student") }
                )
            }
        }
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .consumeWindowInsets(innerPadding)
        ) {
            Column(modifier = Modifier.padding(horizontal = 16.dp, vertical = 10.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                if (mgmtState.error != null) {
                    ErrorBanner(mgmtState.error, onDismiss = onClearMessages)
                }
                if (mgmtState.statusMessage != null) {
                    Card(colors = CardDefaults.cardColors(containerColor = SuccessGreen.copy(alpha = 0.16f))) {
                        Row(modifier = Modifier.fillMaxWidth().padding(12.dp), verticalAlignment = Alignment.CenterVertically) {
                            Text(mgmtState.statusMessage, color = SuccessGreen, modifier = Modifier.weight(1f))
                            IconButton(onClick = onClearMessages) { Icon(Icons.Default.Close, contentDescription = "Dismiss") }
                        }
                    }
                }
                OutlinedTextField(
                    value = query,
                    onValueChange = {
                        query = it
                        onSearch(selectedClassId, it)
                    },
                    label = { Text("Search name, enrollment, roll no. or barcode") },
                    leadingIcon = { Icon(Icons.Default.Search, contentDescription = null) },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                if (attState.classes.isNotEmpty()) {
                    Row(
                        modifier = Modifier.horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        FilterChip(
                            selected = selectedClassId == null,
                            onClick = {
                                selectedClassId = null
                                onSearch(null, query)
                            },
                            label = { Text("All Classes") }
                        )
                        attState.classes.forEach { c ->
                            FilterChip(
                                selected = selectedClassId == c.id,
                                onClick = {
                                    selectedClassId = c.id
                                    onSearch(c.id, query)
                                },
                                label = { Text("${c.name} ${c.division}") }
                            )
                        }
                    }
                }
            }

            if (mgmtState.isLoading) {
                LinearProgressIndicator(modifier = Modifier.fillMaxWidth())
            }

            LazyColumn(
                contentPadding = PaddingValues(start = 16.dp, end = 16.dp, bottom = 90.dp, top = 4.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                items(mgmtState.students, key = { it.id }) { student ->
                    Card(
                        shape = RoundedCornerShape(16.dp),
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                StudentAvatar(student.fullName, student.photoUrl, size = 50.dp)
                                Spacer(modifier = Modifier.width(12.dp))
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(student.fullName, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                                    Text("Roll ${student.rollNumber} • Enr: ${student.enrollmentNumber}", style = MaterialTheme.typography.bodyMedium)
                                    Text(
                                        "${student.className} Div ${student.division} (Sem ${student.semester})",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                                Surface(
                                    color = (if (student.active) SuccessGreen else ErrorRed).copy(alpha = 0.18f),
                                    shape = RoundedCornerShape(50)
                                ) {
                                    Text(
                                        if (student.active) "ACTIVE" else "INACTIVE",
                                        color = if (student.active) SuccessGreen else ErrorRed,
                                        style = MaterialTheme.typography.labelSmall,
                                        fontWeight = FontWeight.Bold,
                                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                                    )
                                }
                            }
                            Surface(
                                color = MaterialTheme.colorScheme.surface,
                                shape = RoundedCornerShape(10.dp),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Icon(Icons.Default.QrCode2, contentDescription = null, tint = IndigoLight, modifier = Modifier.size(18.dp))
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Text(
                                        "ID Barcode: ${student.barcodeIdentifier} (v${student.idCardVersion})",
                                        style = MaterialTheme.typography.labelLarge,
                                        modifier = Modifier.weight(1f)
                                    )
                                }
                            }
                            if (isAdmin) {
                                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                    OutlinedButton(
                                        onClick = { replaceTarget = student },
                                        modifier = Modifier.weight(1f)
                                    ) {
                                        Icon(Icons.Default.CreditCard, contentDescription = null, modifier = Modifier.size(16.dp))
                                        Spacer(modifier = Modifier.width(4.dp))
                                        Text("Replace ID")
                                    }
                                    OutlinedButton(
                                        onClick = {
                                            historyTarget = student
                                            onLoadIdHistory(student.id)
                                        }
                                    ) {
                                        Text("History")
                                    }
                                    OutlinedButton(
                                        onClick = {
                                            onToggleActive(
                                                student,
                                                !student.active,
                                                if (student.active) "Deactivated by admin" else null
                                            )
                                        }
                                    ) {
                                        Text(if (student.active) "Deactivate" else "Activate")
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    if (showCreateDialog) {
        var fullName by remember { mutableStateOf("") }
        var enrollment by remember { mutableStateOf("") }
        var roll by remember { mutableStateOf("") }
        var barcode by remember { mutableStateOf("") }
        var selectedClass by remember { mutableStateOf(attState.classes.firstOrNull()) }

        AlertDialog(
            onDismissRequest = { showCreateDialog = false },
            title = { Text("Register Student") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(fullName, { fullName = it }, label = { Text("Full Name*") }, singleLine = true)
                    OutlinedTextField(enrollment, { enrollment = it }, label = { Text("Enrollment Number*") }, singleLine = true)
                    OutlinedTextField(roll, { roll = it }, label = { Text("Roll Number*") }, singleLine = true)
                    OutlinedTextField(
                        barcode,
                        { barcode = it },
                        label = { Text("Opaque Barcode ID (leave blank to auto-generate)") },
                        singleLine = true
                    )
                    if (attState.classes.isNotEmpty()) {
                        Text("Class:", style = MaterialTheme.typography.labelLarge)
                        attState.classes.forEach { c ->
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                RadioButton(selected = selectedClass?.id == c.id, onClick = { selectedClass = c })
                                Text("${c.name} Div ${c.division} (Sem ${c.semester})")
                            }
                        }
                    }
                }
            },
            confirmButton = {
                Button(
                    enabled = fullName.isNotBlank() && enrollment.isNotBlank() && roll.isNotBlank() && selectedClass != null,
                    onClick = {
                        val cls = selectedClass!!
                        onCreateStudent(
                            CreateStudentRequestDto(
                                fullName = fullName.trim(),
                                enrollmentNumber = enrollment.trim(),
                                rollNumber = roll.trim(),
                                classId = cls.id,
                                departmentId = 1L,
                                programId = 1L,
                                semester = cls.semester,
                                division = cls.division,
                                barcodeIdentifier = barcode.trim().ifBlank { null }
                            )
                        )
                        showCreateDialog = false
                    }
                ) { Text("Register") }
            },
            dismissButton = { TextButton(onClick = { showCreateDialog = false }) { Text("Cancel") } }
        )
    }

    if (showCsvDialog) {
        var csvText by remember {
            mutableStateOf("fullName,enrollmentNumber,rollNumber,classId,semester,division,barcodeIdentifier\nPriya Mehta,24CSE050,50,1,4,A,")
        }
        AlertDialog(
            onDismissRequest = { showCsvDialog = false },
            title = { Text("Import Students CSV") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(
                        "Columns: fullName,enrollmentNumber,rollNumber,classId,semester,division,barcodeIdentifier",
                        style = MaterialTheme.typography.labelSmall
                    )
                    OutlinedTextField(
                        value = csvText,
                        onValueChange = { csvText = it },
                        minLines = 5,
                        maxLines = 8,
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            },
            confirmButton = {
                Button(
                    enabled = csvText.isNotBlank(),
                    onClick = {
                        onImportCsv(csvText)
                        showCsvDialog = false
                    }
                ) { Text("Import") }
            },
            dismissButton = { TextButton(onClick = { showCsvDialog = false }) { Text("Cancel") } }
        )
    }

    replaceTarget?.let { target ->
        var newCode by remember { mutableStateOf("") }
        var reason by remember { mutableStateOf("Lost or damaged official college ID card") }
        AlertDialog(
            onDismissRequest = { replaceTarget = null },
            title = { Text("Replace ID Card — ${target.fullName}") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("Current Barcode: ${target.barcodeIdentifier} (v${target.idCardVersion})")
                    OutlinedTextField(
                        value = newCode,
                        onValueChange = { newCode = it },
                        label = { Text("New Barcode (blank = auto opaque ID)") },
                        singleLine = true
                    )
                    OutlinedTextField(
                        value = reason,
                        onValueChange = { reason = it },
                        label = { Text("Mandatory Replacement Reason*") },
                        minLines = 2
                    )
                }
            },
            confirmButton = {
                Button(
                    enabled = reason.isNotBlank(),
                    onClick = {
                        onReplaceIdCard(target.id, newCode, reason.trim())
                        replaceTarget = null
                    }
                ) { Text("Replace ID") }
            },
            dismissButton = { TextButton(onClick = { replaceTarget = null }) { Text("Cancel") } }
        )
    }

    historyTarget?.let { target ->
        AlertDialog(
            onDismissRequest = { historyTarget = null },
            title = { Text("ID Replacement History — ${target.fullName}") },
            text = {
                if (mgmtState.selectedStudentIdHistory.isEmpty()) {
                    Text("No replacement history recorded yet. Current card is v${target.idCardVersion}.")
                } else {
                    LazyColumn(modifier = Modifier.heightIn(max = 320.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        items(mgmtState.selectedStudentIdHistory) { h ->
                            Card(colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant)) {
                                Column(modifier = Modifier.padding(10.dp)) {
                                    Text("Version ${h.cardVersion}", style = MaterialTheme.typography.labelLarge)
                                    Text("Old: ${h.oldBarcodeIdentifier} -> New: ${h.newBarcodeIdentifier}")
                                    Text("Reason: ${h.reason}")
                                    Text("By ${h.replacedByName} at ${h.replacedAt}", style = MaterialTheme.typography.labelSmall)
                                }
                            }
                        }
                    }
                }
            },
            confirmButton = { TextButton(onClick = { historyTarget = null }) { Text("Close") } }
        )
    }
}

@Composable
fun LectureManagementScreen(
    userRole: UserRole,
    attState: AttendanceUiState,
    mgmtState: ManagementUiState,
    onBack: () -> Unit,
    onSelectSession: (LectureSessionItem) -> Unit,
    onCreateSession: (Long, String, String, String, String?) -> Unit,
    onOpenSession: (Long) -> Unit,
    onFinalizeSession: (Long) -> Unit,
    onReopenSession: (Long, String) -> Unit,
    onOpenScanner: (LectureSessionItem) -> Unit,
    onOpenAttendanceList: (LectureSessionItem) -> Unit,
    onOpenExport: (LectureSessionItem) -> Unit,
    onClearMessages: () -> Unit
) {
    var showCreateDialog by remember { mutableStateOf(false) }
    var reopenTarget by remember { mutableStateOf<LectureSessionItem?>(null) }

    Scaffold(
        topBar = {
            AttendProTopBar(
                title = "Lecture Sessions",
                subtitle = "${attState.sessions.size} lectures • 11:30 PM auto-lock",
                onBack = onBack
            )
        },
        floatingActionButton = {
            if (userRole == UserRole.FACULTY || userRole == UserRole.ADMIN) {
                ExtendedFloatingActionButton(
                    onClick = { showCreateDialog = true },
                    icon = { Icon(Icons.Default.AddCircleOutline, contentDescription = null) },
                    text = { Text("New Lecture") }
                )
            }
        }
    ) { innerPadding ->
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .consumeWindowInsets(innerPadding),
            contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 12.dp, bottom = 92.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            if (attState.error != null || mgmtState.error != null) {
                item { ErrorBanner(attState.error ?: mgmtState.error.orEmpty(), onDismiss = onClearMessages) }
            }
            val msg = attState.statusMessage ?: mgmtState.statusMessage
            if (msg != null) {
                item {
                    Card(colors = CardDefaults.cardColors(containerColor = SuccessGreen.copy(alpha = 0.16f))) {
                        Row(modifier = Modifier.fillMaxWidth().padding(12.dp), verticalAlignment = Alignment.CenterVertically) {
                            Text(msg, color = SuccessGreen, modifier = Modifier.weight(1f))
                            IconButton(onClick = onClearMessages) { Icon(Icons.Default.Close, contentDescription = "Dismiss") }
                        }
                    }
                }
            }

            items(attState.sessions, key = { it.id }) { session ->
                val isSelected = attState.selectedSession?.id == session.id
                Card(
                    shape = RoundedCornerShape(18.dp),
                    colors = CardDefaults.cardColors(
                        containerColor = if (isSelected) MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.28f)
                        else MaterialTheme.colorScheme.surfaceVariant
                    ),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text("${session.subjectCode} — ${session.subjectName}", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                                Text("${session.className} Div ${session.division} • ${session.facultyName}", style = MaterialTheme.typography.bodyMedium)
                                Text("${session.sessionDate} (${session.startTime} - ${session.endTime})", style = MaterialTheme.typography.labelSmall)
                            }
                            LectureStatusBadge(session.status)
                        }

                        if (!session.topic.isNullOrBlank()) {
                            Text("Topic: ${session.topic}", style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }

                        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                            Text("Present: ${session.presentScannedCount}", color = SuccessGreen, style = MaterialTheme.typography.labelLarge)
                            Text("Event: ${session.eventApprovedCount}", color = PurpleGlow, style = MaterialTheme.typography.labelLarge)
                            Text("Absent: ${session.absentCount}", color = ErrorRed, style = MaterialTheme.typography.labelLarge)
                            Text("${session.attendancePercentage}%", style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.Bold)
                        }

                        if (session.lockedAt != null) {
                            Text(
                                "Locked at ${session.lockedAt} (${session.lockReason ?: "Daily 11:30 PM lock"})",
                                style = MaterialTheme.typography.labelSmall,
                                color = ErrorRed
                            )
                        }
                        if (!session.reopenReason.isNullOrBlank()) {
                            Text("Reopen audit reason: ${session.reopenReason}", style = MaterialTheme.typography.labelSmall, color = WarningAmber)
                        }

                        Row(
                            modifier = Modifier.horizontalScroll(rememberScrollState()),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            if (session.status == LectureStatus.OPEN && userRole != UserRole.STUDENT) {
                                Button(onClick = { onOpenScanner(session) }) {
                                    Icon(Icons.Default.QrCodeScanner, contentDescription = null, modifier = Modifier.size(16.dp))
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Text("Scan IDs")
                                }
                            }
                            if (session.status == LectureStatus.SCHEDULED && (userRole == UserRole.FACULTY || userRole == UserRole.ADMIN || userRole == UserRole.CR)) {
                                Button(onClick = { onOpenSession(session.id) }) { Text("Open Session") }
                            }
                            if (session.status == LectureStatus.OPEN && (userRole == UserRole.FACULTY || userRole == UserRole.ADMIN)) {
                                OutlinedButton(onClick = { onFinalizeSession(session.id) }) { Text("Close & Mark Absent") }
                            }
                            if (session.status == LectureStatus.LOCKED && userRole == UserRole.ADMIN) {
                                OutlinedButton(onClick = { reopenTarget = session }) { Text("Reopen Locked") }
                            }
                            OutlinedButton(onClick = {
                                onSelectSession(session)
                                onOpenAttendanceList(session)
                            }) { Text("Attendance List") }
                            OutlinedButton(onClick = {
                                onSelectSession(session)
                                onOpenExport(session)
                            }) { Text("Export") }
                        }
                    }
                }
            }
        }
    }

    if (showCreateDialog) {
        var selectedSubject by remember { mutableStateOf(attState.classSubjects.firstOrNull()) }
        var date by remember { mutableStateOf(LocalDate.now().toString()) }
        var start by remember { mutableStateOf("09:00") }
        var end by remember { mutableStateOf("10:00") }
        var topic by remember { mutableStateOf("") }

        AlertDialog(
            onDismissRequest = { showCreateDialog = false },
            title = { Text("Create Lecture Session") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("Class & Subject:", style = MaterialTheme.typography.labelLarge)
                    attState.classSubjects.forEach { cs ->
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            RadioButton(selected = selectedSubject?.id == cs.id, onClick = { selectedSubject = cs })
                            Text("${cs.subjectCode} • ${cs.className} ${cs.division}")
                        }
                    }
                    OutlinedTextField(date, { date = it }, label = { Text("Date (YYYY-MM-DD)") }, singleLine = true)
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedTextField(start, { start = it }, label = { Text("Start HH:MM") }, singleLine = true, modifier = Modifier.weight(1f))
                        OutlinedTextField(end, { end = it }, label = { Text("End HH:MM") }, singleLine = true, modifier = Modifier.weight(1f))
                    }
                    OutlinedTextField(topic, { topic = it }, label = { Text("Lecture Topic (Optional)") }, singleLine = true)
                }
            },
            confirmButton = {
                Button(
                    enabled = selectedSubject != null && date.isNotBlank(),
                    onClick = {
                        onCreateSession(selectedSubject!!.id, date.trim(), start.trim(), end.trim(), topic.trim().ifBlank { null })
                        showCreateDialog = false
                    }
                ) { Text("Create & Open") }
            },
            dismissButton = { TextButton(onClick = { showCreateDialog = false }) { Text("Cancel") } }
        )
    }

    reopenTarget?.let { target ->
        var reason by remember { mutableStateOf("") }
        AlertDialog(
            onDismissRequest = { reopenTarget = null },
            title = { Text("Reopen Locked Lecture #${target.id}") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("Admin reopening requires a mandatory audit reason.", style = MaterialTheme.typography.bodyMedium)
                    OutlinedTextField(
                        value = reason,
                        onValueChange = { reason = it },
                        label = { Text("Mandatory Reopen Reason*") },
                        minLines = 2
                    )
                }
            },
            confirmButton = {
                Button(
                    enabled = reason.isNotBlank(),
                    onClick = {
                        onReopenSession(target.id, reason.trim())
                        reopenTarget = null
                    }
                ) { Text("Reopen") }
            },
            dismissButton = { TextButton(onClick = { reopenTarget = null }) { Text("Cancel") } }
        )
    }
}

@Composable
fun AttendanceListScreen(
    userRole: UserRole,
    attState: AttendanceUiState,
    onBack: () -> Unit,
    onRefresh: () -> Unit,
    onCorrectAttendance: (Long, AttendanceStatus, String) -> Unit,
    onOpenExport: () -> Unit,
    onClearMessages: () -> Unit
) {
    val session = attState.selectedSession
    var filterTab by remember { mutableIntStateOf(0) }
    var correctionStudent by remember { mutableStateOf<Pair<Long, String>?>(null) }
    val canCorrect = (userRole == UserRole.FACULTY || userRole == UserRole.ADMIN) && session?.status != LectureStatus.LOCKED

    Scaffold(
        topBar = {
            AttendProTopBar(
                title = session?.let { "${it.subjectCode} Attendance" } ?: "Session Attendance",
                subtitle = session?.let { "${it.className} Div ${it.division} • ${it.sessionDate}" },
                onBack = onBack,
                actions = {
                    IconButton(onClick = onOpenExport) { Icon(Icons.Default.IosShare, contentDescription = "Export") }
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
            if (session != null) {
                Row(
                    modifier = Modifier.fillMaxWidth().padding(16.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    StatMetricCard("Total", session.totalStudents.toString(), IndigoLight, Icons.Default.Groups, Modifier.weight(1f))
                    StatMetricCard("Present", session.presentScannedCount.toString(), SuccessGreen, Icons.Default.CheckCircle, Modifier.weight(1f))
                    StatMetricCard("Event", session.eventApprovedCount.toString(), PurpleGlow, Icons.Default.EmojiEvents, Modifier.weight(1f))
                    StatMetricCard("Absent", (session.absentCount + attState.unmarkedStudents.size).toString(), ErrorRed, Icons.Default.Cancel, Modifier.weight(1f))
                }
            }

            if (attState.error != null) {
                Box(modifier = Modifier.padding(horizontal = 16.dp)) { ErrorBanner(attState.error, onClearMessages) }
            }
            if (attState.statusMessage != null) {
                Card(
                    colors = CardDefaults.cardColors(containerColor = SuccessGreen.copy(alpha = 0.16f)),
                    modifier = Modifier.padding(horizontal = 16.dp, vertical = 4.dp).fillMaxWidth()
                ) {
                    Text(attState.statusMessage, color = SuccessGreen, modifier = Modifier.padding(12.dp))
                }
            }

            val tabs = listOf("All Records", "Present", "Event", "Absent / Unmarked")
            ScrollableTabRow(selectedTabIndex = filterTab, edgePadding = 16.dp) {
                tabs.forEachIndexed { idx, label ->
                    Tab(selected = filterTab == idx, onClick = { filterTab = idx }, text = { Text(label) })
                }
            }

            val filteredRecords = when (filterTab) {
                1 -> attState.sessionRecords.filter { it.status == AttendanceStatus.PRESENT_SCANNED }
                2 -> attState.sessionRecords.filter { it.status == AttendanceStatus.EVENT_APPROVED }
                3 -> attState.sessionRecords.filter { it.status == AttendanceStatus.ABSENT }
                else -> attState.sessionRecords
            }

            LazyColumn(
                contentPadding = PaddingValues(16.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                items(filteredRecords, key = { "rec-${it.id}" }) { rec ->
                    Card(
                        shape = RoundedCornerShape(16.dp),
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(modifier = Modifier.padding(14.dp), verticalAlignment = Alignment.CenterVertically) {
                            StudentAvatar(rec.studentName, rec.photoUrl, 44.dp)
                            Spacer(modifier = Modifier.width(12.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Text("${rec.rollNumber} • ${rec.studentName}", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold)
                                Text(rec.enrollmentNumber, style = MaterialTheme.typography.labelSmall)
                                Spacer(modifier = Modifier.height(4.dp))
                                AttendanceStatusBadge(rec.status)
                                if (!rec.remarks.isNullOrBlank()) {
                                    Text(rec.remarks, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                }
                            }
                            if (canCorrect && !rec.locked) {
                                IconButton(onClick = { correctionStudent = rec.studentId to rec.studentName }) {
                                    Icon(Icons.Default.Edit, contentDescription = "Correct Attendance")
                                }
                            } else if (rec.locked) {
                                Icon(Icons.Default.Lock, contentDescription = "Locked", tint = ErrorRed)
                            }
                        }
                    }
                }

                if (filterTab == 0 || filterTab == 3) {
                    items(attState.unmarkedStudents, key = { "unmarked-${it.id}" }) { st ->
                        Card(
                            shape = RoundedCornerShape(16.dp),
                            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Row(modifier = Modifier.padding(14.dp), verticalAlignment = Alignment.CenterVertically) {
                                StudentAvatar(st.fullName, st.photoUrl, 44.dp)
                                Spacer(modifier = Modifier.width(12.dp))
                                Column(modifier = Modifier.weight(1f)) {
                                    Text("${st.rollNumber} • ${st.fullName}", style = MaterialTheme.typography.titleMedium)
                                    Text("Not scanned yet • ${st.enrollmentNumber}", style = MaterialTheme.typography.bodyMedium, color = WarningAmber)
                                }
                                if (canCorrect) {
                                    TextButton(onClick = { correctionStudent = st.id to st.fullName }) {
                                        Text("Correct")
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    correctionStudent?.let { (studentId, studentName) ->
        var newStatus by remember { mutableStateOf(AttendanceStatus.PRESENT_SCANNED) }
        var reason by remember { mutableStateOf("") }
        AlertDialog(
            onDismissRequest = { correctionStudent = null },
            title = { Text("Correct Attendance — $studentName") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("Authorized correction is logged in audit history with mandatory reason.")
                    listOf(
                        AttendanceStatus.PRESENT_SCANNED,
                        AttendanceStatus.EVENT_APPROVED,
                        AttendanceStatus.ABSENT
                    ).forEach { st ->
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            RadioButton(selected = newStatus == st, onClick = { newStatus = st })
                            Text(st.name)
                        }
                    }
                    OutlinedTextField(
                        value = reason,
                        onValueChange = { reason = it },
                        label = { Text("Mandatory Correction Reason*") },
                        minLines = 2
                    )
                }
            },
            confirmButton = {
                Button(
                    enabled = reason.isNotBlank(),
                    onClick = {
                        onCorrectAttendance(studentId, newStatus, reason.trim())
                        correctionStudent = null
                    }
                ) { Text("Save Correction") }
            },
            dismissButton = { TextButton(onClick = { correctionStudent = null }) { Text("Cancel") } }
        )
    }
}
