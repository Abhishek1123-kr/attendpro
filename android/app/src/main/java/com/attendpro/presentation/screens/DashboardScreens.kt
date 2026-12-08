package com.attendpro.presentation.screens

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.attendpro.domain.model.*
import com.attendpro.presentation.components.*
import com.attendpro.presentation.theme.*
import com.attendpro.presentation.viewmodel.AttendanceUiState
import com.attendpro.presentation.viewmodel.ManagementUiState

data class DashboardNavigator(
    val toStudents: () -> Unit,
    val toScanner: () -> Unit,
    val toLectures: () -> Unit,
    val toAttendanceList: (Long?) -> Unit,
    val toEvents: () -> Unit,
    val toEventParticipants: () -> Unit,
    val toFacultyApproval: () -> Unit,
    val toHistory: () -> Unit,
    val toAnalytics: () -> Unit,
    val toExport: (Long?) -> Unit,
    val toNotifications: () -> Unit,
    val toProfile: () -> Unit,
    val toSettings: () -> Unit,
    val toHelp: () -> Unit
)

@Composable
private fun DashboardTopActions(
    unreadCount: Int,
    onNotifications: () -> Unit,
    onProfile: () -> Unit,
    onSettings: () -> Unit
) {
    IconButton(onClick = onNotifications) {
        BadgedBox(badge = {
            if (unreadCount > 0) Badge { Text(unreadCount.toString()) }
        }) {
            Icon(Icons.Default.Notifications, contentDescription = "Notifications")
        }
    }
    IconButton(onClick = onProfile) {
        Icon(Icons.Default.AccountCircle, contentDescription = "Profile")
    }
    IconButton(onClick = onSettings) {
        Icon(Icons.Default.Settings, contentDescription = "Settings")
    }
}

