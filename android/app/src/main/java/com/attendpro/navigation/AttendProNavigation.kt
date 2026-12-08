package com.attendpro.navigation

import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.navigation.NavHostController
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.rememberNavController
import androidx.navigation.navArgument
import com.attendpro.domain.model.ScanOutcome
import com.attendpro.domain.model.UserProfile
import com.attendpro.domain.model.UserRole
import com.attendpro.presentation.screens.*
import com.attendpro.presentation.viewmodel.AttendanceViewModel
import com.attendpro.presentation.viewmodel.MainViewModel
import com.attendpro.presentation.viewmodel.ManagementViewModel

object Routes {
    const val SPLASH = "splash"
    const val ONBOARDING = "onboarding"
    const val LOGIN = "login"
    const val ADMIN_DASHBOARD = "dashboard/admin"
    const val FACULTY_DASHBOARD = "dashboard/faculty"
    const val CR_DASHBOARD = "dashboard/cr"
    const val STUDENT_DASHBOARD = "dashboard/student"
    const val STUDENTS = "students"
    const val SCANNER = "scanner"
    const val SCAN_SUCCESS = "scan/success"
    const val SCAN_INVALID = "scan/invalid"
    const val SCAN_DUPLICATE = "scan/duplicate"
    const val LECTURES = "lectures"
    const val ATTENDANCE_LIST = "attendance/{sessionId}"
    const val EVENTS = "events"
    const val EVENT_PARTICIPANTS = "events/participants"
    const val FACULTY_APPROVAL = "events/approvals"
    const val HISTORY = "history"
    const val ANALYTICS = "analytics"
    const val EXPORT = "export/{sessionId}"
    const val NOTIFICATIONS = "notifications"
    const val PROFILE = "profile"
    const val SETTINGS = "settings"
    const val HELP = "help"

    fun dashboardFor(role: UserRole): String = when (role) {
        UserRole.ADMIN -> ADMIN_DASHBOARD
        UserRole.FACULTY -> FACULTY_DASHBOARD
        UserRole.CR -> CR_DASHBOARD
        UserRole.STUDENT -> STUDENT_DASHBOARD
    }

    fun attendanceList(sessionId: Long?): String = "attendance/${sessionId ?: -1L}"
    fun export(sessionId: Long?): String = "export/${sessionId ?: -1L}"
}

