package com.attendpro.presentation.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.attendpro.core.ApiResult
import com.attendpro.data.local.PendingScanEntity
import com.attendpro.data.remote.dto.CreateLectureSessionRequestDto
import com.attendpro.data.repository.AttendanceRepository
import com.attendpro.domain.model.*
import kotlinx.coroutines.flow.*
import kotlinx.coroutines.launch

data class AttendanceUiState(
    val isLoading: Boolean = false,
    val error: String? = null,
    val statusMessage: String? = null,
    val classes: List<ClassroomItem> = emptyList(),
    val classSubjects: List<ClassSubjectItem> = emptyList(),
    val sessions: List<LectureSessionItem> = emptyList(),
    val selectedSession: LectureSessionItem? = null,
    val sessionRecords: List<AttendanceRecordItem> = emptyList(),
    val unmarkedStudents: List<StudentItem> = emptyList(),
    val historyRecords: List<AttendanceRecordItem> = emptyList(),
    val exportReport: AttendanceExportModel? = null,
    val lastScanResult: ScanResultModel? = null,
    val isScanningInFlight: Boolean = false
)

class AttendanceViewModel(
    private val repo: AttendanceRepository
) : ViewModel() {

    private val _uiState = MutableStateFlow(AttendanceUiState())
    val uiState: StateFlow<AttendanceUiState> = _uiState.asStateFlow()

    val pendingScans: StateFlow<List<PendingScanEntity>> = repo.pendingScans
        .stateIn(viewModelScope, SharingStarted.Eagerly, emptyList())

    val pendingCount: StateFlow<Int> = repo.pendingCount
        .stateIn(viewModelScope, SharingStarted.Eagerly, 0)

    fun loadInitialData(classId: Long? = null, mineOnlySubjects: Boolean = false) {
        viewModelScope.launch {
            _uiState.update { it.copy(isLoading = true, error = null) }
            val clsRes = repo.getClasses()
            val csRes = repo.getClassSubjects(classId, mineOnlySubjects)
            val sessRes = repo.listSessions(classId)

            val err = (clsRes as? ApiResult.Error)?.message
                ?: (csRes as? ApiResult.Error)?.message
                ?: (sessRes as? ApiResult.Error)?.message

            val sessions = (sessRes as? ApiResult.Success)?.data ?: _uiState.value.sessions
            _uiState.update { state ->
                state.copy(
                    isLoading = false,
                    error = err,
                    classes = (clsRes as? ApiResult.Success)?.data ?: state.classes,
                    classSubjects = (csRes as? ApiResult.Success)?.data ?: state.classSubjects,
                    sessions = sessions,
                    selectedSession = state.selectedSession?.let { sel ->
                        sessions.find { it.id == sel.id }
                    } ?: sessions.firstOrNull { it.status == LectureStatus.OPEN } ?: sessions.firstOrNull()
                )
            }
        }
    }

    fun selectSession(session: LectureSessionItem) {
        _uiState.update { it.copy(selectedSession = session) }
    }

    fun createSession(classSubjectId: Long, date: String, startTime: String, endTime: String, topic: String?) {
        viewModelScope.launch {
            _uiState.update { it.copy(isLoading = true, error = null) }
            when (val res = repo.createSession(CreateLectureSessionRequestDto(classSubjectId, date, startTime, endTime, topic))) {
                is ApiResult.Success -> {
                    _uiState.update {
                        it.copy(
                            isLoading = false,
                            selectedSession = res.data,
                            sessions = listOf(res.data) + it.sessions,
                            statusMessage = "Lecture session created (${res.data.subjectCode})"
                        )
                    }
                }
                is ApiResult.Error -> _uiState.update { it.copy(isLoading = false, error = res.message) }
            }
        }
    }

    fun openSession(sessionId: Long) {
        viewModelScope.launch {
            when (val res = repo.openSession(sessionId)) {
                is ApiResult.Success -> updateSessionInState(res.data, "Session opened for scanning")
                is ApiResult.Error -> _uiState.update { it.copy(error = res.message) }
            }
        }
    }

    fun finalizeSession(sessionId: Long) {
        viewModelScope.launch {
            when (val res = repo.finalizeSession(sessionId)) {
                is ApiResult.Success -> updateSessionInState(res.data, "Session closed & unmarked students marked ABSENT")
                is ApiResult.Error -> _uiState.update { it.copy(error = res.message) }
            }
        }
    }

    fun submitBarcodeScan(barcode: String, onRoutedResult: (ScanResultModel) -> Unit) {
        val session = _uiState.value.selectedSession
        if (session == null) {
            _uiState.update { it.copy(error = "Select an active lecture session before scanning") }
            return
        }
        if (_uiState.value.isScanningInFlight) return

        viewModelScope.launch {
            _uiState.update { it.copy(isScanningInFlight = true, error = null) }
            when (val res = repo.scanBarcode(session, barcode)) {
                is ApiResult.Success -> {
                    _uiState.update { it.copy(isScanningInFlight = false, lastScanResult = res.data) }
                    if (res.data.accepted) {
                        loadInitialData(session.classId)
                    }
                    onRoutedResult(res.data)
                }
                is ApiResult.Error -> {
                    _uiState.update { it.copy(isScanningInFlight = false, error = res.message) }
                }
            }
        }
    }

    fun syncOfflineScans() {
        viewModelScope.launch {
            _uiState.update { it.copy(isLoading = true, error = null) }
            when (val res = repo.syncPendingScans()) {
                is ApiResult.Success -> {
                    val d = res.data
                    val msg = if (d.totalSubmitted == 0) {
                        "No pending offline scans to sync"
                    } else {
                        "Synced ${d.totalSubmitted}: ${d.acceptedCount} accepted, ${d.duplicateCount} duplicate, ${d.rejectedCount} rejected"
                    }
                    _uiState.update { it.copy(isLoading = false, statusMessage = msg) }
                    loadInitialData()
                }
                is ApiResult.Error -> _uiState.update { it.copy(isLoading = false, error = res.message) }
            }
        }
    }

    fun clearProcessedOfflineScans() {
        viewModelScope.launch { repo.clearProcessedOfflineScans() }
    }

    fun loadSessionSummary(sessionId: Long) {
        viewModelScope.launch {
            _uiState.update { it.copy(isLoading = true, error = null) }
            when (val res = repo.getSessionSummary(sessionId)) {
                is ApiResult.Success -> {
                    _uiState.update {
                        it.copy(
                            isLoading = false,
                            selectedSession = res.data.first,
                            sessionRecords = res.data.second.first,
                            unmarkedStudents = res.data.second.second
                        )
                    }
                }
                is ApiResult.Error -> _uiState.update { it.copy(isLoading = false, error = res.message) }
            }
        }
    }

    fun correctAttendance(sessionId: Long, studentId: Long, newStatus: AttendanceStatus, reason: String) {
        viewModelScope.launch {
            when (val res = repo.correctAttendance(sessionId, studentId, newStatus, reason)) {
                is ApiResult.Success -> {
                    _uiState.update { it.copy(statusMessage = "Updated ${res.data.studentName} to ${res.data.status}") }
                    loadSessionSummary(sessionId)
                }
                is ApiResult.Error -> _uiState.update { it.copy(error = res.message) }
            }
        }
    }

    fun loadExport(sessionId: Long) {
        viewModelScope.launch {
            _uiState.update { it.copy(isLoading = true, error = null) }
            when (val res = repo.exportSession(sessionId)) {
                is ApiResult.Success -> _uiState.update { it.copy(isLoading = false, exportReport = res.data) }
                is ApiResult.Error -> _uiState.update { it.copy(isLoading = false, error = res.message) }
            }
        }
    }

    fun loadHistory(studentId: Long? = null, classId: Long? = null) {
        viewModelScope.launch {
            _uiState.update { it.copy(isLoading = true, error = null) }
            when (val res = repo.getHistory(studentId, classId)) {
                is ApiResult.Success -> _uiState.update { it.copy(isLoading = false, historyRecords = res.data) }
                is ApiResult.Error -> _uiState.update { it.copy(isLoading = false, error = res.message) }
            }
        }
    }

    fun clearMessages() {
        _uiState.update { it.copy(error = null, statusMessage = null) }
    }

    private fun updateSessionInState(updated: LectureSessionItem, message: String) {
        _uiState.update { state ->
            state.copy(
                selectedSession = if (state.selectedSession?.id == updated.id) updated else state.selectedSession,
                sessions = state.sessions.map { if (it.id == updated.id) updated else it },
                statusMessage = message
            )
        }
    }
}
