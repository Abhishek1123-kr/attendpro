package com.attendpro.presentation.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.attendpro.core.ApiResult
import com.attendpro.data.remote.dto.*
import com.attendpro.data.repository.AdminAnalyticsRepository
import com.attendpro.data.repository.EventRepository
import com.attendpro.data.repository.StudentRepository
import com.attendpro.domain.model.*
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

data class ManagementUiState(
    val isLoading: Boolean = false,
    val error: String? = null,
    val statusMessage: String? = null,
    val students: List<StudentItem> = emptyList(),
    val selectedStudentIdHistory: List<IdCardHistoryDto> = emptyList(),
    val events: List<EventItem> = emptyList(),
    val selectedEvent: EventItem? = null,
    val eventParticipants: List<EventParticipantItem> = emptyList(),
    val pendingApprovals: List<EventParticipantItem> = emptyList(),
    val eventHistory: List<EventApprovalItem> = emptyList(),
    val analytics: AnalyticsModel? = null,
    val users: List<UserProfile> = emptyList(),
    val auditLogs: List<AuditLogItem> = emptyList(),
    val policy: InstitutionPolicyModel? = null
)

class ManagementViewModel(
    private val studentRepo: StudentRepository,
    private val eventRepo: EventRepository,
    private val adminRepo: AdminAnalyticsRepository
) : ViewModel() {

    private val _uiState = MutableStateFlow(ManagementUiState())
    val uiState: StateFlow<ManagementUiState> = _uiState.asStateFlow()

    fun loadStudents(classId: Long? = null, query: String = "") {
        viewModelScope.launch {
            _uiState.update { it.copy(isLoading = true, error = null) }
            when (val res = studentRepo.searchStudents(classId, query)) {
                is ApiResult.Success -> _uiState.update { it.copy(isLoading = false, students = res.data) }
                is ApiResult.Error -> _uiState.update { it.copy(isLoading = false, error = res.message) }
            }
        }
    }

    fun createStudent(request: CreateStudentRequestDto) {
        viewModelScope.launch {
            _uiState.update { it.copy(isLoading = true, error = null) }
            when (val res = studentRepo.createStudent(request)) {
                is ApiResult.Success -> {
                    _uiState.update { it.copy(isLoading = false, statusMessage = "Registered ${res.data.fullName} (${res.data.barcodeIdentifier})") }
                    loadStudents()
                }
                is ApiResult.Error -> _uiState.update { it.copy(isLoading = false, error = res.message) }
            }
        }
    }

    fun toggleStudentActive(student: StudentItem, active: Boolean, reason: String?) {
        viewModelScope.launch {
            val req = UpdateStudentRequestDto(
                fullName = student.fullName,
                rollNumber = student.rollNumber,
                classId = student.classId,
                departmentId = student.departmentId,
                programId = student.programId,
                semester = student.semester,
                division = student.division,
                photoUrl = student.photoUrl,
                active = active,
                deactivatedReason = reason
            )
            when (val res = studentRepo.updateStudent(student.id, req)) {
                is ApiResult.Success -> {
                    _uiState.update { it.copy(statusMessage = "${res.data.fullName} marked ${if (active) "Active" else "Inactive"}") }
                    loadStudents()
                }
                is ApiResult.Error -> _uiState.update { it.copy(error = res.message) }
            }
        }
    }

    fun replaceIdCard(studentId: Long, newBarcode: String?, reason: String) {
        viewModelScope.launch {
            when (val res = studentRepo.replaceIdCard(studentId, newBarcode?.takeIf { it.isNotBlank() }, reason)) {
                is ApiResult.Success -> {
                    _uiState.update { it.copy(statusMessage = "ID replaced: ${res.data.barcodeIdentifier} (v${res.data.idCardVersion})") }
                    loadStudents()
                    loadIdCardHistory(studentId)
                }
                is ApiResult.Error -> _uiState.update { it.copy(error = res.message) }
            }
        }
    }

    fun loadIdCardHistory(studentId: Long) {
        viewModelScope.launch {
            when (val res = studentRepo.getIdCardHistory(studentId)) {
                is ApiResult.Success -> _uiState.update { it.copy(selectedStudentIdHistory = res.data) }
                is ApiResult.Error -> Unit
            }
        }
    }

    fun importStudentsCsv(csv: String) {
        viewModelScope.launch {
            _uiState.update { it.copy(isLoading = true, error = null) }
            when (val res = studentRepo.importCsv(csv)) {
                is ApiResult.Success -> {
                    val r = res.data
                    _uiState.update {
                        it.copy(
                            isLoading = false,
                            statusMessage = "CSV Import: ${r.importedCount}/${r.totalRows} imported (${r.skippedCount} skipped)"
                        )
                    }
                    loadStudents()
                }
                is ApiResult.Error -> _uiState.update { it.copy(isLoading = false, error = res.message) }
            }
        }
    }

    fun loadEvents() {
        viewModelScope.launch {
            _uiState.update { it.copy(isLoading = true, error = null) }
            when (val res = eventRepo.listEvents()) {
                is ApiResult.Success -> _uiState.update { state ->
                    state.copy(
                        isLoading = false,
                        events = res.data,
                        selectedEvent = state.selectedEvent?.let { sel -> res.data.find { it.id == sel.id } } ?: res.data.firstOrNull()
                    )
                }
                is ApiResult.Error -> _uiState.update { it.copy(isLoading = false, error = res.message) }
            }
        }
    }

    fun selectEvent(event: EventItem) {
        _uiState.update { it.copy(selectedEvent = event) }
        loadEventParticipants(event.id)
    }

    fun createEvent(req: CreateEventRequestDto) {
        viewModelScope.launch {
            _uiState.update { it.copy(isLoading = true, error = null) }
            when (val res = eventRepo.createEvent(req)) {
                is ApiResult.Success -> {
                    _uiState.update { it.copy(isLoading = false, selectedEvent = res.data, statusMessage = "Event '${res.data.name}' created") }
                    loadEvents()
                }
                is ApiResult.Error -> _uiState.update { it.copy(isLoading = false, error = res.message) }
            }
        }
    }

    fun loadEventParticipants(eventId: Long) {
        viewModelScope.launch {
            when (val res = eventRepo.getParticipants(eventId)) {
                is ApiResult.Success -> _uiState.update { it.copy(eventParticipants = res.data) }
                is ApiResult.Error -> _uiState.update { it.copy(error = res.message) }
            }
        }
    }

    fun addEventParticipants(eventId: Long, studentIds: List<Long>, remarks: String?) {
        viewModelScope.launch {
            when (val res = eventRepo.addParticipants(eventId, studentIds, remarks)) {
                is ApiResult.Success -> {
                    _uiState.update { it.copy(eventParticipants = res.data, statusMessage = "Participants submitted for faculty review") }
                    loadEvents()
                }
                is ApiResult.Error -> _uiState.update { it.copy(error = res.message) }
            }
        }
    }

    fun importEventParticipantsCsv(eventId: Long, csv: String) {
        viewModelScope.launch {
            when (val res = eventRepo.importParticipantsCsv(eventId, csv)) {
                is ApiResult.Success -> {
                    _uiState.update { it.copy(eventParticipants = res.data, statusMessage = "Imported participants (${res.data.size} total)") }
                    loadEvents()
                }
                is ApiResult.Error -> _uiState.update { it.copy(error = res.message) }
            }
        }
    }

    fun loadApprovalQueues() {
        viewModelScope.launch {
            _uiState.update { it.copy(isLoading = true, error = null) }
            val pend = eventRepo.getPendingApprovals()
            val hist = eventRepo.getEventHistory()
            _uiState.update { state ->
                state.copy(
                    isLoading = false,
                    pendingApprovals = (pend as? ApiResult.Success)?.data ?: state.pendingApprovals,
                    eventHistory = (hist as? ApiResult.Success)?.data ?: state.eventHistory,
                    error = (pend as? ApiResult.Error)?.message ?: (hist as? ApiResult.Error)?.message
                )
            }
        }
    }

    fun decideEventApproval(participantId: Long, sessionId: Long, decision: String, reason: String) {
        viewModelScope.launch {
            when (val res = eventRepo.decideApproval(participantId, sessionId, decision, reason)) {
                is ApiResult.Success -> {
                    _uiState.update { it.copy(statusMessage = "${res.data.decision}: ${res.data.studentName} (${res.data.eventName})") }
                    loadApprovalQueues()
                    loadEvents()
                }
                is ApiResult.Error -> _uiState.update { it.copy(error = res.message) }
            }
        }
    }

    fun loadAnalytics(classId: Long? = null, studentId: Long? = null) {
        viewModelScope.launch {
            _uiState.update { it.copy(isLoading = true, error = null) }
            when (val res = adminRepo.getAnalytics(classId, studentId)) {
                is ApiResult.Success -> _uiState.update { it.copy(isLoading = false, analytics = res.data) }
                is ApiResult.Error -> _uiState.update { it.copy(isLoading = false, error = res.message) }
            }
        }
    }

    fun loadAdminData() {
        viewModelScope.launch {
            _uiState.update { it.copy(isLoading = true, error = null) }
            val usersRes = adminRepo.listUsers()
            val policyRes = adminRepo.getPolicy()
            val auditRes = adminRepo.getAuditLogs()
            _uiState.update { state ->
                state.copy(
                    isLoading = false,
                    users = (usersRes as? ApiResult.Success)?.data ?: state.users,
                    policy = (policyRes as? ApiResult.Success)?.data ?: state.policy,
                    auditLogs = (auditRes as? ApiResult.Success)?.data ?: state.auditLogs
                )
            }
        }
    }

    fun loadPolicy() {
        viewModelScope.launch {
            when (val res = adminRepo.getPolicy()) {
                is ApiResult.Success -> _uiState.update { it.copy(policy = res.data) }
                is ApiResult.Error -> Unit
            }
        }
    }

    fun updatePolicy(req: UpdateInstitutionPolicyRequestDto) {
        viewModelScope.launch {
            when (val res = adminRepo.updatePolicy(req)) {
                is ApiResult.Success -> {
                    _uiState.update { it.copy(policy = res.data, statusMessage = "Institutional attendance policy updated") }
                    loadAnalytics()
                }
                is ApiResult.Error -> _uiState.update { it.copy(error = res.message) }
            }
        }
    }

    fun createUser(req: CreateUserRequestDto) {
        viewModelScope.launch {
            when (val res = adminRepo.createUser(req)) {
                is ApiResult.Success -> {
                    _uiState.update { it.copy(statusMessage = "Created user ${res.data.username} (${res.data.role})") }
                    loadAdminData()
                }
                is ApiResult.Error -> _uiState.update { it.copy(error = res.message) }
            }
        }
    }

    fun updateUserStatus(user: UserProfile, role: UserRole, active: Boolean) {
        viewModelScope.launch {
            when (val res = adminRepo.updateUserRoleStatus(user.id, role, active, "Updated via Admin Dashboard")) {
                is ApiResult.Success -> {
                    _uiState.update { it.copy(statusMessage = "Updated ${res.data.fullName}") }
                    loadAdminData()
                }
                is ApiResult.Error -> _uiState.update { it.copy(error = res.message) }
            }
        }
    }

    fun assignCr(classId: Long, crUserId: Long, onDone: () -> Unit) {
        viewModelScope.launch {
            when (val res = adminRepo.assignCr(classId, crUserId)) {
                is ApiResult.Success -> {
                    _uiState.update { it.copy(statusMessage = "Assigned ${res.data.crName} as CR for ${res.data.name} ${res.data.division}") }
                    onDone()
                }
                is ApiResult.Error -> _uiState.update { it.copy(error = res.message) }
            }
        }
    }

    fun reopenLockedSession(sessionId: Long, reason: String, onDone: () -> Unit) {
        viewModelScope.launch {
            when (val res = adminRepo.reopenLockedSession(sessionId, reason)) {
                is ApiResult.Success -> {
                    _uiState.update { it.copy(statusMessage = "Session #${res.data.id} reopened & logged in audit history") }
                    loadAdminData()
                    onDone()
                }
                is ApiResult.Error -> _uiState.update { it.copy(error = res.message) }
            }
        }
    }

    fun triggerDailyLockNow(onDone: () -> Unit) {
        viewModelScope.launch {
            when (val res = adminRepo.triggerLockJob()) {
                is ApiResult.Success -> {
                    _uiState.update {
                        it.copy(statusMessage = "Lock Job: ${res.data.sessionsLocked} sessions, ${res.data.recordsLocked} records locked")
                    }
                    loadAdminData()
                    onDone()
                }
                is ApiResult.Error -> _uiState.update { it.copy(error = res.message) }
            }
        }
    }

    fun clearMessages() {
        _uiState.update { it.copy(error = null, statusMessage = null) }
    }
}
