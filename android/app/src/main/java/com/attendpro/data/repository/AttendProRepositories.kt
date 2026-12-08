package com.attendpro.data.repository

import com.attendpro.core.ApiResult
import com.attendpro.data.local.PendingScanDao
import com.attendpro.data.local.PendingScanEntity
import com.attendpro.data.local.SessionPreferences
import com.attendpro.data.remote.AttendProApi
import com.attendpro.data.remote.dto.*
import com.attendpro.domain.model.*
import java.time.Instant
import java.util.UUID
import kotlinx.coroutines.flow.Flow

class AuthRepository(
    private val api: AttendProApi,
    private val prefs: SessionPreferences
) {
    val currentUser = prefs.currentUser
    val sessionExpired = prefs.sessionExpiredEvent

    suspend fun login(usernameOrEmail: String, password: String): ApiResult<UserProfile> {
        val res = safeApiCall({ api.login(LoginRequestDto(usernameOrEmail, password)) }) { dto ->
            val user = dto.user.toDomain()
            prefs.saveSession(dto.accessToken, dto.refreshToken, user)
            user
        }
        return res
    }

    suspend fun refreshProfile(): ApiResult<UserProfile> {
        return safeApiCall({ api.me() }) { dto ->
            val user = dto.toDomain()
            prefs.updateUser(user)
            user
        }
    }

    suspend fun logout() {
        val refresh = prefs.getRefreshToken()
        runCatching { api.logout(LogoutRequestDto(refresh)) }
        prefs.clearSession(expired = false)
    }

    fun acknowledgeSessionExpired() = prefs.acknowledgeSessionExpired()
}

class StudentRepository(private val api: AttendProApi) {
    suspend fun searchStudents(classId: Long? = null, query: String = ""): ApiResult<List<StudentItem>> =
        safeApiCall({ api.searchStudents(classId = classId, query = query, size = 200) }) { page ->
            page.content.map { it.toDomain() }
        }

    suspend fun getStudent(id: Long): ApiResult<StudentItem> =
        safeApiCall({ api.getStudent(id) }) { it.toDomain() }

    suspend fun createStudent(request: CreateStudentRequestDto): ApiResult<StudentItem> =
        safeApiCall({ api.createStudent(request) }) { it.toDomain() }

    suspend fun updateStudent(id: Long, request: UpdateStudentRequestDto): ApiResult<StudentItem> =
        safeApiCall({ api.updateStudent(id, request) }) { it.toDomain() }

    suspend fun replaceIdCard(id: Long, newBarcode: String?, reason: String): ApiResult<StudentItem> =
        safeApiCall({ api.replaceIdCard(id, ReplaceIdCardRequestDto(newBarcode, reason)) }) { it.toDomain() }

    suspend fun getIdCardHistory(id: Long): ApiResult<List<IdCardHistoryDto>> =
        safeApiCall({ api.getIdCardHistory(id) }) { it }

    suspend fun importCsv(csv: String): ApiResult<CsvImportResponseDto> =
        safeApiCall({ api.importStudentsCsv(CsvImportRequestDto(csv)) }) { it }
}

