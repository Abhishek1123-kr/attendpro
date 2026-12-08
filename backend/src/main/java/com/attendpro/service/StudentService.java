package com.attendpro.service;

import com.attendpro.dto.StudentDtos.*;
import com.attendpro.entity.*;
import com.attendpro.entity.Enums.Role;
import com.attendpro.exception.ApiException;
import com.attendpro.repository.AttendanceRepositories.StudentIdCardHistoryRepository;
import com.attendpro.repository.CoreRepositories.*;
import com.attendpro.repository.StudentRepository;
import java.security.SecureRandom;
import java.time.Instant;
import java.util.ArrayList;
import java.util.List;
import java.util.regex.Pattern;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class StudentService {

    private static final String TOKEN_ALPHABET = "ABCDEFGHJKLMNPQRSTUVWXYZ23456789";
    private final SecureRandom random = new SecureRandom();

    private final StudentRepository studentRepository;
    private final StudentIdCardHistoryRepository idCardHistoryRepository;
    private final InstitutionRepository institutionRepository;
    private final ClassroomRepository classroomRepository;
    private final DepartmentRepository departmentRepository;
    private final ProgramRepository programRepository;
    private final UserRepository userRepository;
    private final PasswordEncoder passwordEncoder;
    private final AuditLogService auditLogService;

    public StudentService(
        StudentRepository studentRepository,
        StudentIdCardHistoryRepository idCardHistoryRepository,
        InstitutionRepository institutionRepository,
        ClassroomRepository classroomRepository,
        DepartmentRepository departmentRepository,
        ProgramRepository programRepository,
        UserRepository userRepository,
        PasswordEncoder passwordEncoder,
        AuditLogService auditLogService
    ) {
        this.studentRepository = studentRepository;
        this.idCardHistoryRepository = idCardHistoryRepository;
        this.institutionRepository = institutionRepository;
        this.classroomRepository = classroomRepository;
        this.departmentRepository = departmentRepository;
        this.programRepository = programRepository;
        this.userRepository = userRepository;
        this.passwordEncoder = passwordEncoder;
        this.auditLogService = auditLogService;
    }

    @Transactional
    public StudentResponse createStudent(Long institutionId, Long actorUserId, CreateStudentRequest req) {
        Institution inst = institutionRepository.findById(institutionId)
            .orElseThrow(() -> ApiException.notFound("INSTITUTION_NOT_FOUND", "Institution not found"));
        User actor = userRepository.findById(actorUserId).orElse(null);

        if (studentRepository.existsByEnrollmentNumberIgnoreCase(req.enrollmentNumber().trim())) {
            throw ApiException.conflict("DUPLICATE_ENROLLMENT", "Enrollment number already exists: " + req.enrollmentNumber());
        }
        if (studentRepository.existsByClassroomIdAndRollNumberIgnoreCase(req.classId(), req.rollNumber().trim())) {
            throw ApiException.conflict("DUPLICATE_ROLL_NUMBER", "Roll number already assigned in this class: " + req.rollNumber());
        }

        Classroom classroom = classroomRepository.findById(req.classId())
            .orElseThrow(() -> ApiException.notFound("CLASS_NOT_FOUND", "Classroom not found"));
        Department dept = departmentRepository.findById(req.departmentId())
            .orElseThrow(() -> ApiException.notFound("DEPARTMENT_NOT_FOUND", "Department not found"));
        Program program = programRepository.findById(req.programId())
            .orElseThrow(() -> ApiException.notFound("PROGRAM_NOT_FOUND", "Program not found"));

        String barcode = (req.barcodeIdentifier() == null || req.barcodeIdentifier().isBlank())
            ? generateOpaqueBarcode()
            : req.barcodeIdentifier().trim();

        validateBarcodePattern(inst, barcode);
        if (studentRepository.existsByBarcodeIdentifier(barcode)) {
            throw ApiException.conflict("DUPLICATE_BARCODE", "Barcode identifier is already assigned to another student");
        }

        User studentUser = null;
        if (req.createUserAccount()) {
            String email = (req.email() != null && !req.email().isBlank())
                ? req.email().trim()
                : req.enrollmentNumber().trim().toLowerCase() + "@student.attendpro.edu";
            String username = req.enrollmentNumber().trim().toLowerCase();
            if (userRepository.findByUsernameIgnoreCaseOrEmailIgnoreCase(username, email).isPresent()) {
                throw ApiException.conflict("USER_EXISTS", "Student user account already exists");
            }
            String rawPwd = (req.initialPassword() != null && !req.initialPassword().isBlank())
                ? req.initialPassword()
                : req.enrollmentNumber().trim();
            studentUser = new User();
            studentUser.setInstitution(inst);
            studentUser.setUsername(username);
            studentUser.setEmail(email);
            studentUser.setFullName(req.fullName().trim());
            studentUser.setRole(Role.STUDENT);
            studentUser.setPasswordHash(passwordEncoder.encode(rawPwd));
            studentUser.setActive(true);
            studentUser = userRepository.save(studentUser);
        }

        Student student = new Student();
        student.setInstitution(inst);
        student.setUser(studentUser);
        student.setClassroom(classroom);
        student.setDepartment(dept);
        student.setProgram(program);
        student.setEnrollmentNumber(req.enrollmentNumber().trim());
        student.setRollNumber(req.rollNumber().trim());
        student.setFullName(req.fullName().trim());
        student.setSemester(req.semester());
        student.setDivision(req.division().trim());
        student.setPhotoUrl(req.photoUrl());
        student.setBarcodeIdentifier(barcode);
        student.setIdCardVersion(1);
        student.setActive(true);

        Student saved = studentRepository.save(student);
        auditLogService.record(inst, actor, actor != null ? actor.getRole().name() : "SYSTEM",
            "STUDENT_CREATED", "STUDENT", saved.getId(), "Student registered",
            null, "enrollment=" + saved.getEnrollmentNumber() + ",barcode=" + saved.getBarcodeIdentifier(), null);
        return toResponse(saved);
    }

    @Transactional(readOnly = true)
    public StudentResponse getStudent(Long studentId) {
        Student student = studentRepository.findById(studentId)
            .orElseThrow(() -> ApiException.notFound("STUDENT_NOT_FOUND", "Student not found"));
        return toResponse(student);
    }

    @Transactional(readOnly = true)
    public Page<StudentResponse> searchStudents(Long institutionId, Long classId, boolean activeOnly, String query, int page, int size) {
        return studentRepository
            .searchStudents(institutionId, classId, activeOnly, query == null ? "" : query.trim(), PageRequest.of(page, size))
            .map(this::toResponse);
    }

    @Transactional
    public StudentResponse updateStudent(Long studentId, Long actorUserId, UpdateStudentRequest req) {
        Student student = studentRepository.findById(studentId)
            .orElseThrow(() -> ApiException.notFound("STUDENT_NOT_FOUND", "Student not found"));
        User actor = userRepository.findById(actorUserId).orElse(null);

        if (!student.getRollNumber().equalsIgnoreCase(req.rollNumber().trim())
            || !student.getClassroom().getId().equals(req.classId())) {
            if (studentRepository.existsByClassroomIdAndRollNumberIgnoreCase(req.classId(), req.rollNumber().trim())) {
                throw ApiException.conflict("DUPLICATE_ROLL_NUMBER", "Roll number already exists in target class");
            }
        }

        Classroom classroom = classroomRepository.findById(req.classId())
            .orElseThrow(() -> ApiException.notFound("CLASS_NOT_FOUND", "Classroom not found"));
        Department dept = departmentRepository.findById(req.departmentId())
            .orElseThrow(() -> ApiException.notFound("DEPARTMENT_NOT_FOUND", "Department not found"));
        Program program = programRepository.findById(req.programId())
            .orElseThrow(() -> ApiException.notFound("PROGRAM_NOT_FOUND", "Program not found"));

        String prev = "name=" + student.getFullName() + ",active=" + student.isActive() + ",roll=" + student.getRollNumber();
        student.setFullName(req.fullName().trim());
        student.setRollNumber(req.rollNumber().trim());
        student.setClassroom(classroom);
        student.setDepartment(dept);
        student.setProgram(program);
        student.setSemester(req.semester());
        student.setDivision(req.division().trim());
        student.setPhotoUrl(req.photoUrl());

        if (req.active() != null) {
            student.setActive(req.active());
            student.setDeactivatedReason(req.active() ? null : req.deactivatedReason());
            if (student.getUser() != null) {
                student.getUser().setActive(req.active());
                userRepository.save(student.getUser());
            }
        }

        Student saved = studentRepository.save(student);
        String next = "name=" + saved.getFullName() + ",active=" + saved.isActive() + ",roll=" + saved.getRollNumber();
        auditLogService.record(student.getInstitution(), actor, actor != null ? actor.getRole().name() : "ADMIN",
            "STUDENT_UPDATED", "STUDENT", saved.getId(), req.deactivatedReason(), prev, next, null);
        return toResponse(saved);
    }

    @Transactional
    public StudentResponse replaceIdCard(Long studentId, Long actorUserId, ReplaceIdCardRequest req) {
        Student student = studentRepository.findById(studentId)
            .orElseThrow(() -> ApiException.notFound("STUDENT_NOT_FOUND", "Student not found"));
        User actor = userRepository.findById(actorUserId)
            .orElseThrow(() -> ApiException.notFound("USER_NOT_FOUND", "Actor not found"));

        String newBarcode = (req.newBarcodeIdentifier() == null || req.newBarcodeIdentifier().isBlank())
            ? generateOpaqueBarcode()
            : req.newBarcodeIdentifier().trim();

        validateBarcodePattern(student.getInstitution(), newBarcode);
        if (studentRepository.existsByBarcodeIdentifier(newBarcode)) {
            throw ApiException.conflict("DUPLICATE_BARCODE", "Replacement barcode already assigned");
        }

        String oldBarcode = student.getBarcodeIdentifier();
        int newVersion = student.getIdCardVersion() + 1;

        StudentIdCardHistory history = new StudentIdCardHistory();
        history.setStudent(student);
        history.setOldBarcodeIdentifier(oldBarcode);
        history.setNewBarcodeIdentifier(newBarcode);
        history.setCardVersion(newVersion);
        history.setReason(req.reason().trim());
        history.setReplacedByUser(actor);
        history.setReplacedAt(Instant.now());
        idCardHistoryRepository.save(history);

        student.setBarcodeIdentifier(newBarcode);
        student.setIdCardVersion(newVersion);
        Student saved = studentRepository.save(student);

        auditLogService.record(student.getInstitution(), actor, actor.getRole().name(),
            "ID_CARD_REPLACED", "STUDENT", saved.getId(), req.reason().trim(),
            oldBarcode, newBarcode + " (v" + newVersion + ")", null);

        return toResponse(saved);
    }

    @Transactional(readOnly = true)
    public List<IdCardHistoryResponse> getIdCardHistory(Long studentId) {
        return idCardHistoryRepository.findByStudentIdOrderByReplacedAtDesc(studentId).stream()
            .map(h -> new IdCardHistoryResponse(
                h.getId(),
                h.getOldBarcodeIdentifier(),
                h.getNewBarcodeIdentifier(),
                h.getCardVersion(),
                h.getReason(),
                h.getReplacedByUser().getFullName(),
                h.getReplacedAt()
            ))
            .toList();
    }

    /**
     * CSV Format (header optional):
     * fullName,enrollmentNumber,rollNumber,classId,departmentId,programId,semester,division,barcodeIdentifier(optional)
     */
    @Transactional
    public CsvImportResponse importCsv(Long institutionId, Long actorUserId, String csvContent) {
        String[] lines = csvContent.split("\\r?\\n");
        int totalRows = 0;
        int imported = 0;
        int skipped = 0;
        List<String> errors = new ArrayList<>();

        for (int i = 0; i < lines.length; i++) {
            String line = lines[i].trim();
            if (line.isEmpty()) continue;
            if (i == 0 && line.toLowerCase().contains("enrollment")) continue;
            totalRows++;
            String[] cols = line.split(",");
            if (cols.length < 8) {
                skipped++;
                errors.add("Row " + (i + 1) + ": expected at least 8 CSV columns");
                continue;
            }
            try {
                String fullName = cols[0].trim();
                String enrollment = cols[1].trim();
                String roll = cols[2].trim();
                Long classId = Long.parseLong(cols[3].trim());
                Long deptId = Long.parseLong(cols[4].trim());
                Long progId = Long.parseLong(cols[5].trim());
                int semester = Integer.parseInt(cols[6].trim());
                String division = cols[7].trim();
                String barcode = cols.length >= 9 ? cols[8].trim() : null;

                createStudent(institutionId, actorUserId, new CreateStudentRequest(
                    fullName, enrollment, roll, classId, deptId, progId, semester, division,
                    null, barcode, false, null, null
                ));
                imported++;
            } catch (Exception ex) {
                skipped++;
                errors.add("Row " + (i + 1) + ": " + ex.getMessage());
            }
        }
        return new CsvImportResponse(totalRows, imported, skipped, errors);
    }

    public boolean matchesBarcodeFormat(Institution institution, String barcode) {
        if (barcode == null || barcode.isBlank()) return false;
        String regex = institution.getBarcodeRegex();
        if (regex == null || regex.isBlank()) return true;
        return Pattern.compile(regex).matcher(barcode.trim()).matches();
    }

    private void validateBarcodePattern(Institution institution, String barcode) {
        if (!matchesBarcodeFormat(institution, barcode)) {
            throw ApiException.badRequest("INVALID_BARCODE_FORMAT",
                "Barcode '" + barcode + "' does not match configured pattern: " + institution.getBarcodeRegex());
        }
    }

    private String generateOpaqueBarcode() {
        StringBuilder sb = new StringBuilder("AP-ID-");
        for (int i = 0; i < 8; i++) {
            sb.append(TOKEN_ALPHABET.charAt(random.nextInt(TOKEN_ALPHABET.length())));
        }
        return sb.toString();
    }

    public StudentResponse toResponse(Student s) {
        return new StudentResponse(
            s.getId(),
            s.getUser() != null ? s.getUser().getId() : null,
            s.getFullName(),
            s.getEnrollmentNumber(),
            s.getRollNumber(),
            s.getClassroom().getId(),
            s.getClassroom().getName(),
            s.getDepartment().getId(),
            s.getDepartment().getCode(),
            s.getProgram().getId(),
            s.getProgram().getCode(),
            s.getSemester(),
            s.getDivision(),
            s.getPhotoUrl(),
            s.getBarcodeIdentifier(),
            s.getIdCardVersion(),
            s.isActive(),
            s.getDeactivatedReason(),
            s.getCreatedAt()
        );
    }
}
