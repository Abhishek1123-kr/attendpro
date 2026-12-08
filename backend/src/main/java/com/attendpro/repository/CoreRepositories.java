package com.attendpro.repository;

import com.attendpro.entity.*;
import com.attendpro.entity.Enums.Role;
import java.util.List;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;

public interface CoreRepositories {
    interface InstitutionRepository extends JpaRepository<Institution, Long> {
        Optional<Institution> findByCode(String code);
        List<Institution> findByActiveTrue();
    }

    interface AcademicYearRepository extends JpaRepository<AcademicYear, Long> {
        Optional<AcademicYear> findByInstitutionIdAndName(Long institutionId, String name);
        List<AcademicYear> findByInstitutionIdOrderByStartDateDesc(Long institutionId);
    }

    interface DepartmentRepository extends JpaRepository<Department, Long> {
        Optional<Department> findByInstitutionIdAndCode(Long institutionId, String code);
        List<Department> findByInstitutionIdAndActiveTrue(Long institutionId);
    }

    interface ProgramRepository extends JpaRepository<Program, Long> {
        Optional<Program> findByInstitutionIdAndCode(Long institutionId, String code);
        List<Program> findByInstitutionIdAndActiveTrue(Long institutionId);
    }

    interface UserRepository extends JpaRepository<User, Long> {
        Optional<User> findByUsernameIgnoreCase(String username);
        Optional<User> findByEmailIgnoreCase(String email);
        Optional<User> findByUsernameIgnoreCaseOrEmailIgnoreCase(String username, String email);
        List<User> findByInstitutionIdOrderByCreatedAtDesc(Long institutionId);
        List<User> findByInstitutionIdAndRoleAndActiveTrue(Long institutionId, Role role);
    }

    interface ClassroomRepository extends JpaRepository<Classroom, Long> {
        List<Classroom> findByInstitutionIdAndActiveTrueOrderBySemesterAscDivisionAsc(Long institutionId);
        List<Classroom> findByCrUserIdAndActiveTrue(Long crUserId);
    }

    interface FacultyRepository extends JpaRepository<Faculty, Long> {
        Optional<Faculty> findByUserId(Long userId);
        Optional<Faculty> findByEmployeeCode(String employeeCode);
        List<Faculty> findByInstitutionIdAndActiveTrue(Long institutionId);
    }

    interface SubjectRepository extends JpaRepository<Subject, Long> {
        Optional<Subject> findByInstitutionIdAndCode(Long institutionId, String code);
        List<Subject> findByInstitutionIdAndActiveTrueOrderBySemesterAscCodeAsc(Long institutionId);
    }

    interface ClassSubjectRepository extends JpaRepository<ClassSubject, Long> {
        List<ClassSubject> findByClassroomIdAndActiveTrue(Long classroomId);
        List<ClassSubject> findByFacultyIdAndActiveTrue(Long facultyId);
        Optional<ClassSubject> findByClassroomIdAndSubjectIdAndAcademicYearId(Long classroomId, Long subjectId, Long academicYearId);
    }
}
