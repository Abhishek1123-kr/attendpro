package com.attendpro.controller;

import com.attendpro.dto.AdminDtos.*;
import com.attendpro.dto.AttendanceDtos.LectureSessionResponse;
import com.attendpro.dto.AuthDtos.UserSummary;
import com.attendpro.security.UserPrincipal;
import com.attendpro.service.AdminService;
import com.attendpro.service.AttendanceLockService;
import jakarta.validation.Valid;
import java.time.LocalDate;
import java.util.List;
import org.springframework.data.domain.Page;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/v1/admin")
public class AdminController {

    private final AdminService adminService;
    private final AttendanceLockService lockService;

    public AdminController(AdminService adminService, AttendanceLockService lockService) {
        this.adminService = adminService;
        this.lockService = lockService;
    }

    @GetMapping("/users")
    @PreAuthorize("hasRole('ADMIN')")
    public ResponseEntity<List<UserSummary>> listUsers(@AuthenticationPrincipal UserPrincipal principal) {
        return ResponseEntity.ok(adminService.listUsers(principal.getInstitutionId()));
    }

    @PostMapping("/users")
    @PreAuthorize("hasRole('ADMIN')")
    public ResponseEntity<UserSummary> createUser(
        @AuthenticationPrincipal UserPrincipal principal,
        @Valid @RequestBody CreateUserRequest request
    ) {
        return ResponseEntity.status(HttpStatus.CREATED).body(adminService.createUser(principal, request));
    }

    @PutMapping("/users/{userId}")
    @PreAuthorize("hasRole('ADMIN')")
    public ResponseEntity<UserSummary> updateUser(
        @AuthenticationPrincipal UserPrincipal principal,
        @PathVariable Long userId,
        @Valid @RequestBody UpdateUserRoleStatusRequest request
    ) {
        return ResponseEntity.ok(adminService.updateUserRoleStatus(principal, userId, request));
    }

    @GetMapping("/policy")
    public ResponseEntity<InstitutionPolicyResponse> getPolicy(@AuthenticationPrincipal UserPrincipal principal) {
        return ResponseEntity.ok(adminService.getPolicy(principal.getInstitutionId()));
    }

    @PutMapping("/policy")
    @PreAuthorize("hasAnyRole('ADMIN','FACULTY')")
    public ResponseEntity<InstitutionPolicyResponse> updatePolicy(
        @AuthenticationPrincipal UserPrincipal principal,
        @Valid @RequestBody UpdateInstitutionPolicyRequest request
    ) {
        return ResponseEntity.ok(adminService.updatePolicy(principal, request));
    }

    @GetMapping("/audit-logs")
    @PreAuthorize("hasRole('ADMIN')")
    public ResponseEntity<Page<AuditLogResponse>> auditLogs(
        @AuthenticationPrincipal UserPrincipal principal,
        @RequestParam(defaultValue = "0") int page,
        @RequestParam(defaultValue = "50") int size
    ) {
        return ResponseEntity.ok(adminService.getAuditLogs(principal.getInstitutionId(), page, size));
    }

    @PostMapping("/sessions/{sessionId}/reopen")
    @PreAuthorize("hasRole('ADMIN')")
    public ResponseEntity<LectureSessionResponse> reopenLockedSession(
        @AuthenticationPrincipal UserPrincipal principal,
        @PathVariable Long sessionId,
        @Valid @RequestBody ReopenSessionRequest request
    ) {
        return ResponseEntity.ok(lockService.reopenLockedSession(principal, sessionId, request.reason()));
    }

    @PostMapping("/lock-jobs/run")
    @PreAuthorize("hasRole('ADMIN')")
    public ResponseEntity<LockJobExecutionResponse> triggerLockJob(
        @AuthenticationPrincipal UserPrincipal principal,
        @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate targetDate
    ) {
        LocalDate date = targetDate != null ? targetDate : LocalDate.now();
        return ResponseEntity.ok(lockService.lockInstitutionUpToDate(
            principal.getInstitutionId(), date, "Manual lock triggered by ADMIN"
        ));
    }

    @GetMapping("/lock-jobs")
    @PreAuthorize("hasAnyRole('ADMIN','FACULTY')")
    public ResponseEntity<List<LockJobExecutionResponse>> lockJobs(@AuthenticationPrincipal UserPrincipal principal) {
        return ResponseEntity.ok(lockService.getJobHistory(principal.getInstitutionId()));
    }
}
