package com.attendpro.data.remote

import com.attendpro.data.remote.dto.*
import retrofit2.Response
import retrofit2.http.*

interface AttendProApi {

    // Auth
    @POST("api/v1/auth/login")
    suspend fun login(@Body request: LoginRequestDto): Response<AuthResponseDto>

    @POST("api/v1/auth/refresh")
    suspend fun refresh(@Body request: RefreshRequestDto): Response<AuthResponseDto>

    @POST("api/v1/auth/logout")
    suspend fun logout(@Body request: LogoutRequestDto): Response<Unit>

    @GET("api/v1/auth/me")
    suspend fun me(): Response<UserSummaryDto>

    // Students
    @GET("api/v1/students")
    suspend fun searchStudents(
        @Query("classId") classId: Long? = null,
        @Query("activeOnly") activeOnly: Boolean = false,
        @Query("query") query: String = "",
        @Query("page") page: Int = 0,
        @Query("size") size: Int = 100
    ): Response<PageDto<StudentDto>>

    @GET("api/v1/students/{id}")
    suspend fun getStudent(@Path("id") id: Long): Response<StudentDto>

    @POST("api/v1/students")
    suspend fun createStudent(@Body request: CreateStudentRequestDto): Response<StudentDto>

    @PUT("api/v1/students/{id}")
    suspend fun updateStudent(@Path("id") id: Long, @Body request: UpdateStudentRequestDto): Response<StudentDto>

    @POST("api/v1/students/{id}/replace-id-card")
    suspend fun replaceIdCard(@Path("id") id: Long, @Body request: ReplaceIdCardRequestDto): Response<StudentDto>

    @GET("api/v1/students/{id}/id-card-history")
    suspend fun getIdCardHistory(@Path("id") id: Long): Response<List<IdCardHistoryDto>>

    @POST("api/v1/students/import-csv")
    suspend fun importStudentsCsv(@Body request: CsvImportRequestDto): Response<CsvImportResponseDto>

    // Academics
    @GET("api/v1/academics/classes")
    suspend fun getClasses(): Response<List<ClassroomDto>>

    @POST("api/v1/academics/classes/{classId}/assign-cr")
    suspend fun assignCr(@Path("classId") classId: Long, @Body request: AssignCrRequestDto): Response<ClassroomDto>

    @GET("api/v1/academics/class-subjects")
    suspend fun getClassSubjects(
        @Query("classId") classId: Long? = null,
        @Query("mineOnly") mineOnly: Boolean = false
    ): Response<List<ClassSubjectDto>>

    // Attendance
    @POST("api/v1/attendance/sessions")
    suspend fun createSession(@Body request: CreateLectureSessionRequestDto): Response<LectureSessionDto>

    @GET("api/v1/attendance/sessions")
    suspend fun listSessions(@Query("classId") classId: Long? = null): Response<List<LectureSessionDto>>

    @POST("api/v1/attendance/sessions/{sessionId}/open")
    suspend fun openSession(@Path("sessionId") sessionId: Long): Response<LectureSessionDto>

    @POST("api/v1/attendance/sessions/{sessionId}/finalize")
    suspend fun finalizeSession(@Path("sessionId") sessionId: Long): Response<LectureSessionDto>

    @POST("api/v1/attendance/scan")
    suspend fun scanBarcode(@Body request: ScanBarcodeRequestDto): Response<ScanBarcodeResponseDto>

    @POST("api/v1/attendance/sync-batch")
    suspend fun syncOfflineBatch(@Body request: OfflineSyncBatchRequestDto): Response<OfflineSyncBatchResponseDto>

    @POST("api/v1/attendance/sessions/{sessionId}/correct")
    suspend fun correctAttendance(
        @Path("sessionId") sessionId: Long,
        @Body request: CorrectAttendanceRequestDto
    ): Response<AttendanceRecordDto>

