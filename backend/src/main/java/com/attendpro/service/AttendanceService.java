package com.attendpro.service;

import com.attendpro.dto.AttendanceDtos.*;
import com.attendpro.dto.StudentDtos.StudentResponse;
import com.attendpro.entity.*;
import com.attendpro.entity.Enums.*;
import com.attendpro.exception.ApiException;
import com.attendpro.repository.AttendanceRepositories.*;
import com.attendpro.repository.CoreRepositories.*;
import com.attendpro.repository.StudentRepository;
import com.attendpro.security.UserPrincipal;
import java.time.Instant;
import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.util.*;
import java.util.stream.Collectors;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class AttendanceService {

    private final LectureSessionRepository sessionRepository;
    private final AttendanceRecordRepository recordRepository;
    private final ClassSubjectRepository classSubjectRepository;
    private final StudentRepository studentRepository;
    private final UserRepository userRepository;
    private final FacultyRepository facultyRepository;
    private final StudentService studentService;
    private final AuditLogService auditLogService;
    private final NotificationService notificationService;

    public AttendanceService(
        LectureSessionRepository sessionRepository,
        AttendanceRecordRepository recordRepository,
        ClassSubjectRepository classSubjectRepository,
        StudentRepository studentRepository,
        UserRepository userRepository,
        FacultyRepository facultyRepository,
        StudentService studentService,
        AuditLogService auditLogService,
        NotificationService notificationService
    ) {
        this.sessionRepository = sessionRepository;
        this.recordRepository = recordRepository;
        this.classSubjectRepository = classSubjectRepository;
        this.studentRepository = studentRepository;
        this.userRepository = userRepository;
        this.facultyRepository = facultyRepository;
        this.studentService = studentService;
        this.auditLogService = auditLogService;
        this.notificationService = notificationService;
    }

    @Transactional
    public LectureSessionResponse createSession(UserPrincipal actor, CreateLectureSessionRequest req) {
        ClassSubject cs = classSubjectRepository.findById(req.classSubjectId())
            .orElseThrow(() -> ApiException.notFound("CLASS_SUBJECT_NOT_FOUND", "Class-Subject mapping not found"));

        if (actor.getRole() == Role.FACULTY) {
            Faculty f = facultyRepository.findByUserId(actor.getUserId())
                .orElseThrow(() -> ApiException.forbidden("FORBIDDEN", "Faculty profile not found"));
            if (!cs.getFaculty().getId().equals(f.getId())) {
                throw ApiException.forbidden("FORBIDDEN", "You are not assigned to teach this subject for this class");
            }
        }

        LectureStatus initial = req.initialStatus() != null ? req.initialStatus() : LectureStatus.OPEN;
        if (initial == LectureStatus.LOCKED) {
            initial = LectureStatus.OPEN;
        }

        LectureSession session = new LectureSession();
        session.setInstitution(cs.getClassroom().getInstitution());
        session.setClassSubject(cs);
        session.setFaculty(cs.getFaculty());
        session.setSessionDate(req.sessionDate());
        session.setStartTime(req.startTime());
        session.setEndTime(req.endTime());
        session.setTopic(req.topic());
        session.setStatus(initial);
        if (initial == LectureStatus.OPEN) {
            session.setOpenedAt(Instant.now());
        }

        return toSessionResponse(sessionRepository.save(session));
    }

    @Transactional(readOnly = true)
    public List<LectureSessionResponse> listSessions(UserPrincipal actor, Long classId) {
        List<LectureSession> sessions;
        if (actor.getRole() == Role.CR) {
            List<Classroom> crClasses = classSubjectRepository.findAll().stream()
                .map(ClassSubject::getClassroom)
                .filter(c -> c.getCrUser() != null && c.getCrUser().getId().equals(actor.getUserId()))
                .distinct()
                .toList();
            if (crClasses.isEmpty()) {
                return List.of();
            }
            Long assignedId = crClasses.get(0).getId();
            sessions = sessionRepository.findByClassSubjectClassroomIdOrderBySessionDateDescStartTimeDesc(assignedId);
        } else if (actor.getRole() == Role.FACULTY) {
            Faculty f = facultyRepository.findByUserId(actor.getUserId())
                .orElseThrow(() -> ApiException.notFound("FACULTY_NOT_FOUND", "Faculty profile not found"));
            sessions = sessionRepository.findByFacultyIdOrderBySessionDateDescStartTimeDesc(f.getId());
        } else if (classId != null) {
            sessions = sessionRepository.findByClassSubjectClassroomIdOrderBySessionDateDescStartTimeDesc(classId);
        } else {
            sessions = sessionRepository.findByInstitutionIdOrderBySessionDateDescStartTimeDesc(actor.getInstitutionId());
        }
        return sessions.stream().map(this::toSessionResponse).toList();
    }

    @Transactional
    public LectureSessionResponse openSession(UserPrincipal actor, Long sessionId) {
        LectureSession session = findSessionAndAuthorizeFacultyOrAdmin(actor, sessionId);
        if (session.getStatus() == LectureStatus.LOCKED) {
            throw ApiException.locked("SESSION_LOCKED", "Session is locked. Only Admin can reopen it with a mandatory reason.");
        }
        session.setStatus(LectureStatus.OPEN);
        if (session.getOpenedAt() == null) {
            session.setOpenedAt(Instant.now());
        }
        return toSessionResponse(sessionRepository.save(session));
    }

    @Transactional
    public LectureSessionResponse closeOrFinalizeSession(UserPrincipal actor, Long sessionId) {
        LectureSession session = findSessionAndAuthorizeFacultyOrAdmin(actor, sessionId);
        if (session.getStatus() == LectureStatus.LOCKED) {
            throw ApiException.locked("SESSION_LOCKED", "Session is already locked");
        }
        session.setStatus(LectureStatus.CLOSED);
        session.setClosedAt(Instant.now());
        markUnmarkedAsAbsent(session, false);
        return toSessionResponse(sessionRepository.save(session));
    }

    @Transactional
    public ScanBarcodeResponse scanBarcode(UserPrincipal actor, ScanBarcodeRequest req) {
        Instant serverNow = Instant.now();
        User scanner = userRepository.findById(actor.getUserId())
            .orElseThrow(() -> ApiException.unauthorized("USER_NOT_FOUND", "Scanner user not found"));

        LectureSession session = sessionRepository.findById(req.lectureSessionId())
            .orElseThrow(() -> ApiException.notFound("SESSION_NOT_FOUND", "Lecture session not found"));

        Classroom targetClass = session.getClassSubject().getClassroom();

        // Authorization check: CR may scan ONLY their assigned class; Faculty only assigned class or admin
        if (actor.getRole() == Role.CR) {
            if (targetClass.getCrUser() == null || !targetClass.getCrUser().getId().equals(actor.getUserId())) {
                return new ScanBarcodeResponse(
                    ScanOutcome.UNAUTHORIZED_CR, false,
                    "Unauthorized CR: You are not assigned to " + targetClass.getName() + " " + targetClass.getDivision(),
                    null, null, serverNow
                );
            }
        } else if (actor.getRole() == Role.FACULTY) {
            Faculty f = facultyRepository.findByUserId(actor.getUserId()).orElse(null);
            if (f == null || !session.getFaculty().getId().equals(f.getId())) {
                return new ScanBarcodeResponse(
                    ScanOutcome.UNAUTHORIZED_CR, false,
                    "Unauthorized: You are not the assigned faculty for this lecture session",
                    null, null, serverNow
                );
            }
        } else if (actor.getRole() != Role.ADMIN) {
            throw ApiException.forbidden("FORBIDDEN", "Students cannot perform barcode attendance scans");
        }

        // Session status checks
        if (session.getStatus() == LectureStatus.LOCKED) {
            return new ScanBarcodeResponse(
                ScanOutcome.LOCKED_LECTURE, false,
                "Lecture attendance is LOCKED as of " + session.getLockedAt(),
                null, null, serverNow
            );
        }
        if (session.getStatus() != LectureStatus.OPEN) {
            return new ScanBarcodeResponse(
                ScanOutcome.CLOSED_LECTURE, false,
                "Lecture session is " + session.getStatus() + " and not accepting scans",
                null, null, serverNow
            );
        }

        // Idempotency replay check
        Optional<AttendanceRecord> existingByKey = recordRepository.findByIdempotencyKey(req.idempotencyKey().trim());
        if (existingByKey.isPresent()) {
            AttendanceRecord existing = existingByKey.get();
            return new ScanBarcodeResponse(
                ScanOutcome.ALREADY_SCANNED, false,
                "Duplicate submission ignored. Student already marked " + existing.getStatus(),
                toRecordResponse(existing), studentService.toResponse(existing.getStudent()), serverNow
            );
        }

        // Barcode format check (configurable institution regex)
        String barcode = req.barcodeIdentifier().trim();
        if (!studentService.matchesBarcodeFormat(session.getInstitution(), barcode)) {
            return new ScanBarcodeResponse(
                ScanOutcome.INVALID_BARCODE, false,
                "Invalid ID barcode format. Rejected by institution scanner policy.",
                null, null, serverNow
            );
        }

        // Student lookup
        Optional<Student> studentOpt = studentRepository.findByBarcodeIdentifier(barcode);
        if (studentOpt.isEmpty()) {
            return new ScanBarcodeResponse(
                ScanOutcome.UNKNOWN_STUDENT, false,
                "Unknown student ID barcode: no registered student matches this card.",
                null, null, serverNow
            );
        }

        Student student = studentOpt.get();
        StudentResponse studentDto = studentService.toResponse(student);

        // Active student check
        if (!student.isActive()) {
            return new ScanBarcodeResponse(
                ScanOutcome.INACTIVE_STUDENT, false,
                "Student account is inactive (" + (student.getDeactivatedReason() != null ? student.getDeactivatedReason() : "deactivated") + ")",
                null, studentDto, serverNow
            );
        }

        // Wrong class check
        if (!student.getClassroom().getId().equals(targetClass.getId())) {
            return new ScanBarcodeResponse(
                ScanOutcome.WRONG_CLASS, false,
                "Wrong class: Student belongs to " + student.getClassroom().getName() + " Div " + student.getDivision()
                    + ", not " + targetClass.getName() + " Div " + targetClass.getDivision(),
                null, studentDto, serverNow
            );
        }

        // Duplicate scan check (one attendance record per student per lecture session)
        Optional<AttendanceRecord> existingRecordOpt = recordRepository.findByLectureSessionIdAndStudentId(session.getId(), student.getId());
        if (existingRecordOpt.isPresent()) {
            AttendanceRecord existing = existingRecordOpt.get();
            return new ScanBarcodeResponse(
                ScanOutcome.ALREADY_SCANNED, false,
                "Already marked as " + existing.getStatus() + " for this lecture",
                toRecordResponse(existing), studentDto, serverNow
            );
        }

        // Record attendance with authoritative server timestamp
        AttendanceRecord record = new AttendanceRecord();
        record.setLectureSession(session);
        record.setStudent(student);
        record.setStatus(AttendanceStatus.PRESENT_SCANNED);
        record.setIdempotencyKey(req.idempotencyKey().trim());
        record.setScannedByUser(scanner);
        record.setScannedAt(serverNow);
        record.setBarcodeUsed(barcode);
        record.setDeviceInfo(req.deviceInfo());
        record.setLocked(false);

        AttendanceRecord saved = recordRepository.save(record);

        if (student.getUser() != null) {
            notificationService.send(
                student.getUser(),
                "Attendance Marked: " + session.getClassSubject().getSubject().getCode(),
                "Marked PRESENT_SCANNED for " + session.getClassSubject().getSubject().getName() + " on " + session.getSessionDate(),
                NotificationCategory.ATTENDANCE,
                "LECTURE_SESSION",
                session.getId()
            );
        }

        return new ScanBarcodeResponse(
            ScanOutcome.MARKED_PRESENT, true,
            "Verified & marked PRESENT for " + student.getFullName() + " (Roll " + student.getRollNumber() + ")",
            toRecordResponse(saved), studentDto, serverNow
        );
    }

    @Transactional
    public OfflineSyncBatchResponse syncOfflineBatch(UserPrincipal actor, OfflineSyncBatchRequest batch) {
        List<OfflineSyncItemResult> results = new ArrayList<>();
        int accepted = 0;
        int duplicate = 0;
        int rejected = 0;

        for (ScanBarcodeRequest scan : batch.scans()) {
            ScanBarcodeResponse res = scanBarcode(actor, scan);
            if (res.accepted()) {
                accepted++;
            } else if (res.outcome() == ScanOutcome.ALREADY_SCANNED) {
                duplicate++;
            } else {
                rejected++;
            }
            results.add(new OfflineSyncItemResult(scan.idempotencyKey(), scan.barcodeIdentifier(), res));
        }
        return new OfflineSyncBatchResponse(batch.scans().size(), accepted, duplicate, rejected, results);
    }

    @Transactional
    public AttendanceRecordResponse correctAttendance(UserPrincipal actor, Long sessionId, CorrectAttendanceRequest req) {
        if (actor.getRole() != Role.ADMIN && actor.getRole() != Role.FACULTY) {
            throw ApiException.forbidden("FORBIDDEN", "Only authorized faculty or admin can correct attendance");
        }
        LectureSession session = findSessionAndAuthorizeFacultyOrAdmin(actor, sessionId);
        if (session.getStatus() == LectureStatus.LOCKED) {
            throw ApiException.locked("SESSION_LOCKED", "Attendance is LOCKED. Admin must reopen the session with a mandatory reason before edits.");
        }

        Student student = studentRepository.findById(req.studentId())
            .orElseThrow(() -> ApiException.notFound("STUDENT_NOT_FOUND", "Student not found"));
        if (!student.getClassroom().getId().equals(session.getClassSubject().getClassroom().getId())) {
            throw ApiException.badRequest("WRONG_CLASS", "Student does not belong to this lecture's class");
        }

        User actorUser = userRepository.findById(actor.getUserId()).orElseThrow();
        AttendanceRecord record = recordRepository.findByLectureSessionIdAndStudentId(sessionId, student.getId())
            .orElseGet(() -> {
                AttendanceRecord r = new AttendanceRecord();
                r.setLectureSession(session);
                r.setStudent(student);
                r.setIdempotencyKey("CORR-" + sessionId + "-" + student.getId() + "-" + UUID.randomUUID());
                return r;
            });

        if (record.isLocked()) {
            throw ApiException.locked("RECORD_LOCKED", "Attendance record is locked");
        }

        String prevState = record.getStatus() != null ? record.getStatus().name() : "UNMARKED";
        record.setStatus(req.newStatus());
        record.setCorrectedByUser(actorUser);
        record.setCorrectionReason(req.reason().trim());
        record.setCorrectedAt(Instant.now());
        record.setRemarks("Corrected: " + req.reason().trim());

        AttendanceRecord saved = recordRepository.save(record);
        auditLogService.record(session.getInstitution(), actorUser, actor.getRole().name(),
            "ATTENDANCE_CORRECTED", "ATTENDANCE_RECORD", saved.getId(), req.reason().trim(),
            prevState, req.newStatus().name(), null);

        return toRecordResponse(saved);
    }

    @Transactional(readOnly = true)
    public AttendanceSummaryResponse getSessionAttendance(UserPrincipal actor, Long sessionId) {
        LectureSession session = sessionRepository.findById(sessionId)
            .orElseThrow(() -> ApiException.notFound("SESSION_NOT_FOUND", "Lecture session not found"));
        authorizeSessionView(actor, session);

        List<AttendanceRecord> records = recordRepository.findByLectureSessionIdOrderByStudentRollNumberAsc(sessionId);
        Set<Long> markedStudentIds = records.stream().map(r -> r.getStudent().getId()).collect(Collectors.toSet());

        List<StudentResponse> unmarked = studentRepository
            .findByClassroomIdAndActiveTrueOrderByRollNumberAsc(session.getClassSubject().getClassroom().getId())
            .stream()
            .filter(s -> !markedStudentIds.contains(s.getId()))
            .map(studentService::toResponse)
            .toList();

        return new AttendanceSummaryResponse(
            toSessionResponse(session),
            records.stream().map(this::toRecordResponse).toList(),
            unmarked
        );
    }

    @Transactional(readOnly = true)
    public List<StudentResponse> getAbsentees(UserPrincipal actor, Long sessionId) {
        LectureSession session = sessionRepository.findById(sessionId)
            .orElseThrow(() -> ApiException.notFound("SESSION_NOT_FOUND", "Lecture session not found"));
        authorizeSessionView(actor, session);

        List<AttendanceRecord> records = recordRepository.findByLectureSessionIdOrderByStudentRollNumberAsc(sessionId);
        Map<Long, AttendanceRecord> byStudent = records.stream()
            .collect(Collectors.toMap(r -> r.getStudent().getId(), r -> r));

        return studentRepository
            .findByClassroomIdAndActiveTrueOrderByRollNumberAsc(session.getClassSubject().getClassroom().getId())
            .stream()
            .filter(s -> {
                AttendanceRecord r = byStudent.get(s.getId());
                return r == null || r.getStatus() == AttendanceStatus.ABSENT || r.getStatus() == AttendanceStatus.REJECTED_EVENT_REQUEST;
            })
            .map(studentService::toResponse)
            .toList();
    }

    @Transactional(readOnly = true)
    public List<AttendanceRecordResponse> getHistory(
        UserPrincipal actor,
        Long studentId,
        Long classId,
        Long subjectId,
        LocalDate fromDate,
        LocalDate toDate
    ) {
        Long effectiveStudentId = studentId;
        if (actor.getRole() == Role.STUDENT) {
            Student own = studentRepository.findByUserId(actor.getUserId())
                .orElseThrow(() -> ApiException.notFound("STUDENT_NOT_FOUND", "Student profile not found"));
            effectiveStudentId = own.getId();
        }
        return recordRepository.findHistory(actor.getInstitutionId(), effectiveStudentId, classId, subjectId, fromDate, toDate)
            .stream()
            .map(this::toRecordResponse)
            .toList();
    }

    @Transactional(readOnly = true)
    public AttendanceExportResponse exportSessionReport(UserPrincipal actor, Long sessionId) {
        LectureSession session = sessionRepository.findById(sessionId)
            .orElseThrow(() -> ApiException.notFound("SESSION_NOT_FOUND", "Lecture session not found"));
        authorizeSessionView(actor, session);

        Classroom classroom = session.getClassSubject().getClassroom();
        Subject subject = session.getClassSubject().getSubject();
        List<Student> enrolled = studentRepository.findByClassroomIdAndActiveTrueOrderByRollNumberAsc(classroom.getId());
        Map<Long, AttendanceRecord> recordMap = recordRepository.findByLectureSessionIdOrderByStudentRollNumberAsc(sessionId)
            .stream().collect(Collectors.toMap(r -> r.getStudent().getId(), r -> r));

        List<String> presentRolls = new ArrayList<>();
        List<String> eventRolls = new ArrayList<>();
        List<String> absentRolls = new ArrayList<>();

        for (Student s : enrolled) {
            AttendanceRecord r = recordMap.get(s.getId());
            if (r == null || r.getStatus() == AttendanceStatus.ABSENT || r.getStatus() == AttendanceStatus.REJECTED_EVENT_REQUEST) {
                absentRolls.add(s.getRollNumber());
            } else if (r.getStatus() == AttendanceStatus.PRESENT_SCANNED) {
                presentRolls.add(s.getRollNumber());
            } else if (r.getStatus() == AttendanceStatus.EVENT_APPROVED) {
                eventRolls.add(s.getRollNumber());
            } else {
                absentRolls.add(s.getRollNumber());
            }
        }

        String dateFormatted = session.getSessionDate().format(DateTimeFormatter.ofPattern("dd-MM-yyyy"));
        String timeRange = session.getStartTime() + " - " + session.getEndTime();

        StringBuilder share = new StringBuilder();
        share.append(session.getInstitution().getName()).append("\n");
        share.append("Subject: ").append(subject.getName()).append(" (").append(subject.getCode()).append(")\n");
        share.append("Class: ").append(classroom.getName()).append(" Div ").append(classroom.getDivision()).append("\n");
        share.append("Faculty: ").append(session.getFaculty().getUser().getFullName()).append("\n");
        share.append("Date: ").append(dateFormatted).append(" | Lecture: ").append(timeRange).append("\n");
        share.append("Status: ").append(session.getStatus());
        if (session.getLockedAt() != null) {
            share.append(" (Locked at ").append(session.getLockedAt()).append(")");
        }
        share.append("\nTotal Students: ").append(enrolled.size()).append("\n\n");
        share.append("PRESENT:\n").append(presentRolls.isEmpty() ? "None" : String.join(", ", presentRolls)).append("\n\n");
        share.append("EVENT APPROVED:\n").append(eventRolls.isEmpty() ? "None" : String.join(", ", eventRolls)).append("\n\n");
        share.append("ABSENT:\n").append(absentRolls.isEmpty() ? "None" : String.join(", ", absentRolls)).append("\n");

        StringBuilder csv = new StringBuilder("RollNumber,EnrollmentNumber,StudentName,Status,ScannedAt,Locked\n");
        for (Student s : enrolled) {
            AttendanceRecord r = recordMap.get(s.getId());
            String st = r != null ? r.getStatus().name() : AttendanceStatus.ABSENT.name();
            String scannedAt = (r != null && r.getScannedAt() != null) ? r.getScannedAt().toString() : "";
            boolean locked = r != null && r.isLocked();
            csv.append(s.getRollNumber()).append(',')
                .append(s.getEnrollmentNumber()).append(',')
                .append('"').append(s.getFullName().replace("\"", "\"\"")).append('"').append(',')
                .append(st).append(',')
                .append(scannedAt).append(',')
                .append(locked).append('\n');
        }

        return new AttendanceExportResponse(
            session.getInstitution().getName(),
            classroom.getName(),
            classroom.getDivision(),
            classroom.getSemester(),
            subject.getCode(),
            subject.getName(),
            session.getFaculty().getUser().getFullName(),
            session.getSessionDate(),
            timeRange,
            session.getStatus(),
            session.getLockedAt(),
            enrolled.size(),
            presentRolls,
            eventRolls,
            absentRolls,
            share.toString(),
            csv.toString()
        );
    }

    public int markUnmarkedAsAbsent(LectureSession session, boolean lock) {
        List<Student> enrolled = studentRepository.findByClassroomIdAndActiveTrueOrderByRollNumberAsc(
            session.getClassSubject().getClassroom().getId()
        );
        Set<Long> existingStudentIds = recordRepository.findByLectureSessionIdOrderByStudentRollNumberAsc(session.getId())
            .stream().map(r -> r.getStudent().getId()).collect(Collectors.toSet());

        Instant now = Instant.now();
        int added = 0;
        for (Student s : enrolled) {
            if (!existingStudentIds.contains(s.getId())) {
                AttendanceRecord absent = new AttendanceRecord();
                absent.setLectureSession(session);
                absent.setStudent(s);
                absent.setStatus(AttendanceStatus.ABSENT);
                absent.setIdempotencyKey("AUTO-ABS-" + session.getId() + "-" + s.getId());
                absent.setRemarks(lock ? "Auto-marked absent at daily attendance lock" : "Unmarked at lecture close");
                absent.setLocked(lock);
                absent.setLockedAt(lock ? now : null);
                recordRepository.save(absent);
                added++;
            }
        }
        return added;
    }

    private LectureSession findSessionAndAuthorizeFacultyOrAdmin(UserPrincipal actor, Long sessionId) {
        LectureSession session = sessionRepository.findById(sessionId)
            .orElseThrow(() -> ApiException.notFound("SESSION_NOT_FOUND", "Lecture session not found"));
        if (actor.getRole() == Role.FACULTY) {
            Faculty f = facultyRepository.findByUserId(actor.getUserId())
                .orElseThrow(() -> ApiException.forbidden("FORBIDDEN", "Faculty profile not found"));
            if (!session.getFaculty().getId().equals(f.getId())) {
                throw ApiException.forbidden("FORBIDDEN", "You can only manage your own lecture sessions");
            }
        } else if (actor.getRole() != Role.ADMIN) {
            throw ApiException.forbidden("FORBIDDEN", "Only Faculty or Admin can modify lecture session state");
        }
        return session;
    }

    private void authorizeSessionView(UserPrincipal actor, LectureSession session) {
        if (actor.getRole() == Role.CR) {
            Classroom c = session.getClassSubject().getClassroom();
            if (c.getCrUser() == null || !c.getCrUser().getId().equals(actor.getUserId())) {
                throw ApiException.forbidden("FORBIDDEN", "CR can only view attendance for assigned class");
            }
        } else if (actor.getRole() == Role.STUDENT) {
            throw ApiException.forbidden("FORBIDDEN", "Students cannot view full class attendance lists");
        }
    }

    public LectureSessionResponse toSessionResponse(LectureSession ls) {
        Classroom c = ls.getClassSubject().getClassroom();
        Subject subj = ls.getClassSubject().getSubject();
        long total = studentRepository.findByClassroomIdAndActiveTrueOrderByRollNumberAsc(c.getId()).size();
        List<AttendanceRecord> recs = recordRepository.findByLectureSessionIdOrderByStudentRollNumberAsc(ls.getId());

        long present = recs.stream().filter(r -> r.getStatus() == AttendanceStatus.PRESENT_SCANNED).count();
        long eventApp = recs.stream().filter(r -> r.getStatus() == AttendanceStatus.EVENT_APPROVED).count();
        long pending = recs.stream().filter(r -> r.getStatus() == AttendanceStatus.PENDING_REVIEW).count();
        long explicitAbsent = recs.stream().filter(r -> r.getStatus() == AttendanceStatus.ABSENT || r.getStatus() == AttendanceStatus.REJECTED_EVENT_REQUEST).count();
        long absent = Math.max(explicitAbsent, Math.max(0, total - present - eventApp - pending));

        boolean includeEvent = ls.getInstitution().isAutoCountEventAsPresent();
        long numerator = includeEvent ? (present + eventApp) : present;
        double pct = total == 0 ? 0.0 : Math.round((numerator * 10000.0) / total) / 100.0;

        return new LectureSessionResponse(
            ls.getId(),
            ls.getClassSubject().getId(),
            c.getId(),
            c.getName(),
            c.getDivision(),
            c.getSemester(),
            subj.getId(),
            subj.getCode(),
            subj.getName(),
            ls.getFaculty().getId(),
            ls.getFaculty().getUser().getFullName(),
            ls.getSessionDate(),
            ls.getStartTime(),
            ls.getEndTime(),
            ls.getTopic(),
            ls.getStatus(),
            ls.getOpenedAt(),
            ls.getClosedAt(),
            ls.getLockedAt(),
            ls.getLockReason(),
            ls.getReopenedAt(),
            ls.getReopenReason(),
            total,
            present,
            eventApp,
            absent,
            pending,
            pct
        );
    }

    public AttendanceRecordResponse toRecordResponse(AttendanceRecord r) {
        Student s = r.getStudent();
        LectureSession ls = r.getLectureSession();
        return new AttendanceRecordResponse(
            r.getId(),
            ls.getId(),
            s.getId(),
            s.getFullName(),
            s.getEnrollmentNumber(),
            s.getRollNumber(),
            s.getPhotoUrl(),
            ls.getClassSubject().getSubject().getCode(),
            ls.getClassSubject().getSubject().getName(),
            ls.getClassSubject().getClassroom().getName(),
            ls.getClassSubject().getClassroom().getDivision(),
            ls.getSessionDate(),
            r.getStatus(),
            r.getIdempotencyKey(),
            r.getScannedByUser() != null ? r.getScannedByUser().getFullName() : null,
            r.getScannedAt(),
            r.getRemarks(),
            r.isLocked(),
            r.getLockedAt(),
            r.getCorrectedByUser() != null ? r.getCorrectedByUser().getFullName() : null,
            r.getCorrectionReason(),
            r.getCorrectedAt()
        );
    }
}
