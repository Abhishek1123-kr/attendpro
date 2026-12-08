package com.attendpro.data.remote.dto

data class LoginRequestDto(
    val usernameOrEmail: String,
    val password: String,
    val deviceInfo: String? = "Android-AttendPro"
)

data class RefreshRequestDto(
    val refreshToken: String,
    val deviceInfo: String? = "Android-AttendPro"
)

data class LogoutRequestDto(val refreshToken: String?)

data class UserSummaryDto(
    val id: Long,
    val institutionId: Long,
    val institutionName: String,
    val username: String,
    val email: String,
    val fullName: String,
    val phone: String?,
    val role: String,
    val active: Boolean,
    val studentId: Long?,
    val facultyId: Long?,
    val assignedClassId: Long?,
    val assignedClassName: String?,
    val lastLoginAt: String?
)

data class AuthResponseDto(
    val accessToken: String,
    val refreshToken: String,
    val tokenType: String,
    val expiresInSeconds: Long,
    val user: UserSummaryDto
)

data class PageDto<T>(
    val content: List<T>,
    val totalElements: Long,
    val totalPages: Int,
    val number: Int
)

data class StudentDto(
    val id: Long,
    val userId: Long?,
    val fullName: String,
    val enrollmentNumber: String,
    val rollNumber: String,
    val classId: Long,
    val className: String,
    val departmentId: Long,
    val departmentCode: String,
    val programId: Long,
    val programCode: String,
    val semester: Int,
    val division: String,
    val photoUrl: String?,
    val barcodeIdentifier: String,
    val idCardVersion: Int,
    val active: Boolean,
    val deactivatedReason: String?,
    val createdAt: String?
)

data class CreateStudentRequestDto(
    val fullName: String,
    val enrollmentNumber: String,
    val rollNumber: String,
    val classId: Long,
    val departmentId: Long = 1L,
    val programId: Long = 1L,
    val semester: Int,
    val division: String,
    val photoUrl: String? = null,
    val barcodeIdentifier: String? = null,
    val createUserAccount: Boolean = false,
    val email: String? = null,
    val initialPassword: String? = null
)

data class UpdateStudentRequestDto(
    val fullName: String,
    val rollNumber: String,
    val classId: Long,
    val departmentId: Long,
    val programId: Long,
    val semester: Int,
    val division: String,
    val photoUrl: String? = null,
    val active: Boolean? = null,
    val deactivatedReason: String? = null
)

data class ReplaceIdCardRequestDto(
    val newBarcodeIdentifier: String?,
    val reason: String
)

data class IdCardHistoryDto(
    val id: Long,
    val oldBarcodeIdentifier: String,
    val newBarcodeIdentifier: String,
    val cardVersion: Int,
    val reason: String,
    val replacedByName: String,
    val replacedAt: String
)

data class CsvImportRequestDto(val csvContent: String)

data class CsvImportResponseDto(
    val totalRows: Int,
    val importedCount: Int,
    val skippedCount: Int,
    val errors: List<String>
)

data class ClassroomDto(
    val id: Long,
    val name: String,
    val semester: Int,
    val division: String,
    val programId: Long,
    val programCode: String,
    val programName: String,
    val academicYearId: Long,
    val academicYearName: String,
    val crUserId: Long?,
    val crName: String?,
    val studentCount: Long,
    val active: Boolean
)

data class ClassSubjectDto(
    val id: Long,
    val classId: Long,
    val className: String,
    val division: String,
    val semester: Int,
    val subjectId: Long,
    val subjectCode: String,
    val subjectName: String,
    val facultyId: Long,
    val facultyName: String,
    val academicYearName: String
)

data class CreateLectureSessionRequestDto(
    val classSubjectId: Long,
    val sessionDate: String,
    val startTime: String,
    val endTime: String,
    val topic: String?,
    val initialStatus: String = "OPEN"
)