class AttendanceRepository(
    private val api: AttendProApi,
    private val pendingScanDao: PendingScanDao
) {
    val pendingScans: Flow<List<PendingScanEntity>> = pendingScanDao.observeAll()
    val pendingCount: Flow<Int> = pendingScanDao.observePendingCount()

    suspend fun getClasses(): ApiResult<List<ClassroomItem>> =
        safeApiCall({ api.getClasses() }) { list -> list.map { it.toDomain() } }

    suspend fun getClassSubjects(classId: Long? = null, mineOnly: Boolean = false): ApiResult<List<ClassSubjectItem>> =
        safeApiCall({ api.getClassSubjects(classId, mineOnly) }) { list -> list.map { it.toDomain() } }

    suspend fun listSessions(classId: Long? = null): ApiResult<List<LectureSessionItem>> =
        safeApiCall({ api.listSessions(classId) }) { list -> list.map { it.toDomain() } }

    suspend fun createSession(request: CreateLectureSessionRequestDto): ApiResult<LectureSessionItem> =
        safeApiCall({ api.createSession(request) }) { it.toDomain() }

    suspend fun openSession(sessionId: Long): ApiResult<LectureSessionItem> =
        safeApiCall({ api.openSession(sessionId) }) { it.toDomain() }

    suspend fun finalizeSession(sessionId: Long): ApiResult<LectureSessionItem> =
        safeApiCall({ api.finalizeSession(sessionId) }) { it.toDomain() }

    suspend fun scanBarcode(
        session: LectureSessionItem,
        barcode: String
    ): ApiResult<ScanResultModel> {
        val cleanBarcode = barcode.trim()
        val idempotencyKey = "SCAN-${session.id}-${UUID.randomUUID()}"
        val request = ScanBarcodeRequestDto(
            lectureSessionId = session.id,
            barcodeIdentifier = cleanBarcode,
            idempotencyKey = idempotencyKey,
            deviceInfo = "Android-AttendPro"
        )

        return when (val result = safeApiCall({ api.scanBarcode(request) }) { dto ->
            ScanResultModel(
                outcome = runCatching { ScanOutcome.valueOf(dto.outcome) }.getOrDefault(ScanOutcome.INVALID_BARCODE),
                accepted = dto.accepted,
                message = dto.message,
                student = dto.student?.toDomain(),
                record = dto.record?.toDomain(),
                serverTimestamp = dto.serverTimestamp,
                barcodeAttempted = cleanBarcode
            )
        }) {
            is ApiResult.Success -> result
            is ApiResult.Error -> {
                if (result.isNetworkError) {
                    pendingScanDao.insert(
                        PendingScanEntity(
                            lectureSessionId = session.id,
                            subjectLabel = "${session.subjectCode} - ${session.subjectName}",
                            classLabel = "${session.className} ${session.division}",
                            barcodeIdentifier = cleanBarcode,
                            idempotencyKey = idempotencyKey,
                            capturedAtIso = Instant.now().toString()
                        )
                    )
                    ApiResult.Success(
                        ScanResultModel(
                            outcome = ScanOutcome.PENDING_SYNC,
                            accepted = false,
                            message = "Offline mode: Scan queued locally as PENDING SYNC. Will validate with server when online.",
                            student = null,
                            record = null,
                            serverTimestamp = null,
                            barcodeAttempted = cleanBarcode
                        )
                    )
                } else {
                    result
                }
            }
        }
    }

    suspend fun syncPendingScans(): ApiResult<OfflineSyncBatchResponseDto> {
        val pending = pendingScanDao.getPendingScans()
        if (pending.isEmpty()) {
            return ApiResult.Success(OfflineSyncBatchResponseDto(0, 0, 0, 0, emptyList()))
        }
        val req = OfflineSyncBatchRequestDto(
            scans = pending.map {
                ScanBarcodeRequestDto(
                    lectureSessionId = it.lectureSessionId,
                    barcodeIdentifier = it.barcodeIdentifier,
                    idempotencyKey = it.idempotencyKey,
                    deviceInfo = "Android-OfflineSync",
                    offlineCapturedAt = it.capturedAtIso
                )
            }
        )
        return when (val res = safeApiCall({ api.syncOfflineBatch(req) }) { it }) {
            is ApiResult.Success -> {
                res.data.results.forEach { item ->
                    val status = if (item.result.accepted) {
                        PendingScanEntity.STATUS_SYNCED
                    } else {
                        PendingScanEntity.STATUS_REJECTED
                    }
                    pendingScanDao.updateSyncResult(item.idempotencyKey, status, item.result.message)
                }
                res
            }
            is ApiResult.Error -> res
        }
    }

    suspend fun clearProcessedOfflineScans() = pendingScanDao.clearProcessed()

    suspend fun getSessionSummary(sessionId: Long): ApiResult<Pair<LectureSessionItem, Pair<List<AttendanceRecordItem>, List<StudentItem>>>> =
        safeApiCall({ api.getSessionAttendance(sessionId) }) { dto ->
            dto.session.toDomain() to (dto.records.map { it.toDomain() } to dto.unmarkedStudents.map { it.toDomain() })
        }

    suspend fun correctAttendance(sessionId: Long, studentId: Long, newStatus: AttendanceStatus, reason: String): ApiResult<AttendanceRecordItem> =
        safeApiCall({ api.correctAttendance(sessionId, CorrectAttendanceRequestDto(studentId, newStatus.name, reason)) }) {
            it.toDomain()
        }

    suspend fun exportSession(sessionId: Long): ApiResult<AttendanceExportModel> =
        safeApiCall({ api.exportSession(sessionId) }) { it.toDomain() }

    suspend fun getHistory(studentId: Long? = null, classId: Long? = null): ApiResult<List<AttendanceRecordItem>> =
        safeApiCall({ api.getAttendanceHistory(studentId, classId) }) { list -> list.map { it.toDomain() } }
}

