package com.attendpro.dto;

import com.attendpro.entity.Enums.AttendanceStatus;
import com.attendpro.entity.Enums.LectureStatus;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import java.time.Instant;
import java.time.LocalDate;
import java.time.LocalTime;
import java.util.List;

public final class AttendanceDtos {
    private AttendanceDtos() {}

    public record CreateLectureSessionRequest(
        @NotNull Long classSubjectId,
        @NotNull LocalDate sessionDate,
        @NotNull LocalTime startTime,
        @NotNull LocalTime endTime,
        String topic,
        LectureStatus initialStatus
    ) {}

    public record LectureSessionResponse(
        Long id,
        Long classSubjectId,
        Long classId,
        String className,
        String division,
        int semester,
        Long subjectId,
        String subjectCode,
        String subjectName,
        Long facultyId,
        String facultyName,
        LocalDate sessionDate,
        LocalTime startTime,
        LocalTime endTime,
        String topic,
        LectureStatus status,
        Instant openedAt,
        Instant closedAt,
        Instant lockedAt,
        String lockReason,
        Instant reopenedAt,
        String reopenReason,
        long totalStudents,
        long presentScannedCount,
        long eventApprovedCount,
        long absentCount,
        long pendingReviewCount,
        double attendancePercentage
    ) {}

    public record ScanBarcodeRequest(
        @NotNull Long lectureSessionId,
        @NotBlank(message = "Barcode identifier is required") String barcodeIdentifier,
        @NotBlank(message = "Idempotency key is required") String idempotencyKey,
        String deviceInfo,
        Instant offlineCapturedAt
    ) {}

    public enum ScanOutcome {
        MARKED_PRESENT,
        ALREADY_SCANNED,
        INVALID_BARCODE,
        UNKNOWN_STUDENT,
        INACTIVE_STUDENT,
        WRONG_CLASS,
        CLOSED_LECTURE,
        LOCKED_LECTURE,
        UNAUTHORIZED_CR
    }

    public record ScanBarcodeResponse(
        ScanOutcome outcome,
        boolean accepted,
        String message,
        AttendanceRecordResponse record,
        StudentDtos.StudentResponse student,
        Instant serverTimestamp
    ) {}

    public record OfflineSyncBatchRequest(
        @NotNull List<ScanBarcodeRequest> scans
    ) {}

    public record OfflineSyncItemResult(
        String idempotencyKey,
        String barcodeIdentifier,
        ScanBarcodeResponse result
    ) {}

    public record OfflineSyncBatchResponse(
        int totalSubmitted,
        int acceptedCount,
        int duplicateCount,
        int rejectedCount,
        List<OfflineSyncItemResult> results
    ) {}

    public record AttendanceRecordResponse(
        Long id,
        Long lectureSessionId,
        Long studentId,
        String studentName,
        String enrollmentNumber,
        String rollNumber,
        String photoUrl,
        String subjectCode,
        String subjectName,
        String className,
        String division,
        LocalDate sessionDate,
        AttendanceStatus status,
        String idempotencyKey,
        String scannedByName,
        Instant scannedAt,
        String remarks,
        boolean locked,
        Instant lockedAt,
        String correctedByName,
        String correctionReason,
        Instant correctedAt
    ) {}

    public record CorrectAttendanceRequest(
        @NotNull Long studentId,
        @NotNull AttendanceStatus newStatus,
        @NotBlank(message = "Correction reason is mandatory") String reason
    ) {}

    public record AttendanceSummaryResponse(
        LectureSessionResponse session,
        List<AttendanceRecordResponse> records,
        List<StudentDtos.StudentResponse> unmarkedStudents
    ) {}

    public record AttendanceExportResponse(
        String institutionName,
        String className,
        String division,
        int semester,
        String subjectCode,
        String subjectName,
        String facultyName,
        LocalDate sessionDate,
        String lectureTimeRange,
        LectureStatus sessionStatus,
        Instant lockedAt,
        int totalStudents,
        List<String> presentRollNumbers,
        List<String> eventApprovedRollNumbers,
        List<String> absentRollNumbers,
        String formattedShareText,
        String csvContent
    ) {}
}