@Composable
fun AdminDashboardScreen(
    user: UserProfile,
    attState: AttendanceUiState,
    mgmtState: ManagementUiState,
    pendingSyncCount: Int,
    unreadNotifications: Int,
    nav: DashboardNavigator,
    onRefresh: () -> Unit,
    onTriggerLockNow: () -> Unit,
    onAssignCr: (Long, Long) -> Unit,
    onCreateUser: (String, String, String, UserRole, String) -> Unit,
    onToggleUserActive: (UserProfile) -> Unit
) {
    var showAuditDialog by remember { mutableStateOf(false) }
    var showUsersDialog by remember { mutableStateOf(false) }
    var showCrDialog by remember { mutableStateOf(false) }

    Scaffold(
        topBar = {
            AttendProTopBar(
                title = "Admin Console",
                subtitle = user.institutionName,
                actions = {
                    IconButton(onClick = onRefresh) { Icon(Icons.Default.Refresh, contentDescription = "Refresh") }
                    DashboardTopActions(unreadNotifications, nav.toNotifications, nav.toProfile, nav.toSettings)
                }
            )
        }
    ) { innerPadding ->
        LazyColumn(
            modifier = Modifier.fillMaxSize().consumeWindowInsets(innerPadding),
            contentPadding = PaddingValues(
                start = 16.dp, end = 16.dp,
                top = innerPadding.calculateTopPadding() + 12.dp,
                bottom = innerPadding.calculateBottomPadding() + 24.dp
            ),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            item {
                HeroGradientBanner(
                    title = "Welcome, ${user.fullName}",
                    subtitle = "Full institutional governance, student registry, 11:30 PM attendance locks, and audit compliance.",
                    badgeText = "ADMINISTRATOR"
                )
            }

            if (mgmtState.statusMessage != null) {
                item {
                    Card(colors = CardDefaults.cardColors(containerColor = SuccessGreen.copy(alpha = 0.16f))) {
                        Text(mgmtState.statusMessage, modifier = Modifier.padding(12.dp), color = SuccessGreen)
                    }
                }
            }

            item {
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
                    StatMetricCard(
                        label = "Students",
                        value = mgmtState.students.size.toString(),
                        accent = IndigoLight,
                        icon = Icons.Default.School,
                        modifier = Modifier.weight(1f)
                    )
                    StatMetricCard(
                        label = "Sessions",
                        value = attState.sessions.size.toString(),
                        accent = PurpleGlow,
                        icon = Icons.Default.Class,
                        modifier = Modifier.weight(1f)
                    )
                }
            }

            item {
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
                    StatMetricCard(
                        label = "Overall %",
                        value = "${mgmtState.analytics?.overallClassroomPercentage ?: 0.0}%",
                        accent = SuccessGreen,
                        icon = Icons.Default.TrendingUp,
                        modifier = Modifier.weight(1f)
                    )
                    StatMetricCard(
                        label = "Pending Approvals",
                        value = mgmtState.pendingApprovals.size.toString(),
                        accent = WarningAmber,
                        icon = Icons.Default.PendingActions,
                        modifier = Modifier.weight(1f)
                    )
                }
            }

            item {
                Text("Administration", style = MaterialTheme.typography.titleMedium, modifier = Modifier.padding(top = 4.dp))
            }

            item {
                DashboardActionTile(
                    title = "Student Management & ID Cards",
                    subtitle = "Register students, CSV import, replace lost/damaged IDs",
                    icon = Icons.Default.Badge,
                    accent = IndigoLight,
                    onClick = nav.toStudents
                )
            }
            item {
                DashboardActionTile(
                    title = "User Accounts & Roles",
                    subtitle = "${mgmtState.users.size} accounts • Activate/deactivate or add faculty & CRs",
                    icon = Icons.Default.ManageAccounts,
                    accent = PurpleGlow,
                    onClick = { showUsersDialog = true }
                )
            }
            item {
                DashboardActionTile(
                    title = "Assign Class Representatives (CR)",
                    subtitle = "Map authorized CRs to specific classes & divisions",
                    icon = Icons.Default.SupervisorAccount,
                    accent = CyanBeam,
                    onClick = { showCrDialog = true }
                )
            }
            item {
                DashboardActionTile(
                    title = "Lecture Sessions & Locked Reopening",
                    subtitle = "Manage sessions, view LOCKED records, reopen with mandatory reason",
                    icon = Icons.Default.LockOpen,
                    accent = ErrorRed,
                    onClick = nav.toLectures
                )
            }
            item {
                DashboardActionTile(
                    title = "Trigger Daily 11:30 PM Lock Now",
                    subtitle = "Idempotently lock eligible past/today sessions & mark absentees",
                    icon = Icons.Default.LockClock,
                    accent = WarningAmber,
                    onClick = onTriggerLockNow
                )
            }
            item {
                DashboardActionTile(
                    title = "Immutable Audit Logs",
                    subtitle = "${mgmtState.auditLogs.size} recent security & attendance events",
                    icon = Icons.Default.HistoryEdu,
                    accent = PendingBlue,
                    onClick = { showAuditDialog = true }
                )
            }
            item {
                DashboardActionTile(
                    title = "Barcode Scanner (${pendingSyncCount} offline queued)",
                    subtitle = "Scan official student IDs or sync queued scans",
                    icon = Icons.Default.QrCodeScanner,
                    accent = SuccessGreen,
                    onClick = nav.toScanner
                )
            }
            item {
                DashboardActionTile(
                    title = "Events & Faculty Approvals",
                    subtitle = "Manage events and review participant requests",
                    icon = Icons.Default.EventAvailable,
                    accent = PurpleGlow,
                    onClick = nav.toEvents
                )
            }
            item {
                DashboardActionTile(
                    title = "Attendance Analytics & Policy",
                    subtitle = "Threshold policy, subject reports & low-attendance alerts",
                    icon = Icons.Default.BarChart,
                    accent = IndigoLight,
                    onClick = nav.toAnalytics
                )
            }
            item {
                DashboardActionTile(
                    title = "Reports, Export & History",
                    subtitle = "Roll-number copy, ShareSheet, CSV & PDF reports",
                    icon = Icons.Default.IosShare,
                    accent = SuccessGreen,
                    onClick = { nav.toExport(attState.selectedSession?.id) }
                )
            }
            item {
                DashboardActionTile(
                    title = "Help & About AttendPro",
                    subtitle = "System architecture & integration scope",
                    icon = Icons.Default.Info,
                    accent = SoftSlateText,
                    onClick = nav.toHelp
                )
            }
        }
    }

    if (showAuditDialog) {
        AlertDialog(
            onDismissRequest = { showAuditDialog = false },
            title = { Text("Immutable Audit Logs") },
            text = {
                LazyColumn(modifier = Modifier.heightIn(max = 380.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    items(mgmtState.auditLogs.size) { idx ->
                        val log = mgmtState.auditLogs[idx]
                        Card(colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant)) {
                            Column(modifier = Modifier.padding(10.dp)) {
                                Text("${log.actionType} (${log.entityType})", style = MaterialTheme.typography.labelLarge)
                                Text("By: ${log.actorName} [${log.actorRole}]", style = MaterialTheme.typography.bodyMedium)
                                if (!log.reason.isNullOrBlank()) Text("Reason: ${log.reason}", style = MaterialTheme.typography.bodyMedium)
                                Text(log.createdAt, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            }
                        }
                    }
                }
            },
            confirmButton = { TextButton(onClick = { showAuditDialog = false }) { Text("Close") } }
        )
    }

    if (showUsersDialog) {
        var newUsername by remember { mutableStateOf("") }
        var newEmail by remember { mutableStateOf("") }
        var newName by remember { mutableStateOf("") }
        var newPass by remember { mutableStateOf("") }
        var newRole by remember { mutableStateOf(UserRole.FACULTY) }

        AlertDialog(
            onDismissRequest = { showUsersDialog = false },
            title = { Text("Manage User Accounts") },
            text = {
                LazyColumn(modifier = Modifier.heightIn(max = 420.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    item {
                        Text("Create User", style = MaterialTheme.typography.labelLarge)
                        OutlinedTextField(newName, { newName = it }, label = { Text("Full Name") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                        OutlinedTextField(newUsername, { newUsername = it }, label = { Text("Username") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                        OutlinedTextField(newEmail, { newEmail = it }, label = { Text("Email") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                        OutlinedTextField(newPass, { newPass = it }, label = { Text("Password") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                        Row(horizontalArrangement = Arrangement.spacedBy(6.dp), modifier = Modifier.padding(vertical = 6.dp)) {
                            UserRole.entries.forEach { role ->
                                FilterChip(
                                    selected = newRole == role,
                                    onClick = { newRole = role },
                                    label = { Text(role.name) }
                                )
                            }
                        }
                        Button(
                            onClick = {
                                if (newUsername.isNotBlank() && newEmail.isNotBlank() && newName.isNotBlank() && newPass.isNotBlank()) {
                                    onCreateUser(newUsername, newEmail, newName, newRole, newPass)
                                    newUsername = ""; newEmail = ""; newName = ""; newPass = ""
                                }
                            },
                            modifier = Modifier.fillMaxWidth()
                        ) { Text("Add Account") }
                        HorizontalDivider(modifier = Modifier.padding(vertical = 8.dp))
                    }
                    items(mgmtState.users.size) { idx ->
                        val u = mgmtState.users[idx]
                        Card(colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant)) {
                            Row(modifier = Modifier.padding(10.dp), verticalAlignment = Alignment.CenterVertically) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(u.fullName, style = MaterialTheme.typography.labelLarge)
                                    Text("${u.username} • ${u.role}", style = MaterialTheme.typography.bodyMedium)
                                }
                                Switch(checked = u.active, onCheckedChange = { onToggleUserActive(u) })
                            }
                        }
                    }
                }
            },
            confirmButton = { TextButton(onClick = { showUsersDialog = false }) { Text("Done") } }
        )
    }

    if (showCrDialog) {
        val crCandidates = mgmtState.users.filter { it.role == UserRole.CR && it.active }
        var selectedClass by remember { mutableStateOf(attState.classes.firstOrNull()) }
        var selectedCr by remember { mutableStateOf(crCandidates.firstOrNull()) }
        AlertDialog(
            onDismissRequest = { showCrDialog = false },
            title = { Text("Assign CR to Class") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("Select Class:", style = MaterialTheme.typography.labelLarge)
                    attState.classes.forEach { c ->
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            RadioButton(selected = selectedClass?.id == c.id, onClick = { selectedClass = c })
                            Text("${c.name} Div ${c.division} (CR: ${c.crName ?: "None"})")
                        }
                    }
                    Text("Select CR User:", style = MaterialTheme.typography.labelLarge)
                    if (crCandidates.isEmpty()) {
                        Text("No active CR role users found.", color = WarningAmber)
                    } else {
                        crCandidates.forEach { cr ->
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                RadioButton(selected = selectedCr?.id == cr.id, onClick = { selectedCr = cr })
                                Text("${cr.fullName} (${cr.username})")
                            }
                        }
                    }
                }
            },
            confirmButton = {
                Button(
                    enabled = selectedClass != null && selectedCr != null,
                    onClick = {
                        onAssignCr(selectedClass!!.id, selectedCr!!.id)
                        showCrDialog = false
                    }
                ) { Text("Assign CR") }
            },
            dismissButton = { TextButton(onClick = { showCrDialog = false }) { Text("Cancel") } }
        )
    }
}

@Composable
fun FacultyDashboardScreen(
    user: UserProfile,
    attState: AttendanceUiState,
    mgmtState: ManagementUiState,
    pendingSyncCount: Int,
    unreadNotifications: Int,
    nav: DashboardNavigator,
    onRefresh: () -> Unit
) {
    Scaffold(
        topBar = {
            AttendProTopBar(
                title = "Faculty Portal",
                subtitle = user.fullName,
                actions = {
                    IconButton(onClick = onRefresh) { Icon(Icons.Default.Refresh, contentDescription = "Refresh") }
                    DashboardTopActions(unreadNotifications, nav.toNotifications, nav.toProfile, nav.toSettings)
                }
            )
        }
    ) { innerPadding ->
        LazyColumn(
            modifier = Modifier.fillMaxSize().consumeWindowInsets(innerPadding),
            contentPadding = PaddingValues(
                start = 16.dp, end = 16.dp,
                top = innerPadding.calculateTopPadding() + 12.dp,
                bottom = innerPadding.calculateBottomPadding() + 24.dp
            ),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            item {
                HeroGradientBanner(
                    title = "Faculty Attendance Hub",
                    subtitle = "${attState.classSubjects.size} assigned subjects • Approve event attendance & manage lecture sessions.",
                    badgeText = "FACULTY"
                )
            }
            item {
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
                    StatMetricCard(
                        label = "Active Lectures",
                        value = attState.sessions.count { it.status == LectureStatus.OPEN }.toString(),
                        accent = SuccessGreen,
                        icon = Icons.Default.PlayCircle,
                        modifier = Modifier.weight(1f)
                    )
                    StatMetricCard(
                        label = "Event Requests",
                        value = mgmtState.pendingApprovals.size.toString(),
                        accent = WarningAmber,
                        icon = Icons.Default.Approval,
                        modifier = Modifier.weight(1f)
                    )
                }
            }
            item {
                DashboardActionTile(
                    title = "Create & Manage Lectures",
                    subtitle = "Start lecture sessions, open/finalize attendance",
                    icon = Icons.Default.CoPresent,
                    accent = IndigoLight,
                    onClick = nav.toLectures
                )
            }
            item {
                DashboardActionTile(
                    title = "Scan Student ID Barcodes",
                    subtitle = "Open CameraX + ML Kit scanner (${pendingSyncCount} pending sync)",
                    icon = Icons.Default.QrCodeScanner,
                    accent = SuccessGreen,
                    onClick = nav.toScanner
                )
            }
            item {
                DashboardActionTile(
                    title = "Faculty Event Approvals (${mgmtState.pendingApprovals.size})",
                    subtitle = "Approve/reject event participants with mandatory reason",
                    icon = Icons.Default.FactCheck,
                    accent = PurpleGlow,
                    onClick = nav.toFacultyApproval
                )
            }
            item {
                DashboardActionTile(
                    title = "Event Management & Participant Lists",
                    subtitle = "Create college events or import participant CSVs",
                    icon = Icons.Default.Event,
                    accent = CyanBeam,
                    onClick = nav.toEvents
                )
            }
            item {
                DashboardActionTile(
                    title = "Attendance List & Absentees",
                    subtitle = "Inspect scanned vs event-approved vs absent & correct records",
                    icon = Icons.Default.Checklist,
                    accent = IndigoLight,
                    onClick = { nav.toAttendanceList(attState.selectedSession?.id) }
                )
            }
            item {
                DashboardActionTile(
                    title = "Analytics & Attendance Thresholds",
                    subtitle = "Subject-wise trends & students below threshold",
                    icon = Icons.Default.Analytics,
                    accent = WarningAmber,
                    onClick = nav.toAnalytics
                )
            }
            item {
                DashboardActionTile(
                    title = "Attendance History & Export",
                    subtitle = "Full audit history and CSV/PDF report generation",
                    icon = Icons.Default.Assessment,
                    accent = SuccessGreen,
                    onClick = nav.toHistory
                )
            }
        }
    }
}

@Composable
fun CrDashboardScreen(
    user: UserProfile,
    attState: AttendanceUiState,
    pendingSyncCount: Int,
    unreadNotifications: Int,
    nav: DashboardNavigator,
    onRefresh: () -> Unit,
    onSyncOffline: () -> Unit
) {
    val openSessions = attState.sessions.filter { it.status == LectureStatus.OPEN }
    Scaffold(
        topBar = {
            AttendProTopBar(
                title = "CR Scanner Console",
                subtitle = user.assignedClassName ?: "Assigned Class",
                actions = {
                    IconButton(onClick = onRefresh) { Icon(Icons.Default.Refresh, contentDescription = "Refresh") }
                    DashboardTopActions(unreadNotifications, nav.toNotifications, nav.toProfile, nav.toSettings)
                }
            )
        }
    ) { innerPadding ->
        LazyColumn(
            modifier = Modifier.fillMaxSize().consumeWindowInsets(innerPadding),
            contentPadding = PaddingValues(
                start = 16.dp, end = 16.dp,
                top = innerPadding.calculateTopPadding() + 12.dp,
                bottom = innerPadding.calculateBottomPadding() + 24.dp
            ),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            item {
                HeroGradientBanner(
                    title = "Class Representative Desk",
                    subtitle = "Scoped strictly to ${user.assignedClassName ?: "your assigned class"}. Scan official IDs & export roll lists in one tap.",
                    badgeText = "CR • SCAN & EXPORT"
                )
            }
            if (pendingSyncCount > 0) {
                item {
                    Card(colors = CardDefaults.cardColors(containerColor = PendingBlue.copy(alpha = 0.2f))) {
                        Row(modifier = Modifier.padding(14.dp), verticalAlignment = Alignment.CenterVertically) {
                            Icon(Icons.Default.CloudUpload, contentDescription = null, tint = PendingBlue)
                            Spacer(modifier = Modifier.width(10.dp))
                            Text("$pendingSyncCount offline scan(s) pending server sync", modifier = Modifier.weight(1f))
                            TextButton(onClick = onSyncOffline) { Text("Sync Now") }
                        }
                    }
                }
            }
            item {
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
                    StatMetricCard(
                        label = "Open Lectures",
                        value = openSessions.size.toString(),
                        accent = SuccessGreen,
                        icon = Icons.Default.Schedule,
                        modifier = Modifier.weight(1f)
                    )
                    StatMetricCard(
                        label = "Selected Present",
                        value = (attState.selectedSession?.presentScannedCount ?: 0L).toString(),
                        accent = IndigoLight,
                        icon = Icons.Default.HowToReg,
                        modifier = Modifier.weight(1f)
                    )
                }
            }
            item {
                Button(
                    onClick = nav.toScanner,
                    modifier = Modifier.fillMaxWidth().height(56.dp),
                    shape = RoundedCornerShape(16.dp)
                ) {
                    Icon(Icons.Default.QrCodeScanner, contentDescription = null)
                    Spacer(modifier = Modifier.width(10.dp))
                    Text("Open ID Barcode Scanner", style = MaterialTheme.typography.titleMedium)
                }
            }
            item {
                DashboardActionTile(
                    title = "Select Active Subject & Lecture",
                    subtitle = attState.selectedSession?.let { "${it.subjectCode} • ${it.sessionDate} (${it.status})" } ?: "Tap to choose active lecture",
                    icon = Icons.Default.Class,
                    accent = IndigoLight,
                    onClick = nav.toLectures
                )
            }
            item {
                DashboardActionTile(
                    title = "Present & Absent Student Lists",
                    subtitle = "Verify scanned students, event-approved & absentees",
                    icon = Icons.Default.FormatListBulleted,
                    accent = SuccessGreen,
                    onClick = { nav.toAttendanceList(attState.selectedSession?.id) }
                )
            }
            item {
                DashboardActionTile(
                    title = "One-Tap Export to Subject Teacher",
                    subtitle = "Copy roll numbers, share via Sharesheet, CSV & PDF",
                    icon = Icons.Default.IosShare,
                    accent = PurpleGlow,
                    onClick = { nav.toExport(attState.selectedSession?.id) }
                )
            }
            item {
                DashboardActionTile(
                    title = "Submit Event Participant List",
                    subtitle = "Submit participants for faculty approval (faculty approval required)",
                    icon = Icons.Default.Groups,
                    accent = CyanBeam,
                    onClick = nav.toEventParticipants
                )
            }
            item {
                DashboardActionTile(
                    title = "Attendance History",
                    subtitle = "View past sessions and LOCKED status",
                    icon = Icons.Default.History,
                    accent = WarningAmber,
                    onClick = nav.toHistory
                )
            }
        }
    }
}

@Composable
fun StudentDashboardScreen(
    user: UserProfile,
    attState: AttendanceUiState,
    mgmtState: ManagementUiState,
    unreadNotifications: Int,
    nav: DashboardNavigator,
    onRefresh: () -> Unit
) {
    val analytics = mgmtState.analytics
    Scaffold(
        topBar = {
            AttendProTopBar(
                title = "My Attendance",
                subtitle = user.fullName,
                actions = {
                    IconButton(onClick = onRefresh) { Icon(Icons.Default.Refresh, contentDescription = "Refresh") }
                    DashboardTopActions(unreadNotifications, nav.toNotifications, nav.toProfile, nav.toSettings)
                }
            )
        }
    ) { innerPadding ->
        LazyColumn(
            modifier = Modifier.fillMaxSize().consumeWindowInsets(innerPadding),
            contentPadding = PaddingValues(
                start = 16.dp, end = 16.dp,
                top = innerPadding.calculateTopPadding() + 12.dp,
                bottom = innerPadding.calculateBottomPadding() + 24.dp
            ),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            item {
                HeroGradientBanner(
                    title = user.fullName,
                    subtitle = "Track classroom scans separately from faculty-approved college event credits.",
                    badgeText = "STUDENT PORTAL"
                )
            }
            item {
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
                    StatMetricCard(
                        label = "Classroom %",
                        value = "${analytics?.overallClassroomPercentage ?: 0.0}%",
                        accent = SuccessGreen,
                        icon = Icons.Default.CheckCircle,
                        modifier = Modifier.weight(1f)
                    )
                    StatMetricCard(
                        label = "Event Approved",
                        value = "${analytics?.eventApprovedCount ?: 0}",
                        accent = PurpleGlow,
                        icon = Icons.Default.EmojiEvents,
                        modifier = Modifier.weight(1f)
                    )
                }
            }
            item {
                DashboardActionTile(
                    title = "Subject-Wise Attendance & Analytics",
                    subtitle = "Threshold: ${analytics?.configuredMinThreshold ?: 75.0}% • View subject breakdown",
                    icon = Icons.Default.PieChart,
                    accent = IndigoLight,
                    onClick = nav.toAnalytics
                )
            }
            item {
                DashboardActionTile(
                    title = "Classroom & Event History",
                    subtitle = "${attState.historyRecords.size} recorded lectures",
                    icon = Icons.Default.History,
                    accent = SuccessGreen,
                    onClick = nav.toHistory
                )
            }
            item {
                DashboardActionTile(
                    title = "Approved Event Participation",
                    subtitle = "${mgmtState.eventHistory.size} event approval records",
                    icon = Icons.Default.EventAvailable,
                    accent = PurpleGlow,
                    onClick = nav.toEvents
                )
            }
            item {
                DashboardActionTile(
                    title = "Digital Student ID & Profile",
                    subtitle = "View enrollment number, roll number & barcode ID",
                    icon = Icons.Default.Badge,
                    accent = CyanBeam,
                    onClick = nav.toProfile
                )
            }
            item {
                DashboardActionTile(
                    title = "Help & About AttendPro",
                    subtitle = "How scanning, locking & event credits work",
                    icon = Icons.Default.HelpOutline,
                    accent = SoftSlateText,
                    onClick = nav.toHelp
                )
            }
        }
    }
}
