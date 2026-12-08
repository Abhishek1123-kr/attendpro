package com.attendpro.controller;

import com.attendpro.dto.EventDtos.*;
import com.attendpro.security.UserPrincipal;
import com.attendpro.service.EventService;
import jakarta.validation.Valid;
import java.util.List;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/v1/events")
public class EventController {

    private final EventService eventService;

    public EventController(EventService eventService) {
        this.eventService = eventService;
    }

    @PostMapping
    @PreAuthorize("hasAnyRole('ADMIN','FACULTY')")
    public ResponseEntity<EventResponse> create(
        @AuthenticationPrincipal UserPrincipal principal,
        @Valid @RequestBody CreateEventRequest request
    ) {
        return ResponseEntity.status(HttpStatus.CREATED).body(eventService.createEvent(principal, request));
    }

    @GetMapping
    public ResponseEntity<List<EventResponse>> list(@AuthenticationPrincipal UserPrincipal principal) {
        return ResponseEntity.ok(eventService.listEvents(principal.getInstitutionId()));
    }

    @PostMapping("/{eventId}/participants")
    @PreAuthorize("hasAnyRole('ADMIN','FACULTY','CR')")
    public ResponseEntity<List<EventParticipantResponse>> addParticipants(
        @AuthenticationPrincipal UserPrincipal principal,
        @PathVariable Long eventId,
        @Valid @RequestBody AddParticipantsRequest request
    ) {
        return ResponseEntity.ok(eventService.addParticipants(principal, eventId, request));
    }

    @PostMapping("/{eventId}/participants/import-csv")
    @PreAuthorize("hasAnyRole('ADMIN','FACULTY','CR')")
    public ResponseEntity<List<EventParticipantResponse>> importCsv(
        @AuthenticationPrincipal UserPrincipal principal,
        @PathVariable Long eventId,
        @Valid @RequestBody ImportParticipantsCsvRequest request
    ) {
        return ResponseEntity.ok(eventService.importParticipantsCsv(principal, eventId, request));
    }

    @GetMapping("/{eventId}/participants")
    public ResponseEntity<List<EventParticipantResponse>> getParticipants(@PathVariable Long eventId) {
        return ResponseEntity.ok(eventService.getParticipants(eventId));
    }

    @GetMapping("/pending-approvals")
    @PreAuthorize("hasAnyRole('ADMIN','FACULTY')")
    public ResponseEntity<List<EventParticipantResponse>> pendingApprovals(@AuthenticationPrincipal UserPrincipal principal) {
        return ResponseEntity.ok(eventService.getPendingParticipants(principal.getInstitutionId()));
    }

    @PostMapping("/approve")
    @PreAuthorize("hasAnyRole('ADMIN','FACULTY')")
    public ResponseEntity<EventApprovalResponse> decide(
        @AuthenticationPrincipal UserPrincipal principal,
        @Valid @RequestBody EventApprovalDecisionRequest request
    ) {
        return ResponseEntity.ok(eventService.decideEventAttendance(principal, request));
    }

    @GetMapping("/history")
    public ResponseEntity<List<EventApprovalResponse>> history(
        @AuthenticationPrincipal UserPrincipal principal,
        @RequestParam(required = false) Long eventId,
        @RequestParam(required = false) Long studentId
    ) {
        return ResponseEntity.ok(eventService.getEventHistory(principal, eventId, studentId));
    }
}
