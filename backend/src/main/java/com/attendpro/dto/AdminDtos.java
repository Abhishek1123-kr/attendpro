package com.attendpro.dto;

import com.attendpro.entity.Enums.LockJobStatus;
import com.attendpro.entity.Enums.MidnightPolicy;
import com.attendpro.entity.Enums.Role;
import jakarta.validation.constraints.DecimalMax;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import java.math.BigDecimal;
import java.time.Instant;
import java.time.LocalDate;

public final class AdminDtos {
    private AdminDtos() {}

    public record CreateUserRequest(
        @NotBlank String username,
        @NotBlank @Email String email,
        @NotBlank String fullName,
        String phone,
        @NotNull Role role,
        @NotBlank String password,
        Long departmentId,
        String employeeCode,
        String designation
    ) {}

    public record UpdateUserRoleStatusRequest(
        @NotNull Role role,
        @NotNull Boolean active,
        String reason
    ) {}

    public record ReopenSessionRequest(
        @NotBlank(message = "Mandatory reason is required to reopen locked attendance") String reason
    ) {}

    public record InstitutionPolicyResponse(
        Long id,
        String code,
        String name,
        String shortName,
        String timezone,
        String lockTime,
        BigDecimal minAttendancePercentage,
        String barcodeRegex,
        boolean autoCountEventAsPresent,
        boolean allowCrEventSubmission,
        MidnightPolicy midnightSpanningPolicy
    ) {}

    public record UpdateInstitutionPolicyRequest(
        @NotBlank String name,
        @NotBlank String timezone,
        @NotBlank String lockTime,
        @NotNull @DecimalMin("0.0") @DecimalMax("100.0") BigDecimal minAttendancePercentage,
        @NotBlank String barcodeRegex,
        boolean autoCountEventAsPresent,
        boolean allowCrEventSubmission,
        @NotNull MidnightPolicy midnightSpanningPolicy
    ) {}

    public record AuditLogResponse(
        Long id,
        String actorName,
        String actorRole,
        String actionType,
        String entityType,
        Long entityId,
        String reason,
        String previousState,
        String newState,
        String ipAddress,
        Instant createdAt
    ) {}

    public record LockJobExecutionResponse(
        Long id,
        LocalDate targetDate,
        LockJobStatus status,
        int sessionsLocked,
        int recordsLocked,
        int absenteesMarked,
        Instant executedAt,
        String errorMessage
    ) {}

    public record NotificationResponse(
        Long id,
        String title,
        String message,
        String category,
        String referenceType,
        Long referenceId,
        boolean read,
        Instant createdAt
    ) {}
}