data class LectureSessionDto(
    val id: Long,
    val classSubjectId: Long,
    val classId: Long,
    val className: String,
    val division: String,
    val semester: Int,
    val subjectId: Long,
    val subjectCode: String,
    val subjectName: String,
    val facultyId: Long,
    val facultyName: String,
    val sessionDate: String,
    val startTime: String,
    val endTime: String,
    val topic: String?,
    val status: String,
    val openedAt: String?,
    val closedAt: String?,
    val lockedAt: String?,
    val lockReason: String?,
    val reopenedAt: String?,
    val reopenReason: String?,
    val totalStudents: Long,
    val presentScannedCount: Long,
    val eventApprovedCount: Long,
    val absentCount: Long,
    val pendingReviewCount: Long,
    val attendancePercentage: Double
)

data class ScanBarcodeRequestDto(
    val lectureSessionId: Long,
    val barcodeIdentifier: String,
    val idempotencyKey: String,
    val deviceInfo: String? = null,
    val offlineCapturedAt: String? = null
)

data class AttendanceRecordDto(
    val id: Long,
    val lectureSessionId: Long,
    val studentId: Long,
    val studentName: String,
    val enrollmentNumber: String,
    val rollNumber: String,
    val photoUrl: String?,
    val subjectCode: String,
    val subjectName: String,
    val className: String,
    val division: String,
    val sessionDate: String,
    val status: String,
    val idempotencyKey: String,
    val scannedByName: String?,
    val scannedAt: String?,
    val remarks: String?,
    val locked: Boolean,
    val lockedAt: String?,
    val correctedByName: String?,
    val correctionReason: String?,
    val correctedAt: String?
)

data class ScanBarcodeResponseDto(
    val outcome: String,
    val accepted: Boolean,
    val message: String,
    val record: AttendanceRecordDto?,
    val student: StudentDto?,
    val serverTimestamp: String?
)

data class OfflineSyncBatchRequestDto(val scans: List<ScanBarcodeRequestDto>)

data class OfflineSyncItemResultDto(
    val idempotencyKey: String,
    val barcodeIdentifier: String,
    val result: ScanBarcodeResponseDto
)

data class OfflineSyncBatchResponseDto(
    val totalSubmitted: Int,
    val acceptedCount: Int,
    val duplicateCount: Int,
    val rejectedCount: Int,
    val results: List<OfflineSyncItemResultDto>
)

data class CorrectAttendanceRequestDto(
    val studentId: Long,
    val newStatus: String,
    val reason: String
)

data class AttendanceSummaryDto(
    val session: LectureSessionDto,
    val records: List<AttendanceRecordDto>,
    val unmarkedStudents: List<StudentDto>
)

data class AttendanceExportDto(
    val institutionName: String,
    val className: String,
    val division: String,
    val semester: Int,
    val subjectCode: String,
    val subjectName: String,
    val facultyName: String,
    val sessionDate: String,
    val lectureTimeRange: String,
    val sessionStatus: String,
    val lockedAt: String?,
    val totalStudents: Int,
    val presentRollNumbers: List<String>,
    val eventApprovedRollNumbers: List<String>,
    val absentRollNumbers: List<String>,
    val formattedShareText: String,
    val csvContent: String
)

data class CreateEventRequestDto(
    val name: String,
    val description: String?,
    val organizer: String,
    val venue: String,
    val eventDate: String,
    val startTime: String,
    val endTime: String
)

data class EventDto(
    val id: Long,
    val name: String,
    val description: String?,
    val organizer: String,
    val venue: String,
    val eventDate: String,
    val startTime: String,
    val endTime: String,
    val createdByName: String,
    val status: String,
    val totalParticipants: Long,
    val pendingCount: Long,
    val approvedCount: Long,
    val rejectedCount: Long
)

data class AddParticipantsRequestDto(
    val studentIds: List<Long>,
    val remarks: String?
)

data class EventParticipantDto(
    val id: Long,
    val eventId: Long,
    val eventName: String,
    val eventDate: String,
    val studentId: Long,
    val studentName: String,
    val enrollmentNumber: String,
    val rollNumber: String,
    val className: String,
    val submittedByName: String,
    val submittedByUserId: Long,
    val approvalStatus: String,
    val remarks: String?,
    val createdAt: String?
)

