package com.attendpro.controller;

import com.attendpro.dto.AttendanceDtos.*;
import com.attendpro.dto.StudentDtos.StudentResponse;
import com.attendpro.security.UserPrincipal;
import com.attendpro.service.AttendanceService;
import jakarta.validation.Valid;
import java.time.LocalDate;
import java.util.List;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/v1/attendance")
public class AttendanceController {

    private final AttendanceService attendanceService;

    public AttendanceController(AttendanceService attendanceService) {
        this.attendanceService = attendanceService;
    }

    @PostMapping("/sessions")
    @PreAuthorize("hasAnyRole('ADMIN','FACULTY')")
    public ResponseEntity<LectureSessionResponse> createSession(
        @AuthenticationPrincipal UserPrincipal principal,
        @Valid @RequestBody CreateLectureSessionRequest request
    ) {
        return ResponseEntity.status(HttpStatus.CREATED)
            .body(attendanceService.createSession(principal, request));
    }

    @GetMapping("/sessions")
    public ResponseEntity<List<LectureSessionResponse>> listSessions(
        @AuthenticationPrincipal UserPrincipal principal,
        @RequestParam(required = false) Long classId
    ) {
        return ResponseEntity.ok(attendanceService.listSessions(principal, classId));
    }

    @PostMapping("/sessions/{sessionId}/open")
    @PreAuthorize("hasAnyRole('ADMIN','FACULTY')")
    public ResponseEntity<LectureSessionResponse> openSession(
        @AuthenticationPrincipal UserPrincipal principal,
        @PathVariable Long sessionId
    ) {
        return ResponseEntity.ok(attendanceService.openSession(principal, sessionId));
    }

    @PostMapping("/sessions/{sessionId}/finalize")
    @PreAuthorize("hasAnyRole('ADMIN','FACULTY')")
    public ResponseEntity<LectureSessionResponse> finalizeSession(
        @AuthenticationPrincipal UserPrincipal principal,
        @PathVariable Long sessionId
    ) {
        return ResponseEntity.ok(attendanceService.closeOrFinalizeSession(principal, sessionId));
    }

    @PostMapping("/scan")
    @PreAuthorize("hasAnyRole('ADMIN','FACULTY','CR')")
    public ResponseEntity<ScanBarcodeResponse> scanBarcode(
        @AuthenticationPrincipal UserPrincipal principal,
        @Valid @RequestBody ScanBarcodeRequest request
    ) {
        return ResponseEntity.ok(attendanceService.scanBarcode(principal, request));
    }

    @PostMapping("/sync-batch")
    @PreAuthorize("hasAnyRole('ADMIN','FACULTY','CR')")
    public ResponseEntity<OfflineSyncBatchResponse> syncOfflineBatch(
        @AuthenticationPrincipal UserPrincipal principal,
        @Valid @RequestBody OfflineSyncBatchRequest request
    ) {
        return ResponseEntity.ok(attendanceService.syncOfflineBatch(principal, request));
    }

    @PostMapping("/sessions/{sessionId}/correct")
    @PreAuthorize("hasAnyRole('ADMIN','FACULTY')")
    public ResponseEntity<AttendanceRecordResponse> correctAttendance(
        @AuthenticationPrincipal UserPrincipal principal,
        @PathVariable Long sessionId,
        @Valid @RequestBody CorrectAttendanceRequest request
    ) {
        return ResponseEntity.ok(attendanceService.correctAttendance(principal, sessionId, request));
    }

    @GetMapping("/sessions/{sessionId}")
    @PreAuthorize("hasAnyRole('ADMIN','FACULTY','CR')")
    public ResponseEntity<AttendanceSummaryResponse> getSessionAttendance(
        @AuthenticationPrincipal UserPrincipal principal,
        @PathVariable Long sessionId
    ) {
        return ResponseEntity.ok(attendanceService.getSessionAttendance(principal, sessionId));
    }

    @GetMapping("/sessions/{sessionId}/absentees")
    @PreAuthorize("hasAnyRole('ADMIN','FACULTY','CR')")
    public ResponseEntity<List<StudentResponse>> getAbsentees(
        @AuthenticationPrincipal UserPrincipal principal,
        @PathVariable Long sessionId
    ) {
        return ResponseEntity.ok(attendanceService.getAbsentees(principal, sessionId));
    }

    @GetMapping("/sessions/{sessionId}/export")
    @PreAuthorize("hasAnyRole('ADMIN','FACULTY','CR')")
    public ResponseEntity<AttendanceExportResponse> exportSession(
        @AuthenticationPrincipal UserPrincipal principal,
        @PathVariable Long sessionId
    ) {
        return ResponseEntity.ok(attendanceService.exportSessionReport(principal, sessionId));
    }

    @GetMapping("/history")
    public ResponseEntity<List<AttendanceRecordResponse>> history(
        @AuthenticationPrincipal UserPrincipal principal,
        @RequestParam(required = false) Long studentId,
        @RequestParam(required = false) Long classId,
        @RequestParam(required = false) Long subjectId,
        @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate fromDate,
        @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate toDate
    ) {
        return ResponseEntity.ok(attendanceService.getHistory(principal, studentId, classId, subjectId, fromDate, toDate));
    }
}
