package com.attendpro.controller;

import com.attendpro.dto.StudentDtos.*;
import com.attendpro.security.UserPrincipal;
import com.attendpro.service.StudentService;
import jakarta.validation.Valid;
import java.util.List;
import org.springframework.data.domain.Page;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/v1/students")
public class StudentController {

    private final StudentService studentService;

    public StudentController(StudentService studentService) {
        this.studentService = studentService;
    }

    @PostMapping
    @PreAuthorize("hasRole('ADMIN')")
    public ResponseEntity<StudentResponse> create(
        @AuthenticationPrincipal UserPrincipal principal,
        @Valid @RequestBody CreateStudentRequest request
    ) {
        return ResponseEntity.status(HttpStatus.CREATED)
            .body(studentService.createStudent(principal.getInstitutionId(), principal.getUserId(), request));
    }

    @GetMapping
    @PreAuthorize("hasAnyRole('ADMIN','FACULTY','CR')")
    public ResponseEntity<Page<StudentResponse>> search(
        @AuthenticationPrincipal UserPrincipal principal,
        @RequestParam(required = false) Long classId,
        @RequestParam(defaultValue = "false") boolean activeOnly,
        @RequestParam(defaultValue = "") String query,
        @RequestParam(defaultValue = "0") int page,
        @RequestParam(defaultValue = "50") int size
    ) {
        return ResponseEntity.ok(studentService.searchStudents(
            principal.getInstitutionId(), classId, activeOnly, query, page, size
        ));
    }

    @GetMapping("/{id}")
    @PreAuthorize("hasAnyRole('ADMIN','FACULTY','CR','STUDENT')")
    public ResponseEntity<StudentResponse> get(@PathVariable Long id) {
        return ResponseEntity.ok(studentService.getStudent(id));
    }

    @PutMapping("/{id}")
    @PreAuthorize("hasRole('ADMIN')")
    public ResponseEntity<StudentResponse> update(
        @PathVariable Long id,
        @AuthenticationPrincipal UserPrincipal principal,
        @Valid @RequestBody UpdateStudentRequest request
    ) {
        return ResponseEntity.ok(studentService.updateStudent(id, principal.getUserId(), request));
    }

    @PostMapping("/{id}/replace-id-card")
    @PreAuthorize("hasRole('ADMIN')")
    public ResponseEntity<StudentResponse> replaceIdCard(
        @PathVariable Long id,
        @AuthenticationPrincipal UserPrincipal principal,
        @Valid @RequestBody ReplaceIdCardRequest request
    ) {
        return ResponseEntity.ok(studentService.replaceIdCard(id, principal.getUserId(), request));
    }

    @GetMapping("/{id}/id-card-history")
    @PreAuthorize("hasAnyRole('ADMIN','FACULTY')")
    public ResponseEntity<List<IdCardHistoryResponse>> idCardHistory(@PathVariable Long id) {
        return ResponseEntity.ok(studentService.getIdCardHistory(id));
    }

    @PostMapping("/import-csv")
    @PreAuthorize("hasRole('ADMIN')")
    public ResponseEntity<CsvImportResponse> importCsv(
        @AuthenticationPrincipal UserPrincipal principal,
        @Valid @RequestBody CsvImportRequest request
    ) {
        return ResponseEntity.ok(studentService.importCsv(
            principal.getInstitutionId(), principal.getUserId(), request.csvContent()
        ));
    }
}
