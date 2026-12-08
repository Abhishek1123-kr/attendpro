package com.attendpro.dto;

import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import java.time.Instant;
import java.util.List;

public final class StudentDtos {
    private StudentDtos() {}

    public record CreateStudentRequest(
        @NotBlank String fullName,
        @NotBlank String enrollmentNumber,
        @NotBlank String rollNumber,
        @NotNull Long classId,
        @NotNull Long departmentId,
        @NotNull Long programId,
        @Min(1) int semester,
        @NotBlank String division,
        String photoUrl,
        String barcodeIdentifier,
        boolean createUserAccount,
        String email,
        String initialPassword
    ) {}

    public record UpdateStudentRequest(
        @NotBlank String fullName,
        @NotBlank String rollNumber,
        @NotNull Long classId,
        @NotNull Long departmentId,
        @NotNull Long programId,
        @Min(1) int semester,
        @NotBlank String division,
        String photoUrl,
        Boolean active,
        String deactivatedReason
    ) {}

    public record ReplaceIdCardRequest(
        String newBarcodeIdentifier,
        @NotBlank(message = "Replacement reason is mandatory") String reason
    ) {}

    public record CsvImportRequest(
        @NotBlank(message = "CSV content is required") String csvContent
    ) {}

    public record StudentResponse(
        Long id,
        Long userId,
        String fullName,
        String enrollmentNumber,
        String rollNumber,
        Long classId,
        String className,
        Long departmentId,
        String departmentCode,
        Long programId,
        String programCode,
        int semester,
        String division,
        String photoUrl,
        String barcodeIdentifier,
        int idCardVersion,
        boolean active,
        String deactivatedReason,
        Instant createdAt
    ) {}

    public record IdCardHistoryResponse(
        Long id,
        String oldBarcodeIdentifier,
        String newBarcodeIdentifier,
        int cardVersion,
        String reason,
        String replacedByName,
        Instant replacedAt
    ) {}

    public record CsvImportResponse(
        int totalRows,
        int importedCount,
        int skippedCount,
        List<String> errors
    ) {}
}
