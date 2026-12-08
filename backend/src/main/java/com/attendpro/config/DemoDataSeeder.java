package com.attendpro.config;

import com.attendpro.entity.*;
import com.attendpro.entity.Enums.*;
import com.attendpro.repository.AttendanceRepositories.*;
import com.attendpro.repository.CoreRepositories.*;
import com.attendpro.repository.StudentRepository;
import java.math.BigDecimal;
import java.time.Instant;
import java.time.LocalDate;
import java.time.LocalTime;
import java.util.List;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.boot.CommandLineRunner;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

/**
 * Development-only demo dataset seeder.
 * Disabled in production via attendpro.demo.enabled=false.
 */
@Component
@ConditionalOnProperty(prefix = "attendpro.demo", name = "enabled", havingValue = "true")
public class DemoDataSeeder implements CommandLineRunner {

    private static final Logger log = LoggerFactory.getLogger(DemoDataSeeder.class);

    private final AppProperties properties;
    private final PasswordEncoder passwordEncoder;
    private final InstitutionRepository institutionRepository;
    private final AcademicYearRepository academicYearRepository;
    private final DepartmentRepository departmentRepository;
    private final ProgramRepository programRepository;
    private final UserRepository userRepository;
    private final ClassroomRepository classroomRepository;
    private final FacultyRepository facultyRepository;
    private final SubjectRepository subjectRepository;
    private final ClassSubjectRepository classSubjectRepository;
    private final StudentRepository studentRepository;
    private final LectureSessionRepository sessionRepository;
    private final EventRepository eventRepository;
    private final EventParticipantRepository participantRepository;
    private final NotificationRepository notificationRepository;

    public DemoDataSeeder(
        AppProperties properties,
        PasswordEncoder passwordEncoder,
        InstitutionRepository institutionRepository,
        AcademicYearRepository academicYearRepository,
        DepartmentRepository departmentRepository,
        ProgramRepository programRepository,
        UserRepository userRepository,
        ClassroomRepository classroomRepository,
        FacultyRepository facultyRepository,
        SubjectRepository subjectRepository,
        ClassSubjectRepository classSubjectRepository,
        StudentRepository studentRepository,
        LectureSessionRepository sessionRepository,
        EventRepository eventRepository,
        EventParticipantRepository participantRepository,
        NotificationRepository notificationRepository
    ) {
        this.properties = properties;
        this.passwordEncoder = passwordEncoder;
        this.institutionRepository = institutionRepository;
        this.academicYearRepository = academicYearRepository;
        this.departmentRepository = departmentRepository;
        this.programRepository = programRepository;
        this.userRepository = userRepository;
        this.classroomRepository = classroomRepository;
        this.facultyRepository = facultyRepository;
        this.subjectRepository = subjectRepository;
        this.classSubjectRepository = classSubjectRepository;
        this.studentRepository = studentRepository;
        this.sessionRepository = sessionRepository;
        this.eventRepository = eventRepository;
        this.participantRepository = participantRepository;
        this.notificationRepository = notificationRepository;
    }