@Composable
fun AttendProNavGraph(
    mainViewModel: MainViewModel,
    attendanceViewModel: AttendanceViewModel,
    managementViewModel: ManagementViewModel,
    navController: NavHostController = rememberNavController()
) {
    val currentUser by mainViewModel.currentUser.collectAsStateWithLifecycle()
    val sessionExpired by mainViewModel.sessionExpired.collectAsStateWithLifecycle()
    val onboardingDone by mainViewModel.onboardingDone.collectAsStateWithLifecycle()
    val authState by mainViewModel.authUiState.collectAsStateWithLifecycle()
    val baseUrl by mainViewModel.baseUrl.collectAsStateWithLifecycle()
    val themeMode by mainViewModel.themeMode.collectAsStateWithLifecycle()
    val barcodePattern by mainViewModel.barcodePattern.collectAsStateWithLifecycle()
    val notifications by mainViewModel.notifications.collectAsStateWithLifecycle()
    val unreadNotifications by mainViewModel.unreadNotificationsCount.collectAsStateWithLifecycle()

    val attState by attendanceViewModel.uiState.collectAsStateWithLifecycle()
    val pendingScans by attendanceViewModel.pendingScans.collectAsStateWithLifecycle()
    val pendingSyncCount by attendanceViewModel.pendingCount.collectAsStateWithLifecycle()
    val mgmtState by managementViewModel.uiState.collectAsStateWithLifecycle()

    fun loadRoleData(user: UserProfile) {
        mainViewModel.loadNotifications()
        when (user.role) {
            UserRole.ADMIN -> {
                attendanceViewModel.loadInitialData()
                managementViewModel.loadStudents()
                managementViewModel.loadEvents()
                managementViewModel.loadApprovalQueues()
                managementViewModel.loadAnalytics()
                managementViewModel.loadAdminData()
            }
            UserRole.FACULTY -> {
                attendanceViewModel.loadInitialData(mineOnlySubjects = true)
                managementViewModel.loadEvents()
                managementViewModel.loadApprovalQueues()
                managementViewModel.loadAnalytics()
                managementViewModel.loadPolicy()
                attendanceViewModel.loadHistory()
            }
            UserRole.CR -> {
                attendanceViewModel.loadInitialData(classId = user.assignedClassId)
                managementViewModel.loadEvents()
                managementViewModel.loadStudents(classId = user.assignedClassId)
                attendanceViewModel.loadHistory(classId = user.assignedClassId)
            }
            UserRole.STUDENT -> {
                managementViewModel.loadAnalytics(studentId = user.studentId)
                attendanceViewModel.loadHistory(studentId = user.studentId)
                managementViewModel.loadEvents()
                managementViewModel.loadApprovalQueues()
            }
        }
    }

    LaunchedEffect(sessionExpired) {
        if (sessionExpired) {
            navController.navigate(Routes.LOGIN) {
                popUpTo(0) { inclusive = true }
            }
        }
    }

    val dashNavigator = DashboardNavigator(
        toStudents = { navController.navigate(Routes.STUDENTS) },
        toScanner = { navController.navigate(Routes.SCANNER) },
        toLectures = { navController.navigate(Routes.LECTURES) },
        toAttendanceList = { sid ->
            val targetId = sid ?: attState.selectedSession?.id
            if (targetId != null) {
                navController.navigate(Routes.attendanceList(targetId))
            } else {
                navController.navigate(Routes.LECTURES)
            }
        },
        toEvents = { navController.navigate(Routes.EVENTS) },
        toEventParticipants = { navController.navigate(Routes.EVENT_PARTICIPANTS) },
        toFacultyApproval = { navController.navigate(Routes.FACULTY_APPROVAL) },
        toHistory = { navController.navigate(Routes.HISTORY) },
        toAnalytics = { navController.navigate(Routes.ANALYTICS) },
        toExport = { sid ->
            val targetId = sid ?: attState.selectedSession?.id
            if (targetId != null) {
                navController.navigate(Routes.export(targetId))
            } else {
                navController.navigate(Routes.LECTURES)
            }
        },
        toNotifications = { navController.navigate(Routes.NOTIFICATIONS) },
        toProfile = { navController.navigate(Routes.PROFILE) },
        toSettings = { navController.navigate(Routes.SETTINGS) },
        toHelp = { navController.navigate(Routes.HELP) }
    )

    NavHost(navController = navController, startDestination = Routes.SPLASH) {
        composable(Routes.SPLASH) {
            SplashScreen(
                currentUser = currentUser,
                onboardingDone = onboardingDone,
                onNavigateToOnboarding = {
                    navController.navigate(Routes.ONBOARDING) { popUpTo(Routes.SPLASH) { inclusive = true } }
                },
                onNavigateToLogin = {
                    navController.navigate(Routes.LOGIN) { popUpTo(Routes.SPLASH) { inclusive = true } }
                },
                onNavigateToDashboard = { user ->
                    loadRoleData(user)
                    navController.navigate(Routes.dashboardFor(user.role)) {
                        popUpTo(Routes.SPLASH) { inclusive = true }
                    }
                }
            )
        }

        composable(Routes.ONBOARDING) {
            OnboardingScreen(
                onFinish = {
                    mainViewModel.completeOnboarding()
                    navController.navigate(Routes.LOGIN) {
                        popUpTo(Routes.ONBOARDING) { inclusive = true }
                    }
                }
            )
        }

        composable(Routes.LOGIN) {
            LoginScreen(
                authState = authState,
                currentBaseUrl = baseUrl,
                sessionExpired = sessionExpired,
                onDismissSessionExpired = { mainViewModel.acknowledgeSessionExpired() },
                onLogin = { userOrEmail, pass ->
                    mainViewModel.login(userOrEmail, pass) { profile ->
                        loadRoleData(profile)
                        navController.navigate(Routes.dashboardFor(profile.role)) {
                            popUpTo(Routes.LOGIN) { inclusive = true }
                        }
                    }
                },
                onUpdateBaseUrl = { mainViewModel.saveBaseUrl(it) },
                onClearError = { mainViewModel.clearAuthError() }
            )
        }

        composable(Routes.ADMIN_DASHBOARD) {
            val user = currentUser ?: return@composable
            LaunchedEffect(user.id) { loadRoleData(user) }
            AdminDashboardScreen(
                user = user,
                attState = attState,
                mgmtState = mgmtState,
                pendingSyncCount = pendingSyncCount,
                unreadNotifications = unreadNotifications,
                nav = dashNavigator,
                onRefresh = { loadRoleData(user) },
                onTriggerLockNow = {
                    managementViewModel.triggerDailyLockNow {
                        attendanceViewModel.loadInitialData()
                    }
                },
                onAssignCr = { classId, crId ->
                    managementViewModel.assignCr(classId, crId) {
                        attendanceViewModel.loadInitialData()
                    }
                },
                onCreateUser = { username, email, name, role, pass ->
                    managementViewModel.createUser(
                        com.attendpro.data.remote.dto.CreateUserRequestDto(
                            username = username,
                            email = email,
                            fullName = name,
                            phone = null,
                            role = role.name,
                            password = pass
                        )
                    )
                },
                onToggleUserActive = { target ->
                    managementViewModel.updateUserStatus(target, target.role, !target.active)
                }
            )
        }

        composable(Routes.FACULTY_DASHBOARD) {
            val user = currentUser ?: return@composable
            LaunchedEffect(user.id) { loadRoleData(user) }
            FacultyDashboardScreen(
                user = user,
                attState = attState,
                mgmtState = mgmtState,
                pendingSyncCount = pendingSyncCount,
                unreadNotifications = unreadNotifications,
                nav = dashNavigator,
                onRefresh = { loadRoleData(user) }
            )
        }

        composable(Routes.CR_DASHBOARD) {
            val user = currentUser ?: return@composable
            LaunchedEffect(user.id) { loadRoleData(user) }
            CrDashboardScreen(
                user = user,
                attState = attState,
                pendingSyncCount = pendingSyncCount,
                unreadNotifications = unreadNotifications,
                nav = dashNavigator,
                onRefresh = { loadRoleData(user) },
                onSyncOffline = { attendanceViewModel.syncOfflineScans() }
            )
        }

        composable(Routes.STUDENT_DASHBOARD) {
            val user = currentUser ?: return@composable
            LaunchedEffect(user.id) { loadRoleData(user) }
            StudentDashboardScreen(
                user = user,
                attState = attState,
                mgmtState = mgmtState,
                unreadNotifications = unreadNotifications,
                nav = dashNavigator,
                onRefresh = { loadRoleData(user) }
            )
        }

        composable(Routes.STUDENTS) {
            StudentManagementScreen(
                currentUserRole = currentUser?.role ?: UserRole.STUDENT,
                attState = attState,
                mgmtState = mgmtState,
                onBack = { navController.popBackStack() },
                onSearch = { classId, q -> managementViewModel.loadStudents(classId, q) },
                onCreateStudent = { managementViewModel.createStudent(it) },
                onImportCsv = { managementViewModel.importStudentsCsv(it) },
                onToggleActive = { s, active, reason -> managementViewModel.toggleStudentActive(s, active, reason) },
                onReplaceIdCard = { id, newCode, reason -> managementViewModel.replaceIdCard(id, newCode, reason) },
                onLoadIdHistory = { managementViewModel.loadIdCardHistory(it) },
                onClearMessages = { managementViewModel.clearMessages() }
            )
        }

        composable(Routes.SCANNER) {
            BarcodeScannerScreen(
                attState = attState,
                pendingCount = pendingSyncCount,
                onBack = { navController.popBackStack() },
                onSelectSession = { attendanceViewModel.selectSession(it) },
                onSubmitBarcode = { barcode ->
                    attendanceViewModel.submitBarcodeScan(barcode) { result ->
                        when (result.outcome) {
                            ScanOutcome.MARKED_PRESENT -> navController.navigate(Routes.SCAN_SUCCESS)
                            ScanOutcome.ALREADY_SCANNED -> navController.navigate(Routes.SCAN_DUPLICATE)
                            else -> navController.navigate(Routes.SCAN_INVALID)
                        }
                    }
                },
                onSyncOffline = { attendanceViewModel.syncOfflineScans() },
                onClearError = { attendanceViewModel.clearMessages() }
            )
        }

        composable(Routes.SCAN_SUCCESS) {
            ScanSuccessScreen(
                result = attState.lastScanResult,
                onScanNext = { navController.popBackStack() },
                onViewAttendanceList = {
                    val sid = attState.selectedSession?.id
                    if (sid != null) {
                        navController.navigate(Routes.attendanceList(sid)) {
                            popUpTo(Routes.SCAN_SUCCESS) { inclusive = true }
                        }
                    } else {
                        navController.popBackStack()
                    }
                }
            )
        }

        composable(Routes.SCAN_INVALID) {
            InvalidBarcodeScreen(
                result = attState.lastScanResult,
                onRetryScan = { navController.popBackStack() },
                onBackHome = {
                    val role = currentUser?.role ?: UserRole.CR
                    navController.navigate(Routes.dashboardFor(role)) {
                        popUpTo(Routes.dashboardFor(role)) { inclusive = true }
                    }
                }
            )
        }

        composable(Routes.SCAN_DUPLICATE) {
            DuplicateScanScreen(
                result = attState.lastScanResult,
                onScanNext = { navController.popBackStack() },
                onViewAttendanceList = {
                    val sid = attState.selectedSession?.id
                    if (sid != null) {
                        navController.navigate(Routes.attendanceList(sid)) {
                            popUpTo(Routes.SCAN_DUPLICATE) { inclusive = true }
                        }
                    } else {
                        navController.popBackStack()
                    }
                }
            )
        }

        composable(Routes.LECTURES) {
            LectureManagementScreen(
                userRole = currentUser?.role ?: UserRole.STUDENT,
                attState = attState,
                mgmtState = mgmtState,
                onBack = { navController.popBackStack() },
                onSelectSession = { attendanceViewModel.selectSession(it) },
                onCreateSession = { csId, date, start, end, topic ->
                    attendanceViewModel.createSession(csId, date, start, end, topic)
                },
                onOpenSession = { attendanceViewModel.openSession(it) },
                onFinalizeSession = { attendanceViewModel.finalizeSession(it) },
                onReopenSession = { sid, reason ->
                    managementViewModel.reopenLockedSession(sid, reason) {
                        attendanceViewModel.loadInitialData(currentUser?.assignedClassId)
                    }
                },
                onOpenScanner = { session ->
                    attendanceViewModel.selectSession(session)
                    navController.navigate(Routes.SCANNER)
                },
                onOpenAttendanceList = { session ->
                    attendanceViewModel.selectSession(session)
                    navController.navigate(Routes.attendanceList(session.id))
                },
                onOpenExport = { session ->
                    attendanceViewModel.selectSession(session)
                    navController.navigate(Routes.export(session.id))
                },
                onClearMessages = {
                    attendanceViewModel.clearMessages()
                    managementViewModel.clearMessages()
                }
            )
        }

        composable(
            route = Routes.ATTENDANCE_LIST,
            arguments = listOf(navArgument("sessionId") { type = NavType.LongType })
        ) { backStackEntry ->
            val argId = backStackEntry.arguments?.getLong("sessionId") ?: -1L
            val effectiveSessionId = if (argId > 0) argId else attState.selectedSession?.id ?: -1L
            LaunchedEffect(effectiveSessionId) {
                if (effectiveSessionId > 0) attendanceViewModel.loadSessionSummary(effectiveSessionId)
            }
            AttendanceListScreen(
                userRole = currentUser?.role ?: UserRole.STUDENT,
                attState = attState,
                onBack = { navController.popBackStack() },
                onRefresh = { if (effectiveSessionId > 0) attendanceViewModel.loadSessionSummary(effectiveSessionId) },
                onCorrectAttendance = { studentId, status, reason ->
                    if (effectiveSessionId > 0) {
                        attendanceViewModel.correctAttendance(effectiveSessionId, studentId, status, reason)
                    }
                },
                onOpenExport = {
                    if (effectiveSessionId > 0) navController.navigate(Routes.export(effectiveSessionId))
                },
                onClearMessages = { attendanceViewModel.clearMessages() }
            )
        }

        composable(Routes.EVENTS) {
            EventManagementScreen(
                userRole = currentUser?.role ?: UserRole.STUDENT,
                mgmtState = mgmtState,
                onBack = { navController.popBackStack() },
                onRefresh = { managementViewModel.loadEvents() },
                onCreateEvent = { managementViewModel.createEvent(it) },
                onOpenParticipants = { event ->
                    managementViewModel.selectEvent(event)
                    navController.navigate(Routes.EVENT_PARTICIPANTS)
                },
                onOpenApprovals = { navController.navigate(Routes.FACULTY_APPROVAL) },
                onClearMessages = { managementViewModel.clearMessages() }
            )
        }

        composable(Routes.EVENT_PARTICIPANTS) {
            EventParticipantListScreen(
                userRole = currentUser?.role ?: UserRole.STUDENT,
                mgmtState = mgmtState,
                onBack = { navController.popBackStack() },
                onSelectEvent = { managementViewModel.selectEvent(it) },
                onAddParticipants = { eventId, ids, remarks ->
                    managementViewModel.addEventParticipants(eventId, ids, remarks)
                },
                onImportCsv = { eventId, csv ->
                    managementViewModel.importEventParticipantsCsv(eventId, csv)
                },
                onClearMessages = { managementViewModel.clearMessages() }
            )
        }

        composable(Routes.FACULTY_APPROVAL) {
            LaunchedEffect(Unit) { managementViewModel.loadApprovalQueues() }
            FacultyApprovalScreen(
                userRole = currentUser?.role ?: UserRole.STUDENT,
                attState = attState,
                mgmtState = mgmtState,
                onBack = { navController.popBackStack() },
                onRefresh = { managementViewModel.loadApprovalQueues() },
                onDecide = { participantId, sessionId, decision, reason ->
                    managementViewModel.decideEventApproval(participantId, sessionId, decision, reason)
                },
                onClearMessages = { managementViewModel.clearMessages() }
            )
        }

        composable(Routes.HISTORY) {
            LaunchedEffect(currentUser?.id) {
                val u = currentUser
                attendanceViewModel.loadHistory(
                    studentId = if (u?.role == UserRole.STUDENT) u.studentId else null,
                    classId = if (u?.role == UserRole.CR) u.assignedClassId else null
                )
            }
            AttendanceHistoryScreen(
                attState = attState,
                onBack = { navController.popBackStack() },
                onRefresh = {
                    val u = currentUser
                    attendanceViewModel.loadHistory(
                        studentId = if (u?.role == UserRole.STUDENT) u.studentId else null,
                        classId = if (u?.role == UserRole.CR) u.assignedClassId else null
                    )
                }
            )
        }

        composable(Routes.ANALYTICS) {
            LaunchedEffect(currentUser?.id) {
                val u = currentUser
                managementViewModel.loadAnalytics(
                    studentId = if (u?.role == UserRole.STUDENT) u.studentId else null,
                    classId = if (u?.role == UserRole.CR) u.assignedClassId else null
                )
                if (u?.role == UserRole.ADMIN || u?.role == UserRole.FACULTY) {
                    managementViewModel.loadPolicy()
                }
            }
            AttendanceAnalyticsScreen(
                userRole = currentUser?.role ?: UserRole.STUDENT,
                mgmtState = mgmtState,
                onBack = { navController.popBackStack() },
                onRefresh = {
                    val u = currentUser
                    managementViewModel.loadAnalytics(
                        studentId = if (u?.role == UserRole.STUDENT) u.studentId else null,
                        classId = if (u?.role == UserRole.CR) u.assignedClassId else null
                    )
                },
                onUpdatePolicy = { managementViewModel.updatePolicy(it) },
                onClearMessages = { managementViewModel.clearMessages() }
            )
        }

        composable(
            route = Routes.EXPORT,
            arguments = listOf(navArgument("sessionId") { type = NavType.LongType })
        ) { backStackEntry ->
            val argId = backStackEntry.arguments?.getLong("sessionId") ?: -1L
            val effectiveSessionId = if (argId > 0) argId else attState.selectedSession?.id ?: -1L
            LaunchedEffect(effectiveSessionId) {
                if (effectiveSessionId > 0) attendanceViewModel.loadExport(effectiveSessionId)
            }
            ReportsAndExportScreen(
                attState = attState,
                onBack = { navController.popBackStack() },
                onRefresh = { if (effectiveSessionId > 0) attendanceViewModel.loadExport(effectiveSessionId) },
                onSelectSession = { s ->
                    attendanceViewModel.selectSession(s)
                    attendanceViewModel.loadExport(s.id)
                }
            )
        }

        composable(Routes.NOTIFICATIONS) {
            LaunchedEffect(Unit) { mainViewModel.loadNotifications() }
            NotificationsScreen(
                notifications = notifications,
                onBack = { navController.popBackStack() },
                onRefresh = { mainViewModel.loadNotifications() },
                onMarkRead = { mainViewModel.markNotificationRead(it) }
            )
        }

        composable(Routes.PROFILE) {
            ProfileScreen(
                user = currentUser,
                students = mgmtState.students,
                onBack = { navController.popBackStack() },
                onRefreshProfile = { mainViewModel.refreshProfile() },
                onLogout = {
                    mainViewModel.logout {
                        navController.navigate(Routes.LOGIN) {
                            popUpTo(0) { inclusive = true }
                        }
                    }
                }
            )
        }

        composable(Routes.SETTINGS) {
            SettingsScreen(
                baseUrl = baseUrl,
                themeMode = themeMode,
                barcodePattern = barcodePattern,
                pendingScans = pendingScans,
                onBack = { navController.popBackStack() },
                onSaveBaseUrl = { mainViewModel.saveBaseUrl(it) },
                onSetThemeMode = { mainViewModel.setThemeMode(it) },
                onSaveBarcodePattern = { mainViewModel.saveBarcodePattern(it) },
                onSyncOffline = { attendanceViewModel.syncOfflineScans() },
                onClearProcessed = { attendanceViewModel.clearProcessedOfflineScans() }
            )
        }

        composable(Routes.HELP) {
            HelpAndAboutScreen(onBack = { navController.popBackStack() })
        }
    }
}
