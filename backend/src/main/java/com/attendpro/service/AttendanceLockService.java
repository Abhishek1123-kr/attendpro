package com.attendpro.service;

import com.attendpro.dto.AdminDtos.LockJobExecutionResponse;
import com.attendpro.dto.AttendanceDtos.LectureSessionResponse;
import com.attendpro.entity.*;
import com.attendpro.entity.Enums.*;
import com.attendpro.exception.ApiException;
import com.attendpro.repository.AttendanceRepositories.*;
import com.attendpro.repository.CoreRepositories.InstitutionRepository;
import com.attendpro.repository.CoreRepositories.UserRepository;
import com.attendpro.security.UserPrincipal;
import java.time.*;
import java.util.List;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.boot.context.event.ApplicationReadyEvent;
import org.springframework.context.event.EventListener;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class AttendanceLockService {

    private static final Logger log = LoggerFactory.getLogger(AttendanceLockService.class);

    private final InstitutionRepository institutionRepository;
    private final LectureSessionRepository sessionRepository;
    private final AttendanceRecordRepository recordRepository;
    private final LockJobExecutionRepository lockJobRepository;
    private final UserRepository userRepository;
    private final AttendanceService attendanceService;
    private final AuditLogService auditLogService;

    public AttendanceLockService(
        InstitutionRepository institutionRepository,
        LectureSessionRepository sessionRepository,
        AttendanceRecordRepository recordRepository,
        LockJobExecutionRepository lockJobRepository,
        UserRepository userRepository,
        AttendanceService attendanceService,
        AuditLogService auditLogService
    ) {
        this.institutionRepository = institutionRepository;
        this.sessionRepository = sessionRepository;
        this.recordRepository = recordRepository;
        this.lockJobRepository = lockJobRepository;
        this.userRepository = userRepository;
        this.attendanceService = attendanceService;
        this.auditLogService = auditLogService;
    }

    /**
     * Runs every 5 minutes and on startup to guarantee 11:30 PM local-timezone locking,
     * recovering missed runs after server restarts or timezone boundary crossings.
     */
    @Scheduled(cron = "0 */5 * * * *")
    @EventListener(ApplicationReadyEvent.class)
    public void scheduledLockCheck() {
        for (Institution inst : institutionRepository.findByActiveTrue()) {
            try {
                ZoneId zone = ZoneId.of(inst.getTimezone());
                ZonedDateTime localNow = ZonedDateTime.now(zone);
                LocalTime configuredLockTime = LocalTime.parse(inst.getLockTime());
                LocalDate localToday = localNow.toLocalDate();

                // Lock any missed previous dates unconditionally, and lock today if >= 23:30 local time
                LocalDate lockUpToDate = !localNow.toLocalTime().isBefore(configuredLockTime)
                    ? localToday
                    : localToday.minusDays(1);

                lockInstitutionUpToDate(inst.getId(), lockUpToDate, "Automatic 11:30 PM (" + inst.getTimezone() + ") daily attendance lock");
            } catch (Exception ex) {
                log.error("Failed scheduled lock check for institution {}: {}", inst.getCode(), ex.getMessage(), ex);
            }
        }
    }

    @Transactional
    public LockJobExecutionResponse lockInstitutionUpToDate(Long institutionId, LocalDate targetDate, String reason) {
        Institution inst = institutionRepository.findById(institutionId)
            .orElseThrow(() -> ApiException.notFound("INSTITUTION_NOT_FOUND", "Institution not found"));

        // Idempotency guard: if already completed for this date AND no unlockable sessions remain, skip
        var existingJob = lockJobRepository.findByInstitutionIdAndTargetDate(institutionId, targetDate);
        List<LectureSession> unlockable = sessionRepository.findUnlockableSessionsUpToDate(institutionId, targetDate);

        if (existingJob.isPresent() && existingJob.get().getStatus() == LockJobStatus.COMPLETED && unlockable.isEmpty()) {
            return toResponse(existingJob.get());
        }

        Instant now = Instant.now();
        int sessionsLocked = 0;
        int recordsLocked = 0;
        int absenteesMarked = 0;

        for (LectureSession session : unlockable) {
            if (isSessionEligibleForDate(session, targetDate, inst.getMidnightSpanningPolicy())) {
                absenteesMarked += attendanceService.markUnmarkedAsAbsent(session, true);
                List<AttendanceRecord> recs = recordRepository.findByLectureSessionIdOrderByStudentRollNumberAsc(session.getId());
                for (AttendanceRecord r : recs) {
                    if (!r.isLocked()) {
                        r.setLocked(true);
                        r.setLockedAt(now);
                        recordRepository.save(r);
                        recordsLocked++;
                    }
                }
                session.setStatus(LectureStatus.LOCKED);
                session.setLockedAt(now);
                session.setLockReason(reason);
                if (session.getClosedAt() == null) {
                    session.setClosedAt(now);
                }
                sessionRepository.save(session);
                sessionsLocked++;

                auditLogService.record(
                    inst, null, "SYSTEM_SCHEDULER", "ATTENDANCE_AUTO_LOCKED",
                    "LECTURE_SESSION", session.getId(), reason,
                    "UNLOCKED", "LOCKED at " + now, null
                );
            }
        }

        LockJobExecution job = existingJob.orElseGet(LockJobExecution::new);
        job.setInstitution(inst);
        job.setTargetDate(targetDate);
        job.setStatus(LockJobStatus.COMPLETED);
        job.setSessionsLocked(job.getSessionsLocked() + sessionsLocked);
        job.setRecordsLocked(job.getRecordsLocked() + recordsLocked);
        job.setAbsenteesMarked(job.getAbsenteesMarked() + absenteesMarked);
        job.setExecutedAt(now);
        job.setErrorMessage(null);

        return toResponse(lockJobRepository.save(job));
    }

    @Transactional
    public LectureSessionResponse reopenLockedSession(UserPrincipal actor, Long sessionId, String reason) {
        if (actor.getRole() != Role.ADMIN) {
            throw ApiException.forbidden("ADMIN_ONLY", "Only ADMIN can reopen locked attendance sessions");
        }
        if (reason == null || reason.trim().isBlank()) {
            throw ApiException.badRequest("REASON_REQUIRED", "A mandatory reason is required to reopen locked attendance");
        }

        LectureSession session = sessionRepository.findById(sessionId)
            .orElseThrow(() -> ApiException.notFound("SESSION_NOT_FOUND", "Lecture session not found"));
        if (session.getStatus() != LectureStatus.LOCKED) {
            throw ApiException.badRequest("NOT_LOCKED", "Lecture session is not currently locked");
        }

        User admin = userRepository.findById(actor.getUserId()).orElseThrow();
        Instant now = Instant.now();

        List<AttendanceRecord> recs = recordRepository.findByLectureSessionIdOrderByStudentRollNumberAsc(sessionId);
        for (AttendanceRecord r : recs) {
            r.setLocked(false);
            r.setLockedAt(null);
            recordRepository.save(r);
        }

        String previous = "LOCKED (lockedAt=" + session.getLockedAt() + ")";
        session.setStatus(LectureStatus.OPEN);
        session.setReopenedByUser(admin);
        session.setReopenedAt(now);
        session.setReopenReason(reason.trim());
        LectureSession saved = sessionRepository.save(session);

        auditLogService.record(
            session.getInstitution(), admin, actor.getRole().name(),
            "LOCKED_ATTENDANCE_REOPENED", "LECTURE_SESSION", saved.getId(),
            reason.trim(), previous, "REOPENED at " + now, null
        );

        return attendanceService.toSessionResponse(saved);
    }

    @Transactional(readOnly = true)
    public List<LockJobExecutionResponse> getJobHistory(Long institutionId) {
        return lockJobRepository.findByInstitutionIdOrderByTargetDateDesc(institutionId).stream()
            .map(this::toResponse)
            .toList();
    }

    private boolean isSessionEligibleForDate(LectureSession session, LocalDate targetDate, MidnightPolicy policy) {
        LocalDate effectiveDate = session.getSessionDate();
        if (policy == MidnightPolicy.END_DATE && session.getEndTime().isBefore(session.getStartTime())) {
            effectiveDate = effectiveDate.plusDays(1);
        }
        return !effectiveDate.isAfter(targetDate);
    }

    private LockJobExecutionResponse toResponse(LockJobExecution j) {
        return new LockJobExecutionResponse(
            j.getId(), j.getTargetDate(), j.getStatus(),
            j.getSessionsLocked(), j.getRecordsLocked(), j.getAbsenteesMarked(),
            j.getExecutedAt(), j.getErrorMessage()
        );
    }
}
