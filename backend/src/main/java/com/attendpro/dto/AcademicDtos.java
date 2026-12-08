package com.attendpro.dto;

import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;

public final class AcademicDtos {
    private AcademicDtos() {}

    public record ClassroomResponse(
        Long id,
        String name,
        int semester,
        String division,
        Long programId,
        String programCode,
        String programName,
        Long academicYearId,
        String academicYearName,
        Long crUserId,
        String crName,
        long studentCount,
        boolean active
    ) {}

    public record SubjectResponse(
        Long id,
        String code,
        String name,
        int semester,
        int credits,
        Long departmentId,
        String departmentCode,
        boolean active
    ) {}

    public record ClassSubjectResponse(
        Long id,
        Long classId,
        String className,
        String division,
        int semester,
        Long subjectId,
        String subjectCode,
        String subjectName,
        Long facultyId,
        String facultyName,
        String academicYearName
    ) {}

    public record FacultyResponse(
        Long id,
        Long userId,
        String fullName,
        String email,
        String employeeCode,
        String designation,
        Long departmentId,
        String departmentCode,
        boolean active
    ) {}

    public record CreateClassroomRequest(
        @NotBlank String name,
        @Min(1) int semester,
        @NotBlank String division,
        @NotNull Long programId,
        @NotNull Long academicYearId
    ) {}

    public record CreateSubjectRequest(
        @NotBlank String code,
        @NotBlank String name,
        @Min(1) int semester,
        @Min(1) int credits,
        @NotNull Long departmentId
    ) {}

    public record AssignFacultyRequest(
        @NotNull Long classId,
        @NotNull Long subjectId,
        @NotNull Long facultyId,
        @NotNull Long academicYearId
    ) {}

    public record AssignCrRequest(
        @NotNull Long crUserId
    ) {}
}