data class EventApprovalDecisionRequestDto(
    val eventParticipantId: Long,
    val lectureSessionId: Long,
    val decision: String,
    val reason: String
)

data class EventApprovalDto(
    val id: Long,
    val eventParticipantId: Long,
    val eventId: Long,
    val eventName: String,
    val lectureSessionId: Long,
    val subjectName: String,
    val sessionDate: String,
    val studentId: Long,
    val studentName: String,
    val enrollmentNumber: String,
    val rollNumber: String,
    val facultyName: String,
    val decision: String,
    val reason: String,
    val decidedAt: String
)

data class AnalyticsDashboardDto(
    val configuredMinThreshold: Double,
    val autoCountEventAsPresent: Boolean,
    val totalSessions: Long,
    val totalRecords: Long,
    val presentScannedCount: Long,
    val eventApprovedCount: Long,
    val absentCount: Long,
    val overallClassroomPercentage: Double,
    val overallEffectivePercentage: Double,
    val subjectBreakdown: List<SubjectBreakdownDto>,
    val monthlyTrends: List<MonthlyTrendDto>,
    val studentsBelowThreshold: List<StudentRiskDto>
)

data class SubjectBreakdownDto(
    val subjectId: Long,
    val subjectCode: String,
    val subjectName: String,
    val totalSessions: Long,
    val presentScannedCount: Long,
    val eventApprovedCount: Long,
    val absentCount: Long,
    val classroomAttendancePercentage: Double,
    val combinedEffectivePercentage: Double
)

data class MonthlyTrendDto(
    val month: String,
    val totalRecords: Long,
    val presentScannedCount: Long,
    val eventApprovedCount: Long,
    val absentCount: Long,
    val percentage: Double
)

data class StudentRiskDto(
    val studentId: Long,
    val fullName: String,
    val enrollmentNumber: String,
    val rollNumber: String,
    val className: String,
    val totalLectures: Long,
    val presentScannedCount: Long,
    val eventApprovedCount: Long,
    val attendancePercentage: Double
)

data class ReopenSessionRequestDto(val reason: String)

data class AssignCrRequestDto(val crUserId: Long)

data class UpdateUserRoleStatusRequestDto(
    val role: String,
    val active: Boolean,
    val reason: String?
)

data class CreateUserRequestDto(
    val username: String,
    val email: String,
    val fullName: String,
    val phone: String?,
    val role: String,
    val password: String
)

data class AuditLogDto(
    val id: Long,
    val actorName: String,
    val actorRole: String,
    val actionType: String,
    val entityType: String,
    val entityId: Long?,
    val reason: String?,
    val previousState: String?,
    val newState: String?,
    val ipAddress: String?,
    val createdAt: String
)

data class InstitutionPolicyDto(
    val id: Long,
    val code: String,
    val name: String,
    val shortName: String,
    val timezone: String,
    val lockTime: String,
    val minAttendancePercentage: Double,
    val barcodeRegex: String,
    val autoCountEventAsPresent: Boolean,
    val allowCrEventSubmission: Boolean,
    val midnightSpanningPolicy: String
)

data class UpdateInstitutionPolicyRequestDto(
    val name: String,
    val timezone: String,
    val lockTime: String,
    val minAttendancePercentage: Double,
    val barcodeRegex: String,
    val autoCountEventAsPresent: Boolean,
    val allowCrEventSubmission: Boolean,
    val midnightSpanningPolicy: String
)

data class LockJobExecutionDto(
    val id: Long,
    val targetDate: String,
    val status: String,
    val sessionsLocked: Int,
    val recordsLocked: Int,
    val absenteesMarked: Int,
    val executedAt: String,
    val errorMessage: String?
)

data class NotificationDto(
    val id: Long,
    val title: String,
    val message: String,
    val category: String,
    val referenceType: String?,
    val referenceId: Long?,
    val read: Boolean,
    val createdAt: String
)

data class ApiErrorDto(
    val timestamp: String?,
    val status: Int?,
    val code: String?,
    val message: String?
)
