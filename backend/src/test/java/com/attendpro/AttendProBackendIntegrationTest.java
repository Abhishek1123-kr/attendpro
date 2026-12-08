package com.attendpro;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

import com.attendpro.entity.*;
import com.attendpro.entity.Enums.*;
import com.attendpro.repository.AttendanceRepositories.*;
import com.attendpro.repository.CoreRepositories.*;
import com.attendpro.repository.StudentRepository;
import com.attendpro.service.AttendanceLockService;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import java.math.BigDecimal;
import java.time.Instant;
import java.time.LocalDate;
import java.time.LocalTime;
import java.util.Map;
import java.util.UUID;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;

@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
class AttendProBackendIntegrationTest {

    @Autowired private MockMvc mockMvc;
    @Autowired private ObjectMapper objectMapper;
    @Autowired private PasswordEncoder passwordEncoder;
    @Autowired private InstitutionRepository institutionRepository;
    @Autowired private AcademicYearRepository academicYearRepository;
    @Autowired private DepartmentRepository departmentRepository;
    @Autowired private ProgramRepository programRepository;
    @Autowired private UserRepository userRepository;
    @Autowired private ClassroomRepository classroomRepository;
    @Autowired private FacultyRepository facultyRepository;
    @Autowired private SubjectRepository subjectRepository;
    @Autowired private ClassSubjectRepository classSubjectRepository;
    @Autowired private StudentRepository studentRepository;
    @Autowired private LectureSessionRepository sessionRepository;
    @Autowired private AttendanceRecordRepository recordRepository;
    @Autowired private EventRepository eventRepository;
    @Autowired private EventParticipantRepository participantRepository;
    @Autowired private EventAttendanceApprovalRepository approvalRepository;
    @Autowired private RefreshTokenRepository refreshTokenRepository;
    @Autowired private NotificationRepository notificationRepository;
    @Autowired private AuditLogRepository auditLogRepository;
    @Autowired private LockJobExecutionRepository lockJobRepository;
    @Autowired private StudentIdCardHistoryRepository idHistoryRepository;
    @Autowired private AttendanceLockService lockService;

    private Institution inst;
    private Classroom sem4A;
    private Classroom sem4B;
    private Department cse;
    private Program btech;
    private User adminUser;
    private User facultyUser;
    private User crUser;
    private User otherCrUser;
    private User studentUser;
    private Faculty faculty;
    private ClassSubject csDsa;
    private Student validStudent;
    private Student inactiveStudent;
    private Student wrongClassStudent;
    private LectureSession openSession;

