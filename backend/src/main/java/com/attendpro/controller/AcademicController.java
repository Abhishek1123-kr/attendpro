package com.attendpro.controller;

import com.attendpro.dto.AcademicDtos.*;
import com.attendpro.security.UserPrincipal;
import com.attendpro.service.AcademicService;
import jakarta.validation.Valid;
import java.util.List;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/v1/academics")
public class AcademicController {

    private final AcademicService academicService;

    public AcademicController(AcademicService academicService) {
        this.academicService = academicService;
    }

    @GetMapping("/classes")
    public ResponseEntity<List<ClassroomResponse>> getClasses(@AuthenticationPrincipal UserPrincipal principal) {
        return ResponseEntity.ok(academicService.getClasses(principal.getInstitutionId()));
    }

    @PostMapping("/classes")
    @PreAuthorize("hasRole('ADMIN')")
    public ResponseEntity<ClassroomResponse> createClass(
        @AuthenticationPrincipal UserPrincipal principal,
        @Valid @RequestBody CreateClassroomRequest request
    ) {
        return ResponseEntity.status(HttpStatus.CREATED)
            .body(academicService.createClassroom(principal.getInstitutionId(), request));
    }

    @PostMapping("/classes/{classId}/assign-cr")
    @PreAuthorize("hasRole('ADMIN')")
    public ResponseEntity<ClassroomResponse> assignCr(
        @PathVariable Long classId,
        @AuthenticationPrincipal UserPrincipal principal,
        @Valid @RequestBody AssignCrRequest request
    ) {
        return ResponseEntity.ok(academicService.assignCr(classId, principal.getUserId(), request));
    }

    @GetMapping("/subjects")
    public ResponseEntity<List<SubjectResponse>> getSubjects(@AuthenticationPrincipal UserPrincipal principal) {
        return ResponseEntity.ok(academicService.getSubjects(principal.getInstitutionId()));
    }

    @PostMapping("/subjects")
    @PreAuthorize("hasRole('ADMIN')")
    public ResponseEntity<SubjectResponse> createSubject(
        @AuthenticationPrincipal UserPrincipal principal,
        @Valid @RequestBody CreateSubjectRequest request
    ) {
        return ResponseEntity.status(HttpStatus.CREATED)
            .body(academicService.createSubject(principal.getInstitutionId(), request));
    }

    @GetMapping("/faculty")
    @PreAuthorize("hasAnyRole('ADMIN','FACULTY','CR')")
    public ResponseEntity<List<FacultyResponse>> getFaculty(@AuthenticationPrincipal UserPrincipal principal) {
        return ResponseEntity.ok(academicService.getFaculty(principal.getInstitutionId()));
    }

    @GetMapping("/class-subjects")
    public ResponseEntity<List<ClassSubjectResponse>> getClassSubjects(
        @AuthenticationPrincipal UserPrincipal principal,
        @RequestParam(required = false) Long classId,
        @RequestParam(defaultValue = "false") boolean mineOnly
    ) {
        Long facultyUserId = mineOnly ? principal.getUserId() : null;
        return ResponseEntity.ok(academicService.getClassSubjects(principal.getInstitutionId(), classId, facultyUserId));
    }

    @PostMapping("/assign-faculty")
    @PreAuthorize("hasRole('ADMIN')")
    public ResponseEntity<ClassSubjectResponse> assignFaculty(@Valid @RequestBody AssignFacultyRequest request) {
        return ResponseEntity.ok(academicService.assignFaculty(request));
    }
}
