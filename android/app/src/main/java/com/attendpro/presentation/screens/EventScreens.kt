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
import com.attendpro.data.remote.dto.CreateEventRequestDto
import com.attendpro.domain.model.*
import com.attendpro.presentation.components.*
import com.attendpro.presentation.theme.*
import com.attendpro.presentation.viewmodel.AttendanceUiState
import com.attendpro.presentation.viewmodel.ManagementUiState
import java.time.LocalDate

@Composable
fun EventManagementScreen(
    userRole: UserRole,
    mgmtState: ManagementUiState,
    onBack: () -> Unit,
    onRefresh: () -> Unit,
    onCreateEvent: (CreateEventRequestDto) -> Unit,
    onOpenParticipants: (EventItem) -> Unit,
    onOpenApprovals: () -> Unit,
    onClearMessages: () -> Unit
) {
    var showCreateDialog by remember { mutableStateOf(false) }
    val canManage = userRole == UserRole.FACULTY || userRole == UserRole.ADMIN

    Scaffold(
        topBar = {
            AttendProTopBar(
                title = "College Events",
                subtitle = "${mgmtState.events.size} official event(s)",
                onBack = onBack,
                actions = {
                    if (canManage) {
                        IconButton(onClick = onOpenApprovals) {
                            Icon(Icons.Default.FactCheck, contentDescription = "Approvals")
                        }
                    }
                    IconButton(onClick = onRefresh) { Icon(Icons.Default.Refresh, contentDescription = "Refresh") }
                }
            )
        },
        floatingActionButton = {
            if (canManage) {
                ExtendedFloatingActionButton(
                    onClick = { showCreateDialog = true },
                    icon = { Icon(Icons.Default.Add, contentDescription = null) },
                    text = { Text("Create Event") }
                )
            }
        }
    ) { innerPadding ->
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .consumeWindowInsets(innerPadding),
            contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 12.dp, bottom = 90.dp),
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

            if (userRole == UserRole.STUDENT && mgmtState.eventHistory.isNotEmpty()) {
                item {
                    Text("My Event Approval History", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                }
                items(mgmtState.eventHistory) { h ->
                    Card(colors = CardDefaults.cardColors(containerColor = PurpleGlow.copy(alpha = 0.14f))) {
                        Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                            Text(h.eventName, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                            Text("Lecture: ${h.subjectName} (${h.sessionDate}) • Decision: ${h.decision}")
                            Text("Approved by: ${h.facultyName} • Reason: ${h.reason}", style = MaterialTheme.typography.bodyMedium)
                        }
                    }
                }
            }

            items(mgmtState.events, key = { it.id }) { event ->
                Card(
                    shape = RoundedCornerShape(18.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Text(event.name, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                        if (!event.description.isNullOrBlank()) {
                            Text(event.description, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                        Text("Organizer: ${event.organizer} • Venue: ${event.venue}", style = MaterialTheme.typography.bodyMedium)
                        Text("Date: ${event.eventDate} (${event.startTime} - ${event.endTime})", style = MaterialTheme.typography.labelSmall)
                        Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                            Text("Total: ${event.totalParticipants}", style = MaterialTheme.typography.labelLarge)
                            Text("Pending: ${event.pendingCount}", color = WarningAmber, style = MaterialTheme.typography.labelLarge)
                            Text("Approved: ${event.approvedCount}", color = SuccessGreen, style = MaterialTheme.typography.labelLarge)
                            Text("Rejected: ${event.rejectedCount}", color = ErrorRed, style = MaterialTheme.typography.labelLarge)
                        }
                        if (userRole != UserRole.STUDENT) {
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                Button(onClick = { onOpenParticipants(event) }, modifier = Modifier.weight(1f)) {
                                    Text("Participants")
                                }
                                if (canManage) {
                                    OutlinedButton(onClick = onOpenApprovals) { Text("Review Queue") }
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    if (showCreateDialog) {
        var name by remember { mutableStateOf("") }
        var desc by remember { mutableStateOf("") }
        var organizer by remember { mutableStateOf("") }
        var venue by remember { mutableStateOf("") }
        var date by remember { mutableStateOf(LocalDate.now().toString()) }
        var start by remember { mutableStateOf("10:00") }
        var end by remember { mutableStateOf("16:00") }

        AlertDialog(
            onDismissRequest = { showCreateDialog = false },
            title = { Text("Create College Event") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(name, { name = it }, label = { Text("Event Name*") }, singleLine = true)
                    OutlinedTextField(organizer, { organizer = it }, label = { Text("Organizer*") }, singleLine = true)
                    OutlinedTextField(venue, { venue = it }, label = { Text("Venue*") }, singleLine = true)
                    OutlinedTextField(date, { date = it }, label = { Text("Date (YYYY-MM-DD)*") }, singleLine = true)
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedTextField(start, { start = it }, label = { Text("Start") }, singleLine = true, modifier = Modifier.weight(1f))
                        OutlinedTextField(end, { end = it }, label = { Text("End") }, singleLine = true, modifier = Modifier.weight(1f))
                    }
                    OutlinedTextField(desc, { desc = it }, label = { Text("Description") }, minLines = 2)
                }
            },
            confirmButton = {
                Button(
                    enabled = name.isNotBlank() && organizer.isNotBlank() && venue.isNotBlank(),
                    onClick = {
                        onCreateEvent(
                            CreateEventRequestDto(
                                name = name.trim(),
                                description = desc.trim().ifBlank { null },
                                organizer = organizer.trim(),
                                venue = venue.trim(),
                                eventDate = date.trim(),
                                startTime = start.trim(),
                                endTime = end.trim()
                            )
                        )
                        showCreateDialog = false
                    }
                ) { Text("Create") }
            },
            dismissButton = { TextButton(onClick = { showCreateDialog = false }) { Text("Cancel") } }
        )
    }
}

@Composable
fun EventParticipantListScreen(
    userRole: UserRole,
    mgmtState: ManagementUiState,
    onBack: () -> Unit,
    onSelectEvent: (EventItem) -> Unit,
    onAddParticipants: (Long, List<Long>, String?) -> Unit,
    onImportCsv: (Long, String) -> Unit,
    onClearMessages: () -> Unit
) {
    val selectedEvent = mgmtState.selectedEvent
    var showAddDialog by remember { mutableStateOf(false) }
    var showCsvDialog by remember { mutableStateOf(false) }

    Scaffold(
        topBar = {
            AttendProTopBar(
                title = "Event Participants",
                subtitle = selectedEvent?.name ?: "Select event",
                onBack = onBack,
                actions = {
                    if (selectedEvent != null && userRole != UserRole.STUDENT) {
                        IconButton(onClick = { showCsvDialog = true }) {
                            Icon(Icons.Default.UploadFile, contentDescription = "Import CSV")
                        }
                    }
                }
            )
        },
        floatingActionButton = {
            if (selectedEvent != null && userRole != UserRole.STUDENT) {
                ExtendedFloatingActionButton(
                    onClick = { showAddDialog = true },
                    icon = { Icon(Icons.Default.PersonAdd, contentDescription = null) },
                    text = { Text("Add Students") }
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
            if (userRole == UserRole.CR) {
                Card(
                    colors = CardDefaults.cardColors(containerColor = WarningAmber.copy(alpha = 0.14f)),
                    modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp)
                ) {
                    Text(
                        "CR submissions are queued as PENDING REVIEW. Only Faculty/Admin can approve event attendance.",
                        color = WarningAmber,
                        style = MaterialTheme.typography.bodyMedium,
                        modifier = Modifier.padding(12.dp)
                    )
                }
            }

            if (mgmtState.error != null) {
                Box(modifier = Modifier.padding(horizontal = 16.dp)) { ErrorBanner(mgmtState.error, onClearMessages) }
            }
            if (mgmtState.statusMessage != null) {
                Card(
                    colors = CardDefaults.cardColors(containerColor = SuccessGreen.copy(alpha = 0.16f)),
                    modifier = Modifier.padding(horizontal = 16.dp, vertical = 4.dp).fillMaxWidth()
                ) {
                    Text(mgmtState.statusMessage, color = SuccessGreen, modifier = Modifier.padding(12.dp))
                }
            }

            if (mgmtState.events.isNotEmpty()) {
                Row(
                    modifier = Modifier.horizontalScroll(rememberScrollState()).padding(horizontal = 16.dp, vertical = 6.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    mgmtState.events.forEach { ev ->
                        FilterChip(
                            selected = selectedEvent?.id == ev.id,
                            onClick = { onSelectEvent(ev) },
                            label = { Text(ev.name) }
                        )
                    }
                }
            }

            LazyColumn(
                contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 8.dp, bottom = 90.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                items(mgmtState.eventParticipants, key = { it.id }) { p ->
                    val (bg, fg) = when (p.approvalStatus) {
                        "APPROVED" -> SuccessGreen.copy(alpha = 0.16f) to SuccessGreen
                        "REJECTED" -> ErrorRed.copy(alpha = 0.16f) to ErrorRed
                        else -> WarningAmber.copy(alpha = 0.16f) to WarningAmber
                    }
                    Card(
                        shape = RoundedCornerShape(16.dp),
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(modifier = Modifier.padding(14.dp), verticalAlignment = Alignment.CenterVertically) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text("${p.rollNumber} • ${p.studentName}", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                                Text("${p.enrollmentNumber} • ${p.className}")
                                Text("Submitted by ${p.submittedByName}", style = MaterialTheme.typography.labelSmall)
                                if (!p.remarks.isNullOrBlank()) Text("Note: ${p.remarks}", style = MaterialTheme.typography.bodyMedium)
                            }
                            Surface(color = bg, shape = RoundedCornerShape(50)) {
                                Text(p.approvalStatus, color = fg, style = MaterialTheme.typography.labelSmall, fontWeight = FontWeight.Bold, modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp))
                            }
                        }
                    }
                }
            }
        }
    }

    if (showAddDialog && selectedEvent != null) {
        val selectedIds = remember { mutableStateListOf<Long>() }
        var remarks by remember { mutableStateOf("Representing college in ${selectedEvent.name}") }
        AlertDialog(
            onDismissRequest = { showAddDialog = false },
            title = { Text("Submit Participants") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(remarks, { remarks = it }, label = { Text("Submission Remarks") }, singleLine = true)
                    LazyColumn(modifier = Modifier.heightIn(max = 260.dp)) {
                        items(mgmtState.students) { st ->
                            val checked = st.id in selectedIds
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Checkbox(checked = checked, onCheckedChange = {
                                    if (it) selectedIds.add(st.id) else selectedIds.remove(st.id)
                                })
                                Text("${st.rollNumber} • ${st.fullName}")
                            }
                        }
                    }
                }
            },
            confirmButton = {
                Button(
                    enabled = selectedIds.isNotEmpty(),
                    onClick = {
                        onAddParticipants(selectedEvent.id, selectedIds.toList(), remarks.trim().ifBlank { null })
                        showAddDialog = false
                    }
                ) { Text("Submit (${selectedIds.size})") }
            },
            dismissButton = { TextButton(onClick = { showAddDialog = false }) { Text("Cancel") } }
        )
    }

    if (showCsvDialog && selectedEvent != null) {
        var csv by remember { mutableStateOf("enrollmentNumber,remarks\n24CSE001,Hackathon finalist") }
        AlertDialog(
            onDismissRequest = { showCsvDialog = false },
            title = { Text("Import Event Participants CSV") },
            text = {
                OutlinedTextField(csv, { csv = it }, minLines = 5, modifier = Modifier.fillMaxWidth())
            },
            confirmButton = {
                Button(enabled = csv.isNotBlank(), onClick = {
                    onImportCsv(selectedEvent.id, csv)
                    showCsvDialog = false
                }) { Text("Import") }
            },
            dismissButton = { TextButton(onClick = { showCsvDialog = false }) { Text("Cancel") } }
        )
    }
}

@Composable
fun FacultyApprovalScreen(
    userRole: UserRole,
    attState: AttendanceUiState,
    mgmtState: ManagementUiState,
    onBack: () -> Unit,
    onRefresh: () -> Unit,
    onDecide: (Long, Long, String, String) -> Unit,
    onClearMessages: () -> Unit
) {
    var selectedTab by remember { mutableIntStateOf(0) }
    var activeItem by remember { mutableStateOf<EventParticipantItem?>(null) }
    val canApprove = userRole == UserRole.FACULTY || userRole == UserRole.ADMIN

    Scaffold(
        topBar = {
            AttendProTopBar(
                title = "Event Approvals",
                subtitle = "${mgmtState.pendingApprovals.size} pending • Mandatory reason",
                onBack = onBack,
                actions = { IconButton(onClick = onRefresh) { Icon(Icons.Default.Refresh, contentDescription = "Refresh") } }
            )
        }
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .consumeWindowInsets(innerPadding)
        ) {
            if (mgmtState.error != null) {
                Box(modifier = Modifier.padding(16.dp)) { ErrorBanner(mgmtState.error, onClearMessages) }
            }
            if (mgmtState.statusMessage != null) {
                Card(
                    colors = CardDefaults.cardColors(containerColor = SuccessGreen.copy(alpha = 0.16f)),
                    modifier = Modifier.padding(horizontal = 16.dp, vertical = 6.dp).fillMaxWidth()
                ) {
                    Text(mgmtState.statusMessage, color = SuccessGreen, modifier = Modifier.padding(12.dp))
                }
            }

            TabRow(selectedTabIndex = selectedTab) {
                Tab(selected = selectedTab == 0, onClick = { selectedTab = 0 }, text = { Text("Pending (${mgmtState.pendingApprovals.size})") })
                Tab(selected = selectedTab == 1, onClick = { selectedTab = 1 }, text = { Text("History (${mgmtState.eventHistory.size})") })
            }

            LazyColumn(
                contentPadding = PaddingValues(16.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                if (selectedTab == 0) {
                    if (mgmtState.pendingApprovals.isEmpty()) {
                        item {
                            Card(colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant)) {
                                Text("No pending event attendance approvals.", modifier = Modifier.padding(18.dp))
                            }
                        }
                    }
                    items(mgmtState.pendingApprovals, key = { it.id }) { p ->
                        Card(
                            shape = RoundedCornerShape(16.dp),
                            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                Text(p.eventName, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold, color = PurpleGlow)
                                Text("${p.rollNumber} • ${p.studentName} (${p.enrollmentNumber})")
                                Text("${p.className} • Event Date: ${p.eventDate} • Submitted by ${p.submittedByName}", style = MaterialTheme.typography.labelSmall)
                                if (!p.remarks.isNullOrBlank()) Text("Remarks: ${p.remarks}", style = MaterialTheme.typography.bodyMedium)
                                if (canApprove) {
                                    Button(onClick = { activeItem = p }, modifier = Modifier.fillMaxWidth()) {
                                        Text("Approve / Reject with Reason")
                                    }
                                }
                            }
                        }
                    }
                } else {
                    items(mgmtState.eventHistory, key = { it.id }) { h ->
                        val approved = h.decision == "APPROVED"
                        Card(
                            shape = RoundedCornerShape(16.dp),
                            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Text(h.eventName, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold, modifier = Modifier.weight(1f))
                                    Text(h.decision, color = if (approved) SuccessGreen else ErrorRed, fontWeight = FontWeight.Bold)
                                }
                                Text("${h.rollNumber} • ${h.studentName} (${h.subjectName} on ${h.sessionDate})")
                                Text("Reason: ${h.reason}", style = MaterialTheme.typography.bodyMedium)
                                Text("By ${h.facultyName} • ${h.decidedAt}", style = MaterialTheme.typography.labelSmall)
                            }
                        }
                    }
                }
            }
        }
    }

    activeItem?.let { item ->
        var selectedSession by remember { mutableStateOf(attState.selectedSession ?: attState.sessions.firstOrNull()) }
        var reason by remember { mutableStateOf("") }

        AlertDialog(
            onDismissRequest = { activeItem = null },
            title = { Text("Event Decision — ${item.studentName}") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("Select Lecture Session:", style = MaterialTheme.typography.labelLarge)
                    if (attState.sessions.isEmpty()) {
                        Text("No lecture sessions available. Create a lecture session first.", color = ErrorRed)
                    } else {
                        LazyColumn(modifier = Modifier.heightIn(max = 160.dp)) {
                            items(attState.sessions) { s ->
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    RadioButton(selected = selectedSession?.id == s.id, onClick = { selectedSession = s })
                                    Text("${s.subjectCode} • ${s.sessionDate} (${s.status})")
                                }
                            }
                        }
                    }
                    OutlinedTextField(
                        value = reason,
                        onValueChange = { reason = it },
                        label = { Text("Mandatory Approval/Rejection Reason*") },
                        minLines = 2
                    )
                }
            },
            confirmButton = {
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedButton(
                        enabled = selectedSession != null && reason.isNotBlank(),
                        onClick = {
                            onDecide(item.id, selectedSession!!.id, "REJECTED", reason.trim())
                            activeItem = null
                        }
                    ) { Text("Reject", color = ErrorRed) }
                    Button(
                        enabled = selectedSession != null && reason.isNotBlank(),
                        onClick = {
                            onDecide(item.id, selectedSession!!.id, "APPROVED", reason.trim())
                            activeItem = null
                        }
                    ) { Text("Approve") }
                }
            },
            dismissButton = { TextButton(onClick = { activeItem = null }) { Text("Cancel") } }
        )
    }
}
