package com.attendpro.domain.model

enum class UserRole {
    ADMIN, FACULTY, CR, STUDENT
}

enum class LectureStatus {
    SCHEDULED, OPEN, CLOSED, LOCKED
}

enum class AttendanceStatus {
    PRESENT_SCANNED,
    EVENT_APPROVED,
    ABSENT,
    PENDING_REVIEW,
    REJECTED_EVENT_REQUEST
}

enum class ScanOutcome {
    MARKED_PRESENT,
    ALREADY_SCANNED,
    INVALID_BARCODE,
    UNKNOWN_STUDENT,
    INACTIVE_STUDENT,
    WRONG_CLASS,
    CLOSED_LECTURE,
    LOCKED_LECTURE,
    UNAUTHORIZED_CR,
    PENDING_SYNC
}

enum class ThemeMode {
    SYSTEM, DARK, LIGHT
}

data class UserProfile(
    val id: Long,
    val institutionId: Long,
    val institutionName: String,
    val username: String,
    val email: String,
    val fullName: String,
    val phone: String?,
    val role: UserRole,
    val active: Boolean,
    val studentId: Long?,
    val facultyId: Long?,
    val assignedClassId: Long?,
    val assignedClassName: String?
)

data class StudentItem(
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
    val deactivatedReason: String?
)

data class ClassroomItem(
    val id: Long,
    val name: String,
    val semester: Int,
    val division: String,
    val programCode: String,
    val academicYearName: String,
    val crUserId: Long?,
    val crName: String?,
    val studentCount: Long
)

data class ClassSubjectItem(
    val id: Long,
    val classId: Long,
    val className: String,
    val division: String,
    val semester: Int,
    val subjectId: Long,
    val subjectCode: String,
    val subjectName: String,
    val facultyId: Long,
    val facultyName: String
)

data class LectureSessionItem(
    val id: Long,
    val classSubjectId: Long,
    val classId: Long,
    val className: String,
    val division: String,
    val semester: Int,
    val subjectCode: String,
    val subjectName: String,
    val facultyName: String,
    val sessionDate: String,
    val startTime: String,
    val endTime: String,
    val topic: String?,
    val status: LectureStatus,
    val lockedAt: String?,
    val lockReason: String?,
    val reopenReason: String?,
    val totalStudents: Long,
    val presentScannedCount: Long,
    val eventApprovedCount: Long,
    val absentCount: Long,
    val pendingReviewCount: Long,
    val attendancePercentage: Double
)

data class AttendanceRecordItem(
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
    val status: AttendanceStatus,
    val scannedByName: String?,
    val scannedAt: String?,
    val remarks: String?,
    val locked: Boolean,
    val lockedAt: String?,
    val correctionReason: String?
)

data class ScanResultModel(
    val outcome: ScanOutcome,
    val accepted: Boolean,
    val message: String,
    val student: StudentItem?,
    val record: AttendanceRecordItem?,
    val serverTimestamp: String?,
    val barcodeAttempted: String
)

data class EventItem(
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

data class EventParticipantItem(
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
    val approvalStatus: String,
    val remarks: String?
)

data class EventApprovalItem(
    val id: Long,
    val eventName: String,
    val subjectName: String,
    val sessionDate: String,
    val studentName: String,
    val enrollmentNumber: String,
    val rollNumber: String,
    val facultyName: String,
    val decision: String,
    val reason: String,
    val decidedAt: String
)

data class AttendanceExportModel(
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

data class AnalyticsModel(
    val configuredMinThreshold: Double,
    val autoCountEventAsPresent: Boolean,
    val totalSessions: Long,
    val totalRecords: Long,
    val presentScannedCount: Long,
    val eventApprovedCount: Long,
    val absentCount: Long,
    val overallClassroomPercentage: Double,
    val overallEffectivePercentage: Double,
    val subjectBreakdown: List<SubjectBreakdownItem>,
    val monthlyTrends: List<MonthlyTrendItem>,
    val studentsBelowThreshold: List<StudentRiskItem>
)

data class SubjectBreakdownItem(
    val subjectCode: String,
    val subjectName: String,
    val totalSessions: Long,
    val presentScannedCount: Long,
    val eventApprovedCount: Long,
    val absentCount: Long,
    val classroomAttendancePercentage: Double,
    val combinedEffectivePercentage: Double
)

data class MonthlyTrendItem(
    val month: String,
    val totalRecords: Long,
    val presentScannedCount: Long,
    val eventApprovedCount: Long,
    val absentCount: Long,
    val percentage: Double
)

data class StudentRiskItem(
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

data class NotificationItem(
    val id: Long,
    val title: String,
    val message: String,
    val category: String,
    val read: Boolean,
    val createdAt: String
)

data class AuditLogItem(
    val id: Long,
    val actorName: String,
    val actorRole: String,
    val actionType: String,
    val entityType: String,
    val entityId: Long?,
    val reason: String?,
    val previousState: String?,
    val newState: String?,
    val createdAt: String
)

data class InstitutionPolicyModel(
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
