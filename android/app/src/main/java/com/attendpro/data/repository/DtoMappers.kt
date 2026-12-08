package com.attendpro.data.repository

import com.attendpro.data.remote.dto.*
import com.attendpro.domain.model.*

fun UserSummaryDto.toDomain() = UserProfile(
    id = id,
    institutionId = institutionId,
    institutionName = institutionName,
    username = username,
    email = email,
    fullName = fullName,
    phone = phone,
    role = runCatching { UserRole.valueOf(role) }.getOrDefault(UserRole.STUDENT),
    active = active,
    studentId = studentId,
    facultyId = facultyId,
    assignedClassId = assignedClassId,
    assignedClassName = assignedClassName
)

fun StudentDto.toDomain() = StudentItem(
    id = id,
    userId = userId,
    fullName = fullName,
    enrollmentNumber = enrollmentNumber,
    rollNumber = rollNumber,
    classId = classId,
    className = className,
    departmentId = departmentId,
    departmentCode = departmentCode,
    programId = programId,
    programCode = programCode,
    semester = semester,
    division = division,
    photoUrl = photoUrl,
    barcodeIdentifier = barcodeIdentifier,
    idCardVersion = idCardVersion,
    active = active,
    deactivatedReason = deactivatedReason
)

fun ClassroomDto.toDomain() = ClassroomItem(
    id = id,
    name = name,
    semester = semester,
    division = division,
    programCode = programCode,
    academicYearName = academicYearName,
    crUserId = crUserId,
    crName = crName,
    studentCount = studentCount
)

fun ClassSubjectDto.toDomain() = ClassSubjectItem(
    id = id,
    classId = classId,
    className = className,
    division = division,
    semester = semester,
    subjectId = subjectId,
    subjectCode = subjectCode,
    subjectName = subjectName,
    facultyId = facultyId,
    facultyName = facultyName
)

fun LectureSessionDto.toDomain() = LectureSessionItem(
    id = id,
    classSubjectId = classSubjectId,
    classId = classId,
    className = className,
    division = division,
    semester = semester,
    subjectCode = subjectCode,
    subjectName = subjectName,
    facultyName = facultyName,
    sessionDate = sessionDate,
    startTime = startTime,
    endTime = endTime,
    topic = topic,
    status = runCatching { LectureStatus.valueOf(status) }.getOrDefault(LectureStatus.OPEN),
    lockedAt = lockedAt,
    lockReason = lockReason,
    reopenReason = reopenReason,
    totalStudents = totalStudents,
    presentScannedCount = presentScannedCount,
    eventApprovedCount = eventApprovedCount,
    absentCount = absentCount,
    pendingReviewCount = pendingReviewCount,
    attendancePercentage = attendancePercentage
)

fun AttendanceRecordDto.toDomain() = AttendanceRecordItem(
    id = id,
    lectureSessionId = lectureSessionId,
    studentId = studentId,
    studentName = studentName,
    enrollmentNumber = enrollmentNumber,
    rollNumber = rollNumber,
    photoUrl = photoUrl,
    subjectCode = subjectCode,
    subjectName = subjectName,
    className = className,
    division = division,
    sessionDate = sessionDate,
    status = runCatching { AttendanceStatus.valueOf(status) }.getOrDefault(AttendanceStatus.ABSENT),
    scannedByName = scannedByName,
    scannedAt = scannedAt,
    remarks = remarks,
    locked = locked,
    lockedAt = lockedAt,
    correctionReason = correctionReason
)

fun EventDto.toDomain() = EventItem(
    id = id,
    name = name,
    description = description,
    organizer = organizer,
    venue = venue,
    eventDate = eventDate,
    startTime = startTime,
    endTime = endTime,
    createdByName = createdByName,
    status = status,
    totalParticipants = totalParticipants,
    pendingCount = pendingCount,
    approvedCount = approvedCount,
    rejectedCount = rejectedCount
)

fun EventParticipantDto.toDomain() = EventParticipantItem(
    id = id,
    eventId = eventId,
    eventName = eventName,
    eventDate = eventDate,
    studentId = studentId,
    studentName = studentName,
    enrollmentNumber = enrollmentNumber,
    rollNumber = rollNumber,
    className = className,
    submittedByName = submittedByName,
    approvalStatus = approvalStatus,
    remarks = remarks
)

fun EventApprovalDto.toDomain() = EventApprovalItem(
    id = id,
    eventName = eventName,
    subjectName = subjectName,
    sessionDate = sessionDate,
    studentName = studentName,
    enrollmentNumber = enrollmentNumber,
    rollNumber = rollNumber,
    facultyName = facultyName,
    decision = decision,
    reason = reason,
    decidedAt = decidedAt
)

fun AttendanceExportDto.toDomain() = AttendanceExportModel(
    institutionName = institutionName,
    className = className,
    division = division,
    semester = semester,
    subjectCode = subjectCode,
    subjectName = subjectName,
    facultyName = facultyName,
    sessionDate = sessionDate,
    lectureTimeRange = lectureTimeRange,
    sessionStatus = sessionStatus,
    lockedAt = lockedAt,
    totalStudents = totalStudents,
    presentRollNumbers = presentRollNumbers,
    eventApprovedRollNumbers = eventApprovedRollNumbers,
    absentRollNumbers = absentRollNumbers,
    formattedShareText = formattedShareText,
    csvContent = csvContent
)

fun AnalyticsDashboardDto.toDomain() = AnalyticsModel(
    configuredMinThreshold = configuredMinThreshold,
    autoCountEventAsPresent = autoCountEventAsPresent,
    totalSessions = totalSessions,
    totalRecords = totalRecords,
    presentScannedCount = presentScannedCount,
    eventApprovedCount = eventApprovedCount,
    absentCount = absentCount,
    overallClassroomPercentage = overallClassroomPercentage,
    overallEffectivePercentage = overallEffectivePercentage,
    subjectBreakdown = subjectBreakdown.map {
        SubjectBreakdownItem(
            it.subjectCode, it.subjectName, it.totalSessions,
            it.presentScannedCount, it.eventApprovedCount, it.absentCount,
            it.classroomAttendancePercentage, it.combinedEffectivePercentage
        )
    },
    monthlyTrends = monthlyTrends.map {
        MonthlyTrendItem(it.month, it.totalRecords, it.presentScannedCount, it.eventApprovedCount, it.absentCount, it.percentage)
    },
    studentsBelowThreshold = studentsBelowThreshold.map {
        StudentRiskItem(
            it.studentId, it.fullName, it.enrollmentNumber, it.rollNumber, it.className,
            it.totalLectures, it.presentScannedCount, it.eventApprovedCount, it.attendancePercentage
        )
    }
)

fun NotificationDto.toDomain() = NotificationItem(
    id = id,
    title = title,
    message = message,
    category = category,
    read = read,
    createdAt = createdAt
)

fun AuditLogDto.toDomain() = AuditLogItem(
    id = id,
    actorName = actorName,
    actorRole = actorRole,
    actionType = actionType,
    entityType = entityType,
    entityId = entityId,
    reason = reason,
    previousState = previousState,
    newState = newState,
    createdAt = createdAt
)

fun InstitutionPolicyDto.toDomain() = InstitutionPolicyModel(
    id = id,
    code = code,
    name = name,
    shortName = shortName,
    timezone = timezone,
    lockTime = lockTime,
    minAttendancePercentage = minAttendancePercentage,
    barcodeRegex = barcodeRegex,
    autoCountEventAsPresent = autoCountEventAsPresent,
    allowCrEventSubmission = allowCrEventSubmission,
    midnightSpanningPolicy = midnightSpanningPolicy
)