    @Override
    @Transactional
    public void run(String... args) {
        if (institutionRepository.findByCode("DEMO-INST").isPresent()) {
            return;
        }

        String demoPassHash = passwordEncoder.encode(properties.demo().defaultPassword());

        Institution inst = new Institution();
        inst.setCode("DEMO-INST");
        inst.setName(properties.institution().defaultName());
        inst.setShortName("DIT");
        inst.setTimezone(properties.institution().defaultTimezone());
        inst.setLockTime("23:30:00");
        inst.setMinAttendancePercentage(BigDecimal.valueOf(properties.institution().minAttendancePercent()));
        inst.setBarcodeRegex(properties.institution().barcodeRegex());
        inst.setAutoCountEventAsPresent(false);
        inst.setAllowCrEventSubmission(true);
        inst.setMidnightSpanningPolicy(MidnightPolicy.START_DATE);
        inst = institutionRepository.save(inst);

        AcademicYear ay = new AcademicYear();
        ay.setInstitution(inst);
        ay.setName("2026-2027");
        ay.setStartDate(LocalDate.of(2026, 7, 1));
        ay.setEndDate(LocalDate.of(2027, 5, 31));
        ay.setCurrent(true);
        ay = academicYearRepository.save(ay);

        Department cse = new Department();
        cse.setInstitution(inst);
        cse.setCode("CSE");
        cse.setName("Computer Science & Engineering");
        cse = departmentRepository.save(cse);

        Program btech = new Program();
        btech.setInstitution(inst);
        btech.setDepartment(cse);
        btech.setCode("BTECH-CSE");
        btech.setName("B.Tech Computer Science");
        btech.setTotalSemesters(8);
        btech = programRepository.save(btech);

        User adminUser = createUser(inst, "admin.demo", "admin@attendpro.edu", "Dr. Kavita Rao (Demo Admin)", Role.ADMIN, demoPassHash);
        User facultyUser = createUser(inst, "faculty.demo", "faculty@attendpro.edu", "Prof. Rajesh Sharma (Demo)", Role.FACULTY, demoPassHash);
        User crUser = createUser(inst, "cr.demo", "cr@attendpro.edu", "Aarav Patel (Demo CR)", Role.CR, demoPassHash);
        User studentUser = createUser(inst, "student.demo", "student@attendpro.edu", "Diya Verma (Demo Student)", Role.STUDENT, demoPassHash);

        Faculty faculty = new Faculty();
        faculty.setInstitution(inst);
        faculty.setUser(facultyUser);
        faculty.setDepartment(cse);
        faculty.setEmployeeCode("FAC-DEMO-01");
        faculty.setDesignation("Associate Professor");
        faculty = facultyRepository.save(faculty);

        Classroom sem4A = new Classroom();
        sem4A.setInstitution(inst);
        sem4A.setProgram(btech);
        sem4A.setAcademicYear(ay);
        sem4A.setName("CSE Sem 4");
        sem4A.setSemester(4);
        sem4A.setDivision("A");
        sem4A.setCrUser(crUser);
        sem4A = classroomRepository.save(sem4A);

        Subject dsa = new Subject();
        dsa.setInstitution(inst);
        dsa.setDepartment(cse);
        dsa.setCode("CS401");
        dsa.setName("Data Structures");
        dsa.setSemester(4);
        dsa.setCredits(4);
        dsa = subjectRepository.save(dsa);

        Subject dbms = new Subject();
        dbms.setInstitution(inst);
        dbms.setDepartment(cse);
        dbms.setCode("CS402");
        dbms.setName("Database Management Systems");
        dbms.setSemester(4);
        dbms.setCredits(4);
        dbms = subjectRepository.save(dbms);

        ClassSubject csDsa = new ClassSubject();
        csDsa.setClassroom(sem4A);
        csDsa.setSubject(dsa);
        csDsa.setFaculty(faculty);
        csDsa.setAcademicYear(ay);
        csDsa = classSubjectRepository.save(csDsa);

        ClassSubject csDbms = new ClassSubject();
        csDbms.setClassroom(sem4A);
        csDbms.setSubject(dbms);
        csDbms.setFaculty(faculty);
        csDbms.setAcademicYear(ay);
        csDbms = classSubjectRepository.save(csDbms);

        List<String[]> sampleStudents = List.of(
            new String[]{"Aarav Patel", "EN2026CSE001", "101", "AP-ID-1001"},
            new String[]{"Diya Verma", "EN2026CSE002", "102", "AP-ID-1002"},
            new String[]{"Rohan Kulkarni", "EN2026CSE003", "103", "AP-ID-1003"},
            new String[]{"Ananya Iyer", "EN2026CSE004", "104", "AP-ID-1004"},
            new String[]{"Kabir Nair", "EN2026CSE005", "105", "AP-ID-1005"},
            new String[]{"Sneha Joshi", "EN2026CSE006", "106", "AP-ID-1006"},
            new String[]{"Vikram Singh", "EN2026CSE007", "107", "AP-ID-1007"},
            new String[]{"Meera Deshmukh", "EN2026CSE008", "108", "AP-ID-1008"}
        );

        Student diyaStudent = null;
        Student ananyaStudent = null;
        for (int i = 0; i < sampleStudents.size(); i++) {
            String[] row = sampleStudents.get(i);
            Student s = new Student();
            s.setInstitution(inst);
            if (i == 1) {
                s.setUser(studentUser);
            }
            s.setClassroom(sem4A);
            s.setDepartment(cse);
            s.setProgram(btech);
            s.setFullName(row[0]);
            s.setEnrollmentNumber(row[1]);
            s.setRollNumber(row[2]);
            s.setSemester(4);
            s.setDivision("A");
            s.setBarcodeIdentifier(row[3]);
            s = studentRepository.save(s);
            if (i == 1) diyaStudent = s;
            if (i == 3) ananyaStudent = s;
        }

        LectureSession openSession = new LectureSession();
        openSession.setInstitution(inst);
        openSession.setClassSubject(csDsa);
        openSession.setFaculty(faculty);
        openSession.setSessionDate(LocalDate.now());
        openSession.setStartTime(LocalTime.of(9, 30));
        openSession.setEndTime(LocalTime.of(10, 30));
        openSession.setTopic("Balanced Binary Search Trees");
        openSession.setStatus(LectureStatus.OPEN);
        openSession.setOpenedAt(Instant.now());
        sessionRepository.save(openSession);

        Event hackathon = new Event();
        hackathon.setInstitution(inst);
        hackathon.setName("Smart Campus Hackathon 2026");
        hackathon.setDescription("Annual inter-departmental software engineering competition");
        hackathon.setOrganizer("CSE Innovation Cell");
        hackathon.setVenue("Main Auditorium");
        hackathon.setEventDate(LocalDate.now());
        hackathon.setStartTime(LocalTime.of(9, 0));
        hackathon.setEndTime(LocalTime.of(17, 0));
        hackathon.setCreatedByUser(facultyUser);
        hackathon.setStatus(EventStatus.ACTIVE);
        hackathon = eventRepository.save(hackathon);

        if (ananyaStudent != null) {
            EventParticipant ep = new EventParticipant();
            ep.setEvent(hackathon);
            ep.setStudent(ananyaStudent);
            ep.setSubmittedByUser(crUser);
            ep.setApprovalStatus(ApprovalStatus.PENDING_REVIEW);
            ep.setRemarks("Team Lead - AttendPro Prototype");
            participantRepository.save(ep);
        }

        if (diyaStudent != null) {
            Notification n = new Notification();
            n.setUser(studentUser);
            n.setTitle("Welcome to AttendPro");
            n.setMessage("Your digital ID card barcode is active. Daily attendance locks automatically at 11:30 PM IST.");
            n.setCategory(NotificationCategory.SYSTEM);
            notificationRepository.save(n);
        }

        log.info("Seeded development-only AttendPro demo dataset (institution=DEMO-INST, users: admin.demo, faculty.demo, cr.demo, student.demo)");
    }

    private User createUser(Institution inst, String username, String email, String fullName, Role role, String passHash) {
        User u = new User();
        u.setInstitution(inst);
        u.setUsername(username);
        u.setEmail(email);
        u.setFullName(fullName);
        u.setRole(role);
        u.setPasswordHash(passHash);
        u.setActive(true);
        return userRepository.save(u);
    }
}