class EventRepository(private val api: AttendProApi) {
    suspend fun listEvents(): ApiResult<List<EventItem>> =
        safeApiCall({ api.listEvents() }) { list -> list.map { it.toDomain() } }

    suspend fun createEvent(req: CreateEventRequestDto): ApiResult<EventItem> =
        safeApiCall({ api.createEvent(req) }) { it.toDomain() }

    suspend fun getParticipants(eventId: Long): ApiResult<List<EventParticipantItem>> =
        safeApiCall({ api.getEventParticipants(eventId) }) { list -> list.map { it.toDomain() } }

    suspend fun addParticipants(eventId: Long, studentIds: List<Long>, remarks: String?): ApiResult<List<EventParticipantItem>> =
        safeApiCall({ api.addEventParticipants(eventId, AddParticipantsRequestDto(studentIds, remarks)) }) { list ->
            list.map { it.toDomain() }
        }

    suspend fun importParticipantsCsv(eventId: Long, csv: String): ApiResult<List<EventParticipantItem>> =
        safeApiCall({ api.importParticipantsCsv(eventId, CsvImportRequestDto(csv)) }) { list ->
            list.map { it.toDomain() }
        }

    suspend fun getPendingApprovals(): ApiResult<List<EventParticipantItem>> =
        safeApiCall({ api.getPendingApprovals() }) { list -> list.map { it.toDomain() } }

    suspend fun decideApproval(participantId: Long, sessionId: Long, decision: String, reason: String): ApiResult<EventApprovalItem> =
        safeApiCall({ api.decideEventApproval(EventApprovalDecisionRequestDto(participantId, sessionId, decision, reason)) }) {
            it.toDomain()
        }

    suspend fun getEventHistory(): ApiResult<List<EventApprovalItem>> =
        safeApiCall({ api.getEventHistory() }) { list -> list.map { it.toDomain() } }
}

class AdminAnalyticsRepository(private val api: AttendProApi) {
    suspend fun getAnalytics(classId: Long? = null, studentId: Long? = null): ApiResult<AnalyticsModel> =
        safeApiCall({ api.getAnalyticsDashboard(classId, studentId) }) { it.toDomain() }

    suspend fun listUsers(): ApiResult<List<UserProfile>> =
        safeApiCall({ api.listUsers() }) { list -> list.map { it.toDomain() } }

    suspend fun createUser(req: CreateUserRequestDto): ApiResult<UserProfile> =
        safeApiCall({ api.createUser(req) }) { it.toDomain() }

    suspend fun updateUserRoleStatus(userId: Long, role: UserRole, active: Boolean, reason: String?): ApiResult<UserProfile> =
        safeApiCall({ api.updateUserRoleStatus(userId, UpdateUserRoleStatusRequestDto(role.name, active, reason)) }) {
            it.toDomain()
        }

    suspend fun assignCr(classId: Long, crUserId: Long): ApiResult<ClassroomItem> =
        safeApiCall({ api.assignCr(classId, AssignCrRequestDto(crUserId)) }) { it.toDomain() }

    suspend fun getPolicy(): ApiResult<InstitutionPolicyModel> =
        safeApiCall({ api.getPolicy() }) { it.toDomain() }

    suspend fun updatePolicy(req: UpdateInstitutionPolicyRequestDto): ApiResult<InstitutionPolicyModel> =
        safeApiCall({ api.updatePolicy(req) }) { it.toDomain() }

    suspend fun getAuditLogs(): ApiResult<List<AuditLogItem>> =
        safeApiCall({ api.getAuditLogs(0, 100) }) { page -> page.content.map { it.toDomain() } }

    suspend fun reopenLockedSession(sessionId: Long, reason: String): ApiResult<LectureSessionItem> =
        safeApiCall({ api.reopenLockedSession(sessionId, ReopenSessionRequestDto(reason)) }) { it.toDomain() }

    suspend fun triggerLockJob(): ApiResult<LockJobExecutionDto> =
        safeApiCall({ api.triggerLockJob() }) { it }

    suspend fun getNotifications(): ApiResult<List<NotificationItem>> =
        safeApiCall({ api.getNotifications() }) { list -> list.map { it.toDomain() } }

    suspend fun markNotificationRead(id: Long): ApiResult<NotificationItem> =
        safeApiCall({ api.markNotificationRead(id) }) { it.toDomain() }
}