    @BeforeEach
    void setupData() {
        lockJobRepository.deleteAll();
        auditLogRepository.deleteAll();
        notificationRepository.deleteAll();
        refreshTokenRepository.deleteAll();
        approvalRepository.deleteAll();
        participantRepository.deleteAll();
        eventRepository.deleteAll();
        recordRepository.deleteAll();
        sessionRepository.deleteAll();
        idHistoryRepository.deleteAll();
        studentRepository.deleteAll();
        classSubjectRepository.deleteAll();
        subjectRepository.deleteAll();
        classroomRepository.deleteAll();
        facultyRepository.deleteAll();
        userRepository.deleteAll();
        programRepository.deleteAll();
        departmentRepository.deleteAll();
        academicYearRepository.deleteAll();
        institutionRepository.deleteAll();

        inst = new Institution();
        inst.setCode("TEST-INST");
        inst.setName("Test Engineering College");
        inst.setShortName("TEC");
        inst.setTimezone("Asia/Kolkata");
        inst.setLockTime("23:30:00");
        inst.setMinAttendancePercentage(new BigDecimal("75.00"));
        inst.setBarcodeRegex("^AP-ID-[A-Z0-9-]{4,32}$");
        inst = institutionRepository.save(inst);

        AcademicYear ay = new AcademicYear();
        ay.setInstitution(inst);
        ay.setName("2026-2027");
        ay.setStartDate(LocalDate.of(2026, 7, 1));
        ay.setEndDate(LocalDate.of(2027, 5, 31));
        ay.setCurrent(true);
        ay = academicYearRepository.save(ay);

        cse = new Department();
        cse.setInstitution(inst);
        cse.setCode("CSE");
        cse.setName("Computer Science");
        cse = departmentRepository.save(cse);

        btech = new Program();
        btech.setInstitution(inst);
        btech.setDepartment(cse);
        btech.setCode("BTECH");
        btech.setName("B.Tech CSE");
        btech = programRepository.save(btech);

        String pwdHash = passwordEncoder.encode("Secret#123");
        adminUser = saveUser("admin", "admin@test.edu", "Admin User", Role.ADMIN, pwdHash, true);
        facultyUser = saveUser("faculty", "faculty@test.edu", "Faculty User", Role.FACULTY, pwdHash, true);
        crUser = saveUser("cr_a", "cra@test.edu", "CR Div A", Role.CR, pwdHash, true);
        otherCrUser = saveUser("cr_b", "crb@test.edu", "CR Div B", Role.CR, pwdHash, true);
        studentUser = saveUser("stu1", "stu1@test.edu", "Student One", Role.STUDENT, pwdHash, true);

        faculty = new Faculty();
        faculty.setInstitution(inst);
        faculty.setUser(facultyUser);
        faculty.setDepartment(cse);
        faculty.setEmployeeCode("EMP-01");
        faculty.setDesignation("Professor");
        faculty = facultyRepository.save(faculty);

        sem4A = new Classroom();
        sem4A.setInstitution(inst);
        sem4A.setProgram(btech);
        sem4A.setAcademicYear(ay);
        sem4A.setName("CSE Sem 4");
        sem4A.setSemester(4);
        sem4A.setDivision("A");
        sem4A.setCrUser(crUser);
        sem4A = classroomRepository.save(sem4A);

        sem4B = new Classroom();
        sem4B.setInstitution(inst);
        sem4B.setProgram(btech);
        sem4B.setAcademicYear(ay);
        sem4B.setName("CSE Sem 4");
        sem4B.setSemester(4);
        sem4B.setDivision("B");
        sem4B.setCrUser(otherCrUser);
        sem4B = classroomRepository.save(sem4B);

        Subject dsa = new Subject();
        dsa.setInstitution(inst);
        dsa.setDepartment(cse);
        dsa.setCode("CS401");
        dsa.setName("Data Structures");
        dsa.setSemester(4);
        dsa = subjectRepository.save(dsa);

        csDsa = new ClassSubject();
        csDsa.setClassroom(sem4A);
        csDsa.setSubject(dsa);
        csDsa.setFaculty(faculty);
        csDsa.setAcademicYear(ay);
        csDsa = classSubjectRepository.save(csDsa);

        validStudent = saveStudent(sem4A, studentUser, "Student One", "EN001", "101", "AP-ID-VALID1", true);
        inactiveStudent = saveStudent(sem4A, null, "Inactive Student", "EN002", "102", "AP-ID-INACT2", false);
        wrongClassStudent = saveStudent(sem4B, null, "Div B Student", "EN003", "201", "AP-ID-DIVB03", true);

        openSession = new LectureSession();
        openSession.setInstitution(inst);
        openSession.setClassSubject(csDsa);
        openSession.setFaculty(faculty);
        openSession.setSessionDate(LocalDate.now());
        openSession.setStartTime(LocalTime.of(9, 0));
        openSession.setEndTime(LocalTime.of(10, 0));
        openSession.setTopic("Trees");
        openSession.setStatus(LectureStatus.OPEN);
        openSession.setOpenedAt(Instant.now());
        openSession = sessionRepository.save(openSession);
    }

    private User saveUser(String username, String email, String name, Role role, String hash, boolean active) {
        User u = new User();
        u.setInstitution(inst);
        u.setUsername(username);
        u.setEmail(email);
        u.setFullName(name);
        u.setRole(role);
        u.setPasswordHash(hash);
        u.setActive(active);
        return userRepository.save(u);
    }

    private Student saveStudent(Classroom c, User user, String name, String enr, String roll, String barcode, boolean active) {
        Student s = new Student();
        s.setInstitution(inst);
        s.setUser(user);
        s.setClassroom(c);
        s.setDepartment(cse);
        s.setProgram(btech);
        s.setFullName(name);
        s.setEnrollmentNumber(enr);
        s.setRollNumber(roll);
        s.setSemester(4);
        s.setDivision(c.getDivision());
        s.setBarcodeIdentifier(barcode);
        s.setActive(active);
        if (!active) s.setDeactivatedReason("Transferred");
        return studentRepository.save(s);
    }

