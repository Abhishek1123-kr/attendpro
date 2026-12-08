package com.attendpro.dto;

import com.attendpro.entity.Enums.ApprovalDecision;
import com.attendpro.entity.Enums.ApprovalStatus;
import com.attendpro.entity.Enums.EventStatus;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotNull;
import java.time.Instant;
import java.time.LocalDate;
import java.time.LocalTime;
import java.util.List;

public final class EventDtos {
    private EventDtos() {}

    public record CreateEventRequest(
        @NotBlank String name,
        String description,
        @NotBlank String organizer,
        @NotBlank String venue,
        @NotNull LocalDate eventDate,
        @NotNull LocalTime startTime,
        @NotNull LocalTime endTime
    ) {}

    public record EventResponse(
        Long id,
        String name,
        String description,
        String organizer,
        String venue,
        LocalDate eventDate,
        LocalTime startTime,
        LocalTime endTime,
        String createdByName,
        EventStatus status,
        long totalParticipants,
        long pendingCount,
        long approvedCount,
        long rejectedCount
    ) {}

    public record AddParticipantsRequest(
        @NotEmpty List<Long> studentIds,
        String remarks
    ) {}

    public record ImportParticipantsCsvRequest(
        @NotBlank String csvContent
    ) {}

    public record EventParticipantResponse(
        Long id,
        Long eventId,
        String eventName,
        LocalDate eventDate,
        Long studentId,
        String studentName,
        String enrollmentNumber,
        String rollNumber,
        String className,
        String submittedByName,
        Long submittedByUserId,
        ApprovalStatus approvalStatus,
        String remarks,
        Instant createdAt
    ) {}

    public record EventApprovalDecisionRequest(
        @NotNull Long eventParticipantId,
        @NotNull Long lectureSessionId,
        @NotNull ApprovalDecision decision,
        @NotBlank(message = "Mandatory approval/rejection reason is required") String reason
    ) {}

    public record EventApprovalResponse(
        Long id,
        Long eventParticipantId,
        Long eventId,
        String eventName,
        Long lectureSessionId,
        String subjectName,
        LocalDate sessionDate,
        Long studentId,
        String studentName,
        String enrollmentNumber,
        String rollNumber,
        String facultyName,
        ApprovalDecision decision,
        String reason,
        Instant decidedAt
    ) {}
}
