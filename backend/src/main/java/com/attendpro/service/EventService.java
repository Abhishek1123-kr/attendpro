package com.attendpro.service;

import com.attendpro.dto.EventDtos.*;
import com.attendpro.entity.*;
import com.attendpro.entity.Enums.*;
import com.attendpro.exception.ApiException;
import com.attendpro.repository.AttendanceRepositories.*;
import com.attendpro.repository.CoreRepositories.*;
import com.attendpro.repository.StudentRepository;
import com.attendpro.security.UserPrincipal;
import java.time.Instant;
import java.util.List;
import java.util.UUID;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class EventService {

    private final EventRepository eventRepository;
    private final EventParticipantRepository participantRepository;
    private final EventAttendanceApprovalRepository approvalRepository;
    private final LectureSessionRepository sessionRepository;
    private final AttendanceRecordRepository recordRepository;
    private final InstitutionRepository institutionRepository;
    private final StudentRepository studentRepository;
    private final FacultyRepository facultyRepository;
    private final UserRepository userRepository;
    private final AuditLogService auditLogService;
    private final NotificationService notificationService;

    public EventService(
        EventRepository eventRepository,
        EventParticipantRepository participantRepository,
        EventAttendanceApprovalRepository approvalRepository,
        LectureSessionRepository sessionRepository,
        AttendanceRecordRepository recordRepository,
        InstitutionRepository institutionRepository,
        StudentRepository studentRepository,
        FacultyRepository facultyRepository,
        UserRepository userRepository,
        AuditLogService auditLogService,
        NotificationService notificationService
    ) {
        this.eventRepository = eventRepository;
        this.participantRepository = participantRepository;
        this.approvalRepository = approvalRepository;
        this.sessionRepository = sessionRepository;
        this.recordRepository = recordRepository;
        this.institutionRepository = institutionRepository;
        this.studentRepository = studentRepository;
        this.facultyRepository = facultyRepository;
        this.userRepository = userRepository;
        this.auditLogService = auditLogService;
        this.notificationService = notificationService;
    }

    @Transactional
    public EventResponse createEvent(UserPrincipal actor, CreateEventRequest req) {
        if (actor.getRole() != Role.ADMIN && actor.getRole() != Role.FACULTY) {
            throw ApiException.forbidden("FORBIDDEN", "Only Faculty or Admin can create official events");
        }
        Institution inst = institutionRepository.findById(actor.getInstitutionId())
            .orElseThrow(() -> ApiException.notFound("INSTITUTION_NOT_FOUND", "Institution not found"));
        User user = userRepository.findById(actor.getUserId()).orElseThrow();

        Event event = new Event();
        event.setInstitution(inst);
        event.setName(req.name().trim());
        event.setDescription(req.description());
        event.setOrganizer(req.organizer().trim());
        event.setVenue(req.venue().trim());
        event.setEventDate(req.eventDate());
        event.setStartTime(req.startTime());
        event.setEndTime(req.endTime());
        event.setCreatedByUser(user);
        event.setStatus(EventStatus.ACTIVE);

        return toEventResponse(eventRepository.save(event));
    }

    @Transactional(readOnly = true)
    public List<EventResponse> listEvents(Long institutionId) {
        return eventRepository.findByInstitutionIdOrderByEventDateDescStartTimeDesc(institutionId).stream()
            .map(this::toEventResponse)
            .toList();
    }

    @Transactional
    public List<EventParticipantResponse> addParticipants(UserPrincipal actor, Long eventId, AddParticipantsRequest req) {
        Event event = eventRepository.findById(eventId)
            .orElseThrow(() -> ApiException.notFound("EVENT_NOT_FOUND", "Event not found"));
        User submitter = userRepository.findById(actor.getUserId()).orElseThrow();

        if (actor.getRole() == Role.CR && !event.getInstitution().isAllowCrEventSubmission()) {
            throw ApiException.forbidden("CR_SUBMISSION_DISABLED", "Institutional policy disables CR event submissions");
        }
        if (actor.getRole() == Role.STUDENT) {
            throw ApiException.forbidden("FORBIDDEN", "Students cannot directly add event participant lists");
        }

        for (Long studentId : req.studentIds()) {
            Student student = studentRepository.findById(studentId)
                .orElseThrow(() -> ApiException.notFound("STUDENT_NOT_FOUND", "Student not found: " + studentId));
            if (participantRepository.findByEventIdAndStudentId(eventId, studentId).isEmpty()) {
                EventParticipant ep = new EventParticipant();
                ep.setEvent(event);
                ep.setStudent(student);
                ep.setSubmittedByUser(submitter);
                ep.setApprovalStatus(ApprovalStatus.PENDING_REVIEW);
                ep.setRemarks(req.remarks());
                participantRepository.save(ep);
            }
        }
        return getParticipants(eventId);
    }

    @Transactional
    public List<EventParticipantResponse> importParticipantsCsv(UserPrincipal actor, Long eventId, ImportParticipantsCsvRequest req) {
        Event event = eventRepository.findById(eventId)
            .orElseThrow(() -> ApiException.notFound("EVENT_NOT_FOUND", "Event not found"));
        User submitter = userRepository.findById(actor.getUserId()).orElseThrow();

        if (actor.getRole() == Role.CR && !event.getInstitution().isAllowCrEventSubmission()) {
            throw ApiException.forbidden("CR_SUBMISSION_DISABLED", "Institutional policy disables CR event submissions");
        }

        String[] lines = req.csvContent().split("\\r?\\n");
        for (int i = 0; i < lines.length; i++) {
            String token = lines[i].split(",")[0].trim();
            if (token.isEmpty() || (i == 0 && token.toLowerCase().contains("enrollment"))) continue;
            studentRepository.findByEnrollmentNumberIgnoreCase(token).ifPresent(student -> {
                if (participantRepository.findByEventIdAndStudentId(eventId, student.getId()).isEmpty()) {
                    EventParticipant ep = new EventParticipant();
                    ep.setEvent(event);
                    ep.setStudent(student);
                    ep.setSubmittedByUser(submitter);
                    ep.setApprovalStatus(ApprovalStatus.PENDING_REVIEW);
                    ep.setRemarks("Imported via CSV");
                    participantRepository.save(ep);
                }
            });
        }
        return getParticipants(eventId);
    }

    @Transactional(readOnly = true)
    public List<EventParticipantResponse> getParticipants(Long eventId) {
        return participantRepository.findByEventIdOrderByStudentRollNumberAsc(eventId).stream()
            .map(this::toParticipantResponse)
            .toList();
    }

    @Transactional(readOnly = true)
    public List<EventParticipantResponse> getPendingParticipants(Long institutionId) {
        return participantRepository
            .findByEventInstitutionIdAndApprovalStatusOrderByCreatedAtDesc(institutionId, ApprovalStatus.PENDING_REVIEW)
            .stream()
            .map(this::toParticipantResponse)
            .toList();
    }

    @Transactional
    public EventApprovalResponse decideEventAttendance(UserPrincipal actor, EventApprovalDecisionRequest req) {
        if (actor.getRole() != Role.FACULTY && actor.getRole() != Role.ADMIN) {
            throw ApiException.forbidden("FORBIDDEN", "Only Faculty or Admin can approve or reject event attendance");
        }
        if (req.reason() == null || req.reason().trim().isBlank()) {
            throw ApiException.badRequest("REASON_REQUIRED", "A mandatory reason is required for event attendance decisions");
        }

        EventParticipant participant = participantRepository.findById(req.eventParticipantId())
            .orElseThrow(() -> ApiException.notFound("PARTICIPANT_NOT_FOUND", "Event participant not found"));

        // Ensure CR cannot approve their own submission even if promoted or checked
        if (actor.getRole() == Role.CR || (participant.getSubmittedByUser().getId().equals(actor.getUserId()) && actor.getRole() != Role.ADMIN && actor.getRole() != Role.FACULTY)) {
            throw ApiException.forbidden("SELF_APPROVAL_FORBIDDEN", "CR cannot approve their own event submissions");
        }

        Faculty faculty = facultyRepository.findByUserId(actor.getUserId())
            .orElseThrow(() -> ApiException.forbidden("FACULTY_PROFILE_REQUIRED", "Approver must have an active faculty profile"));

        LectureSession session = sessionRepository.findById(req.lectureSessionId())
            .orElseThrow(() -> ApiException.notFound("SESSION_NOT_FOUND", "Associated lecture session not found"));

        if (session.getStatus() == LectureStatus.LOCKED) {
            throw ApiException.locked("SESSION_LOCKED", "Cannot approve event attendance for a LOCKED lecture session");
        }

        Student student = participant.getStudent();
        if (!student.getClassroom().getId().equals(session.getClassSubject().getClassroom().getId())) {
            throw ApiException.badRequest("CLASS_MISMATCH", "Student does not belong to the selected lecture's class");
        }

        participant.setApprovalStatus(req.decision() == ApprovalDecision.APPROVED ? ApprovalStatus.APPROVED : ApprovalStatus.REJECTED);
        participantRepository.save(participant);

        EventAttendanceApproval approval = approvalRepository
            .findByEventParticipantIdAndLectureSessionId(participant.getId(), session.getId())
            .orElseGet(EventAttendanceApproval::new);
        approval.setEventParticipant(participant);
        approval.setLectureSession(session);
        approval.setStudent(student);
        approval.setFaculty(faculty);
        approval.setDecision(req.decision());
        approval.setReason(req.reason().trim());
        approval.setDecidedAt(Instant.now());
        EventAttendanceApproval savedApproval = approvalRepository.save(approval);

        AttendanceRecord record = recordRepository.findByLectureSessionIdAndStudentId(session.getId(), student.getId())
            .orElseGet(() -> {
                AttendanceRecord r = new AttendanceRecord();
                r.setLectureSession(session);
                r.setStudent(student);
                r.setIdempotencyKey("EVT-" + participant.getId() + "-" + session.getId() + "-" + UUID.randomUUID());
                return r;
            });

        if (record.isLocked()) {
            throw ApiException.locked("RECORD_LOCKED", "Attendance record is locked");
        }

        AttendanceStatus newStatus = req.decision() == ApprovalDecision.APPROVED
            ? AttendanceStatus.EVENT_APPROVED
            : AttendanceStatus.REJECTED_EVENT_REQUEST;

        record.setStatus(newStatus);
        record.setRemarks("Event: " + participant.getEvent().getName() + " | Reason: " + req.reason().trim());
        record.setCorrectedByUser(faculty.getUser());
        record.setCorrectionReason(req.reason().trim());
        record.setCorrectedAt(Instant.now());
        recordRepository.save(record);

        auditLogService.record(
            session.getInstitution(),
            faculty.getUser(),
            actor.getRole().name(),
            "EVENT_ATTENDANCE_" + req.decision().name(),
            "EVENT_ATTENDANCE_APPROVAL",
            savedApproval.getId(),
            req.reason().trim(),
            null,
            "student=" + student.getEnrollmentNumber() + ",event=" + participant.getEvent().getName() + ",status=" + newStatus,
            null
        );

        if (student.getUser() != null) {
            notificationService.send(
                student.getUser(),
                "Event Attendance " + req.decision().name(),
                participant.getEvent().getName() + " for " + session.getClassSubject().getSubject().getName()
                    + " (" + session.getSessionDate() + "): " + req.reason().trim(),
                NotificationCategory.EVENT,
                "EVENT",
                participant.getEvent().getId()
            );
        }

        return toApprovalResponse(savedApproval);
    }

    @Transactional(readOnly = true)
    public List<EventApprovalResponse> getEventHistory(UserPrincipal actor, Long eventId, Long studentId) {
        if (actor.getRole() == Role.STUDENT) {
            Student s = studentRepository.findByUserId(actor.getUserId())
                .orElseThrow(() -> ApiException.notFound("STUDENT_NOT_FOUND", "Student profile not found"));
            return approvalRepository.findByStudentIdOrderByDecidedAtDesc(s.getId()).stream()
                .map(this::toApprovalResponse).toList();
        }
        if (eventId != null) {
            return approvalRepository.findByEventParticipantEventIdOrderByDecidedAtDesc(eventId).stream()
                .map(this::toApprovalResponse).toList();
        }
        if (studentId != null) {
            return approvalRepository.findByStudentIdOrderByDecidedAtDesc(studentId).stream()
                .map(this::toApprovalResponse).toList();
        }
        return approvalRepository.findAll().stream()
            .filter(a -> a.getLectureSession().getInstitution().getId().equals(actor.getInstitutionId()))
            .map(this::toApprovalResponse)
            .toList();
    }

    private EventResponse toEventResponse(Event e) {
        List<EventParticipant> parts = participantRepository.findByEventIdOrderByStudentRollNumberAsc(e.getId());
        long pending = parts.stream().filter(p -> p.getApprovalStatus() == ApprovalStatus.PENDING_REVIEW).count();
        long approved = parts.stream().filter(p -> p.getApprovalStatus() == ApprovalStatus.APPROVED).count();
        long rejected = parts.stream().filter(p -> p.getApprovalStatus() == ApprovalStatus.REJECTED).count();

        return new EventResponse(
            e.getId(), e.getName(), e.getDescription(), e.getOrganizer(), e.getVenue(),
            e.getEventDate(), e.getStartTime(), e.getEndTime(), e.getCreatedByUser().getFullName(),
            e.getStatus(), parts.size(), pending, approved, rejected
        );
    }

    private EventParticipantResponse toParticipantResponse(EventParticipant ep) {
        Student s = ep.getStudent();
        return new EventParticipantResponse(
            ep.getId(),
            ep.getEvent().getId(),
            ep.getEvent().getName(),
            ep.getEvent().getEventDate(),
            s.getId(),
            s.getFullName(),
            s.getEnrollmentNumber(),
            s.getRollNumber(),
            s.getClassroom().getName() + " " + s.getDivision(),
            ep.getSubmittedByUser().getFullName(),
            ep.getSubmittedByUser().getId(),
            ep.getApprovalStatus(),
            ep.getRemarks(),
            ep.getCreatedAt()
        );
    }

    private EventApprovalResponse toApprovalResponse(EventAttendanceApproval a) {
        return new EventApprovalResponse(
            a.getId(),
            a.getEventParticipant().getId(),
            a.getEventParticipant().getEvent().getId(),
            a.getEventParticipant().getEvent().getName(),
            a.getLectureSession().getId(),
            a.getLectureSession().getClassSubject().getSubject().getName(),
            a.getLectureSession().getSessionDate(),
            a.getStudent().getId(),
            a.getStudent().getFullName(),
            a.getStudent().getEnrollmentNumber(),
            a.getStudent().getRollNumber(),
            a.getFaculty().getUser().getFullName(),
            a.getDecision(),
            a.getReason(),
            a.getDecidedAt()
        );
    }
}