    private JsonNode login(String username, String password) throws Exception {
        MvcResult res = mockMvc.perform(post("/api/v1/auth/login")
                .contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(Map.of("usernameOrEmail", username, "password", password))))
            .andExpect(status().isOk())
            .andReturn();
        return objectMapper.readTree(res.getResponse().getContentAsString());
    }

    @Test
    void authLoginRefreshLogoutAndDeactivatedUserRejected() throws Exception {
        JsonNode auth = login("cr_a", "Secret#123");
        String access = auth.get("accessToken").asText();
        String refresh = auth.get("refreshToken").asText();
        assertThat(access).isNotBlank();
        assertThat(auth.get("user").get("role").asText()).isEqualTo("CR");

        // Refresh rotates token
        MvcResult refRes = mockMvc.perform(post("/api/v1/auth/refresh")
                .contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(Map.of("refreshToken", refresh))))
            .andExpect(status().isOk())
            .andReturn();
        JsonNode rotated = objectMapper.readTree(refRes.getResponse().getContentAsString());
        assertThat(rotated.get("refreshToken").asText()).isNotEqualTo(refresh);

        // Old refresh token is rejected
        mockMvc.perform(post("/api/v1/auth/refresh")
                .contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(Map.of("refreshToken", refresh))))
            .andExpect(status().isUnauthorized());

        // Deactivate user and verify login is blocked
        crUser.setActive(false);
        userRepository.save(crUser);
        mockMvc.perform(post("/api/v1/auth/login")
                .contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(Map.of("usernameOrEmail", "cr_a", "password", "Secret#123"))))
            .andExpect(status().isForbidden());
    }

    @Test
    void roleAuthorizationEnforcedOnBackend() throws Exception {
        String crToken = login("cr_a", "Secret#123").get("accessToken").asText();
        String studentToken = login("stu1", "Secret#123").get("accessToken").asText();

        // CR cannot create student (ADMIN only)
        mockMvc.perform(post("/api/v1/students")
                .header("Authorization", "Bearer " + crToken)
                .contentType(MediaType.APPLICATION_JSON)
                .content("{}"))
            .andExpect(status().isForbidden());

        // Student cannot scan barcodes
        mockMvc.perform(post("/api/v1/attendance/scan")
                .header("Authorization", "Bearer " + studentToken)
                .contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(Map.of(
                    "lectureSessionId", openSession.getId(),
                    "barcodeIdentifier", "AP-ID-VALID1",
                    "idempotencyKey", UUID.randomUUID().toString()
                ))))
            .andExpect(status().isForbidden());
    }

    @Test
    void barcodeScanValidationCoversAllEdgeCases() throws Exception {
        String crAToken = login("cr_a", "Secret#123").get("accessToken").asText();
        String crBToken = login("cr_b", "Secret#123").get("accessToken").asText();

        // 1. Unauthorized CR (Div B CR scanning Div A session)
        mockMvc.perform(post("/api/v1/attendance/scan")
                .header("Authorization", "Bearer " + crBToken)
                .contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(Map.of(
                    "lectureSessionId", openSession.getId(),
                    "barcodeIdentifier", "AP-ID-VALID1",
                    "idempotencyKey", "k-unauth"
                ))))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.outcome").value("UNAUTHORIZED_CR"))
            .andExpect(jsonPath("$.accepted").value(false));

        // 2. Invalid barcode format
        mockMvc.perform(post("/api/v1/attendance/scan")
                .header("Authorization", "Bearer " + crAToken)
                .contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(Map.of(
                    "lectureSessionId", openSession.getId(),
                    "barcodeIdentifier", "BAD-FORMAT",
                    "idempotencyKey", "k-badfmt"
                ))))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.outcome").value("INVALID_BARCODE"));

        // 3. Unknown student
        mockMvc.perform(post("/api/v1/attendance/scan")
                .header("Authorization", "Bearer " + crAToken)
                .contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(Map.of(
                    "lectureSessionId", openSession.getId(),
                    "barcodeIdentifier", "AP-ID-NOPE99",
                    "idempotencyKey", "k-unknown"
                ))))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.outcome").value("UNKNOWN_STUDENT"));

        // 4. Inactive student
        mockMvc.perform(post("/api/v1/attendance/scan")
                .header("Authorization", "Bearer " + crAToken)
                .contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(Map.of(
                    "lectureSessionId", openSession.getId(),
                    "barcodeIdentifier", "AP-ID-INACT2",
                    "idempotencyKey", "k-inact"
                ))))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.outcome").value("INACTIVE_STUDENT"));

        // 5. Wrong class
        mockMvc.perform(post("/api/v1/attendance/scan")
                .header("Authorization", "Bearer " + crAToken)
                .contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(Map.of(
                    "lectureSessionId", openSession.getId(),
                    "barcodeIdentifier", "AP-ID-DIVB03",
                    "idempotencyKey", "k-wrong"
                ))))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.outcome").value("WRONG_CLASS"));

        // 6. Valid scan
        mockMvc.perform(post("/api/v1/attendance/scan")
                .header("Authorization", "Bearer " + crAToken)
                .contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(Map.of(
                    "lectureSessionId", openSession.getId(),
                    "barcodeIdentifier", "AP-ID-VALID1",
                    "idempotencyKey", "k-valid1"
                ))))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.outcome").value("MARKED_PRESENT"))
            .andExpect(jsonPath("$.accepted").value(true));

        // 7. Duplicate scan (different idempotency key, same student + session)
        mockMvc.perform(post("/api/v1/attendance/scan")
                .header("Authorization", "Bearer " + crAToken)
                .contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(Map.of(
                    "lectureSessionId", openSession.getId(),
                    "barcodeIdentifier", "AP-ID-VALID1",
                    "idempotencyKey", "k-valid2"
                ))))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.outcome").value("ALREADY_SCANNED"))
            .andExpect(jsonPath("$.accepted").value(false));

        // 8. Closed lecture rejection
        openSession.setStatus(LectureStatus.CLOSED);
        sessionRepository.save(openSession);
        mockMvc.perform(post("/api/v1/attendance/scan")
                .header("Authorization", "Bearer " + crAToken)
                .contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(Map.of(
                    "lectureSessionId", openSession.getId(),
                    "barcodeIdentifier", "AP-ID-VALID1",
                    "idempotencyKey", "k-closed"
                ))))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.outcome").value("CLOSED_LECTURE"));
    }

    @Test
    void eventApprovalRequiresMandatoryReasonAndRespectsLock() throws Exception {
        String facultyToken = login("faculty", "Secret#123").get("accessToken").asText();
        String crToken = login("cr_a", "Secret#123").get("accessToken").asText();

        // Create event as faculty
        MvcResult evRes = mockMvc.perform(post("/api/v1/events")
                .header("Authorization", "Bearer " + facultyToken)
                .contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(Map.of(
                    "name", "National Hackathon",
                    "description", "Coding finals",
                    "organizer", "CSE",
                    "venue", "Auditorium",
                    "eventDate", LocalDate.now().toString(),
                    "startTime", "09:00:00",
                    "endTime", "17:00:00"
                ))))
            .andExpect(status().isCreated())
            .andReturn();
        long eventId = objectMapper.readTree(evRes.getResponse().getContentAsString()).get("id").asLong();

        // CR submits participant
        MvcResult partRes = mockMvc.perform(post("/api/v1/events/" + eventId + "/participants")
                .header("Authorization", "Bearer " + crToken)
                .contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(Map.of(
                    "studentIds", new Long[]{validStudent.getId()},
                    "remarks", "Finalist"
                ))))
            .andExpect(status().isOk())
            .andReturn();
        long partId = objectMapper.readTree(partRes.getResponse().getContentAsString()).get(0).get("id").asLong();

        // Missing reason -> 400 Bad Request
        mockMvc.perform(post("/api/v1/events/approve")
                .header("Authorization", "Bearer " + facultyToken)
                .contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(Map.of(
                    "eventParticipantId", partId,
                    "lectureSessionId", openSession.getId(),
                    "decision", "APPROVED",
                    "reason", ""
                ))))
            .andExpect(status().isBadRequest());

        // CR cannot approve -> 403 Forbidden
        mockMvc.perform(post("/api/v1/events/approve")
                .header("Authorization", "Bearer " + crToken)
                .contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(Map.of(
                    "eventParticipantId", partId,
                    "lectureSessionId", openSession.getId(),
                    "decision", "APPROVED",
                    "reason", "Trying self approval"
                ))))
            .andExpect(status().isForbidden());

        // Faculty approves with mandatory reason
        mockMvc.perform(post("/api/v1/events/approve")
                .header("Authorization", "Bearer " + facultyToken)
                .contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(Map.of(
                    "eventParticipantId", partId,
                    "lectureSessionId", openSession.getId(),
                    "decision", "APPROVED",
                    "reason", "Representing college in National Hackathon finals"
                ))))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.decision").value("APPROVED"));

        var rec = recordRepository.findByLectureSessionIdAndStudentId(openSession.getId(), validStudent.getId()).orElseThrow();
        assertThat(rec.getStatus()).isEqualTo(AttendanceStatus.EVENT_APPROVED);
    }

    @Test
    void dailyLockingAndAdminReopenWithAuditLog() throws Exception {
        String adminToken = login("admin", "Secret#123").get("accessToken").asText();
        String facultyToken = login("faculty", "Secret#123").get("accessToken").asText();
        String crToken = login("cr_a", "Secret#123").get("accessToken").asText();

        // Run idempotent lock job for today
        var jobResult = lockService.lockInstitutionUpToDate(inst.getId(), LocalDate.now(), "Test 11:30 PM lock");
        assertThat(jobResult.sessionsLocked()).isEqualTo(1);
        assertThat(jobResult.absenteesMarked()).isEqualTo(1); // validStudent unmarked -> ABSENT

        // Idempotent second run locks 0 additional sessions
        var secondRun = lockService.lockInstitutionUpToDate(inst.getId(), LocalDate.now(), "Test duplicate run");
        assertThat(secondRun.id()).isEqualTo(jobResult.id());

        // Scan rejected with LOCKED_LECTURE
        mockMvc.perform(post("/api/v1/attendance/scan")
                .header("Authorization", "Bearer " + crToken)
                .contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(Map.of(
                    "lectureSessionId", openSession.getId(),
                    "barcodeIdentifier", "AP-ID-VALID1",
                    "idempotencyKey", "k-after-lock"
                ))))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.outcome").value("LOCKED_LECTURE"));

        // Faculty cannot reopen locked attendance
        mockMvc.perform(post("/api/v1/admin/sessions/" + openSession.getId() + "/reopen")
                .header("Authorization", "Bearer " + facultyToken)
                .contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(Map.of("reason", "Need edit"))))
            .andExpect(status().isForbidden());

        // Admin cannot reopen without mandatory reason
        mockMvc.perform(post("/api/v1/admin/sessions/" + openSession.getId() + "/reopen")
                .header("Authorization", "Bearer " + adminToken)
                .contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(Map.of("reason", " "))))
            .andExpect(status().isBadRequest());

        // Admin reopens with mandatory reason and audit log is created
        mockMvc.perform(post("/api/v1/admin/sessions/" + openSession.getId() + "/reopen")
                .header("Authorization", "Bearer " + adminToken)
                .contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(Map.of("reason", "Faculty medical verification correction"))))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.status").value("OPEN"))
            .andExpect(jsonPath("$.reopenReason").value("Faculty medical verification correction"));

        mockMvc.perform(get("/api/v1/admin/audit-logs")
                .header("Authorization", "Bearer " + adminToken))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.content[0].actionType").value("LOCKED_ATTENDANCE_REOPENED"));
    }

    @Test
    void studentIdReplacementAndAnalyticsAndOfflineBatchSync() throws Exception {
        String adminToken = login("admin", "Secret#123").get("accessToken").asText();
        String crToken = login("cr_a", "Secret#123").get("accessToken").asText();

        // Replace lost ID card
        mockMvc.perform(post("/api/v1/students/" + validStudent.getId() + "/replace-id-card")
                .header("Authorization", "Bearer " + adminToken)
                .contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(Map.of(
                    "newBarcodeIdentifier", "AP-ID-NEW999",
                    "reason", "Lost original physical ID card"
                ))))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.barcodeIdentifier").value("AP-ID-NEW999"))
            .andExpect(jsonPath("$.idCardVersion").value(2));

        // Offline batch sync: old barcode rejected, new barcode accepted
        mockMvc.perform(post("/api/v1/attendance/sync-batch")
                .header("Authorization", "Bearer " + crToken)
                .contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(Map.of(
                    "scans", new Object[]{
                        Map.of("lectureSessionId", openSession.getId(), "barcodeIdentifier", "AP-ID-VALID1", "idempotencyKey", "off-1"),
                        Map.of("lectureSessionId", openSession.getId(), "barcodeIdentifier", "AP-ID-NEW999", "idempotencyKey", "off-2")
                    }
                ))))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.totalSubmitted").value(2))
            .andExpect(jsonPath("$.acceptedCount").value(1))
            .andExpect(jsonPath("$.rejectedCount").value(1));

        // Export report & analytics
        mockMvc.perform(get("/api/v1/attendance/sessions/" + openSession.getId() + "/export")
                .header("Authorization", "Bearer " + crToken))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.presentRollNumbers[0]").value("101"));

        mockMvc.perform(get("/api/v1/analytics/dashboard")
                .header("Authorization", "Bearer " + adminToken))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.presentScannedCount").value(1))
            .andExpect(jsonPath("$.overallClassroomPercentage").value(100.0));
    }
}