    @GET("api/v1/attendance/sessions/{sessionId}")
    suspend fun getSessionAttendance(@Path("sessionId") sessionId: Long): Response<AttendanceSummaryDto>

    @GET("api/v1/attendance/sessions/{sessionId}/absentees")
    suspend fun getAbsentees(@Path("sessionId") sessionId: Long): Response<List<StudentDto>>

    @GET("api/v1/attendance/sessions/{sessionId}/export")
    suspend fun exportSession(@Path("sessionId") sessionId: Long): Response<AttendanceExportDto>

    @GET("api/v1/attendance/history")
    suspend fun getAttendanceHistory(
        @Query("studentId") studentId: Long? = null,
        @Query("classId") classId: Long? = null
    ): Response<List<AttendanceRecordDto>>

    // Events
    @GET("api/v1/events")
    suspend fun listEvents(): Response<List<EventDto>>

    @POST("api/v1/events")
    suspend fun createEvent(@Body request: CreateEventRequestDto): Response<EventDto>

    @GET("api/v1/events/{eventId}/participants")
    suspend fun getEventParticipants(@Path("eventId") eventId: Long): Response<List<EventParticipantDto>>

    @POST("api/v1/events/{eventId}/participants")
    suspend fun addEventParticipants(
        @Path("eventId") eventId: Long,
        @Body request: AddParticipantsRequestDto
    ): Response<List<EventParticipantDto>>

    @POST("api/v1/events/{eventId}/participants/import-csv")
    suspend fun importParticipantsCsv(
        @Path("eventId") eventId: Long,
        @Body request: CsvImportRequestDto
    ): Response<List<EventParticipantDto>>

    @GET("api/v1/events/pending-approvals")
    suspend fun getPendingApprovals(): Response<List<EventParticipantDto>>

    @POST("api/v1/events/approve")
    suspend fun decideEventApproval(@Body request: EventApprovalDecisionRequestDto): Response<EventApprovalDto>

    @GET("api/v1/events/history")
    suspend fun getEventHistory(): Response<List<EventApprovalDto>>

    // Analytics
    @GET("api/v1/analytics/dashboard")
    suspend fun getAnalyticsDashboard(
        @Query("classId") classId: Long? = null,
        @Query("studentId") studentId: Long? = null
    ): Response<AnalyticsDashboardDto>

    // Admin & Policy
    @GET("api/v1/admin/users")
    suspend fun listUsers(): Response<List<UserSummaryDto>>

    @POST("api/v1/admin/users")
    suspend fun createUser(@Body request: CreateUserRequestDto): Response<UserSummaryDto>

    @PUT("api/v1/admin/users/{userId}")
    suspend fun updateUserRoleStatus(
        @Path("userId") userId: Long,
        @Body request: UpdateUserRoleStatusRequestDto
    ): Response<UserSummaryDto>

    @GET("api/v1/admin/policy")
    suspend fun getPolicy(): Response<InstitutionPolicyDto>

    @PUT("api/v1/admin/policy")
    suspend fun updatePolicy(@Body request: UpdateInstitutionPolicyRequestDto): Response<InstitutionPolicyDto>

    @GET("api/v1/admin/audit-logs")
    suspend fun getAuditLogs(@Query("page") page: Int = 0, @Query("size") size: Int = 50): Response<PageDto<AuditLogDto>>

    @POST("api/v1/admin/sessions/{sessionId}/reopen")
    suspend fun reopenLockedSession(
        @Path("sessionId") sessionId: Long,
        @Body request: ReopenSessionRequestDto
    ): Response<LectureSessionDto>

    @POST("api/v1/admin/lock-jobs/run")
    suspend fun triggerLockJob(): Response<LockJobExecutionDto>

    // Notifications
    @GET("api/v1/notifications")
    suspend fun getNotifications(): Response<List<NotificationDto>>

    @POST("api/v1/notifications/{id}/read")
    suspend fun markNotificationRead(@Path("id") id: Long): Response<NotificationDto>
}
