package com.attendpro.service;

import com.attendpro.dto.AcademicDtos.*;
import com.attendpro.entity.*;
import com.attendpro.entity.Enums.Role;
import com.attendpro.exception.ApiException;
import com.attendpro.repository.CoreRepositories.*;
import com.attendpro.repository.StudentRepository;
import java.util.List;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class AcademicService {

    private final InstitutionRepository institutionRepository;
    private final ClassroomRepository classroomRepository;
    private final SubjectRepository subjectRepository;
    private final ClassSubjectRepository classSubjectRepository;
    private final FacultyRepository facultyRepository;
    private final ProgramRepository programRepository;
    private final DepartmentRepository departmentRepository;
    private final AcademicYearRepository academicYearRepository;
    private final UserRepository userRepository;
    private final StudentRepository studentRepository;
    private final AuditLogService auditLogService;

    public AcademicService(
        InstitutionRepository institutionRepository,
        ClassroomRepository classroomRepository,
        SubjectRepository subjectRepository,
        ClassSubjectRepository classSubjectRepository,
        FacultyRepository facultyRepository,
        ProgramRepository programRepository,
        DepartmentRepository departmentRepository,
        AcademicYearRepository academicYearRepository,
        UserRepository userRepository,
        StudentRepository studentRepository,
        AuditLogService auditLogService
    ) {
        this.institutionRepository = institutionRepository;
        this.classroomRepository = classroomRepository;
        this.subjectRepository = subjectRepository;
        this.classSubjectRepository = classSubjectRepository;
        this.facultyRepository = facultyRepository;
        this.programRepository = programRepository;
        this.departmentRepository = departmentRepository;
        this.academicYearRepository = academicYearRepository;
        this.userRepository = userRepository;
        this.studentRepository = studentRepository;
        this.auditLogService = auditLogService;
    }

    @Transactional(readOnly = true)
    public List<ClassroomResponse> getClasses(Long institutionId) {
        return classroomRepository.findByInstitutionIdAndActiveTrueOrderBySemesterAscDivisionAsc(institutionId).stream()
            .map(this::toClassroomResponse)
            .toList();
    }

    @Transactional(readOnly = true)
    public List<SubjectResponse> getSubjects(Long institutionId) {
        return subjectRepository.findByInstitutionIdAndActiveTrueOrderBySemesterAscCodeAsc(institutionId).stream()
            .map(s -> new SubjectResponse(
                s.getId(), s.getCode(), s.getName(), s.getSemester(), s.getCredits(),
                s.getDepartment().getId(), s.getDepartment().getCode(), s.isActive()
            ))
            .toList();
    }

    @Transactional(readOnly = true)
    public List<FacultyResponse> getFaculty(Long institutionId) {
        return facultyRepository.findByInstitutionIdAndActiveTrue(institutionId).stream()
            .map(f -> new FacultyResponse(
                f.getId(), f.getUser().getId(), f.getUser().getFullName(), f.getUser().getEmail(),
                f.getEmployeeCode(), f.getDesignation(), f.getDepartment().getId(), f.getDepartment().getCode(), f.isActive()
            ))
            .toList();
    }

    @Transactional(readOnly = true)
    public List<ClassSubjectResponse> getClassSubjects(Long institutionId, Long classId, Long facultyUserId) {
        List<ClassSubject> list;
        if (classId != null) {
            list = classSubjectRepository.findByClassroomIdAndActiveTrue(classId);
        } else if (facultyUserId != null) {
            Faculty f = facultyRepository.findByUserId(facultyUserId)
                .orElseThrow(() -> ApiException.notFound("FACULTY_NOT_FOUND", "Faculty profile not found"));
            list = classSubjectRepository.findByFacultyIdAndActiveTrue(f.getId());
        } else {
            list = classroomRepository.findByInstitutionIdAndActiveTrueOrderBySemesterAscDivisionAsc(institutionId)
                .stream()
                .flatMap(c -> classSubjectRepository.findByClassroomIdAndActiveTrue(c.getId()).stream())
                .toList();
        }
        return list.stream().map(this::toClassSubjectResponse).toList();
    }

    @Transactional
    public ClassroomResponse createClassroom(Long institutionId, CreateClassroomRequest req) {
        Institution inst = institutionRepository.findById(institutionId)
            .orElseThrow(() -> ApiException.notFound("INSTITUTION_NOT_FOUND", "Institution not found"));
        Program program = programRepository.findById(req.programId())
            .orElseThrow(() -> ApiException.notFound("PROGRAM_NOT_FOUND", "Program not found"));
        AcademicYear ay = academicYearRepository.findById(req.academicYearId())
            .orElseThrow(() -> ApiException.notFound("ACADEMIC_YEAR_NOT_FOUND", "Academic year not found"));

        Classroom c = new Classroom();
        c.setInstitution(inst);
        c.setProgram(program);
        c.setAcademicYear(ay);
        c.setName(req.name().trim());
        c.setSemester(req.semester());
        c.setDivision(req.division().trim());
        c.setActive(true);
        return toClassroomResponse(classroomRepository.save(c));
    }

    @Transactional
    public SubjectResponse createSubject(Long institutionId, CreateSubjectRequest req) {
        Institution inst = institutionRepository.findById(institutionId)
            .orElseThrow(() -> ApiException.notFound("INSTITUTION_NOT_FOUND", "Institution not found"));
        Department dept = departmentRepository.findById(req.departmentId())
            .orElseThrow(() -> ApiException.notFound("DEPARTMENT_NOT_FOUND", "Department not found"));
        if (subjectRepository.findByInstitutionIdAndCode(institutionId, req.code().trim()).isPresent()) {
            throw ApiException.conflict("DUPLICATE_SUBJECT", "Subject code already exists");
        }
        Subject s = new Subject();
        s.setInstitution(inst);
        s.setDepartment(dept);
        s.setCode(req.code().trim().toUpperCase());
        s.setName(req.name().trim());
        s.setSemester(req.semester());
        s.setCredits(req.credits());
        s.setActive(true);
        Subject saved = subjectRepository.save(s);
        return new SubjectResponse(
            saved.getId(), saved.getCode(), saved.getName(), saved.getSemester(), saved.getCredits(),
            dept.getId(), dept.getCode(), saved.isActive()
        );
    }

    @Transactional
    public ClassSubjectResponse assignFaculty(AssignFacultyRequest req) {
        Classroom c = classroomRepository.findById(req.classId())
            .orElseThrow(() -> ApiException.notFound("CLASS_NOT_FOUND", "Classroom not found"));
        Subject s = subjectRepository.findById(req.subjectId())
            .orElseThrow(() -> ApiException.notFound("SUBJECT_NOT_FOUND", "Subject not found"));
        Faculty f = facultyRepository.findById(req.facultyId())
            .orElseThrow(() -> ApiException.notFound("FACULTY_NOT_FOUND", "Faculty not found"));
        AcademicYear ay = academicYearRepository.findById(req.academicYearId())
            .orElseThrow(() -> ApiException.notFound("ACADEMIC_YEAR_NOT_FOUND", "Academic year not found"));

        ClassSubject cs = classSubjectRepository
            .findByClassroomIdAndSubjectIdAndAcademicYearId(c.getId(), s.getId(), ay.getId())
            .orElseGet(ClassSubject::new);
        cs.setClassroom(c);
        cs.setSubject(s);
        cs.setFaculty(f);
        cs.setAcademicYear(ay);
        cs.setActive(true);
        return toClassSubjectResponse(classSubjectRepository.save(cs));
    }

    @Transactional
    public ClassroomResponse assignCr(Long classId, Long actorUserId, AssignCrRequest req) {
        Classroom c = classroomRepository.findById(classId)
            .orElseThrow(() -> ApiException.notFound("CLASS_NOT_FOUND", "Classroom not found"));
        User crUser = userRepository.findById(req.crUserId())
            .orElseThrow(() -> ApiException.notFound("USER_NOT_FOUND", "CR user not found"));
        if (!crUser.isActive()) {
            throw ApiException.badRequest("INACTIVE_USER", "Cannot assign inactive user as CR");
        }
        if (crUser.getRole() != Role.CR) {
            throw ApiException.badRequest("INVALID_ROLE", "Selected user must have CR role");
        }
        User actor = userRepository.findById(actorUserId).orElse(null);
        String prev = c.getCrUser() != null ? c.getCrUser().getUsername() : "NONE";
        c.setCrUser(crUser);
        Classroom saved = classroomRepository.save(c);
        auditLogService.record(c.getInstitution(), actor, actor != null ? actor.getRole().name() : "ADMIN",
            "CR_ASSIGNED", "CLASS", c.getId(), "CR assigned to class", prev, crUser.getUsername(), null);
        return toClassroomResponse(saved);
    }

    private ClassroomResponse toClassroomResponse(Classroom c) {
        long count = studentRepository.findByClassroomIdAndActiveTrueOrderByRollNumberAsc(c.getId()).size();
        return new ClassroomResponse(
            c.getId(),
            c.getName(),
            c.getSemester(),
            c.getDivision(),
            c.getProgram().getId(),
            c.getProgram().getCode(),
            c.getProgram().getName(),
            c.getAcademicYear().getId(),
            c.getAcademicYear().getName(),
            c.getCrUser() != null ? c.getCrUser().getId() : null,
            c.getCrUser() != null ? c.getCrUser().getFullName() : null,
            count,
            c.isActive()
        );
    }

    private ClassSubjectResponse toClassSubjectResponse(ClassSubject cs) {
        return new ClassSubjectResponse(
            cs.getId(),
            cs.getClassroom().getId(),
            cs.getClassroom().getName(),
            cs.getClassroom().getDivision(),
            cs.getClassroom().getSemester(),
            cs.getSubject().getId(),
            cs.getSubject().getCode(),
            cs.getSubject().getName(),
            cs.getFaculty().getId(),
            cs.getFaculty().getUser().getFullName(),
            cs.getAcademicYear().getName()
        );
    }
}
