package com.attendpro.repository;

import com.attendpro.entity.*;
import com.attendpro.entity.Enums.*;
import java.time.LocalDate;
import java.util.List;
import java.util.Optional;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface AttendanceRepositories {

    interface LectureSessionRepository extends JpaRepository<LectureSession, Long> {
        List<LectureSession> findByInstitutionIdOrderBySessionDateDescStartTimeDesc(Long institutionId);
        List<LectureSession> findByClassSubjectClassroomIdOrderBySessionDateDescStartTimeDesc(Long classroomId);
        List<LectureSession> findByFacultyIdOrderBySessionDateDescStartTimeDesc(Long facultyId);

        @Query("""
            SELECT ls FROM LectureSession ls
            WHERE ls.institution.id = :institutionId
              AND ls.status IN ('SCHEDULED', 'OPEN', 'CLOSED')
              AND ls.sessionDate <= :targetDate
            ORDER BY ls.sessionDate ASC, ls.startTime ASC
            """)
        List<LectureSession> findUnlockableSessionsUpToDate(
            @Param("institutionId") Long institutionId,
            @Param("targetDate") LocalDate targetDate
        );
    }

    interface AttendanceRecordRepository extends JpaRepository<AttendanceRecord, Long> {
        Optional<AttendanceRecord> findByLectureSessionIdAndStudentId(Long lectureSessionId, Long studentId);
        Optional<AttendanceRecord> findByIdempotencyKey(String idempotencyKey);
        List<AttendanceRecord> findByLectureSessionIdOrderByStudentRollNumberAsc(Long lectureSessionId);
        List<AttendanceRecord> findByStudentIdOrderByLectureSessionSessionDateDescCreatedAtDesc(Long studentId);
        List<AttendanceRecord> findByStudentIdAndStatusIn(Long studentId, List<AttendanceStatus> statuses);

        @Query("""
            SELECT ar FROM AttendanceRecord ar
            WHERE ar.lectureSession.institution.id = :institutionId
              AND (:studentId IS NULL OR ar.student.id = :studentId)
              AND (:classId IS NULL OR ar.lectureSession.classSubject.classroom.id = :classId)
              AND (:subjectId IS NULL OR ar.lectureSession.classSubject.subject.id = :subjectId)
              AND (:fromDate IS NULL OR ar.lectureSession.sessionDate >= :fromDate)
              AND (:toDate IS NULL OR ar.lectureSession.sessionDate <= :toDate)
            ORDER BY ar.lectureSession.sessionDate DESC, ar.lectureSession.startTime DESC
            """)
        List<AttendanceRecord> findHistory(
            @Param("institutionId") Long institutionId,
            @Param("studentId") Long studentId,
            @Param("classId") Long classId,
            @Param("subjectId") Long subjectId,
            @Param("fromDate") LocalDate fromDate,
            @Param("toDate") LocalDate toDate
        );
    }

    interface StudentIdCardHistoryRepository extends JpaRepository<StudentIdCardHistory, Long> {
        List<StudentIdCardHistory> findByStudentIdOrderByReplacedAtDesc(Long studentId);
    }

    interface EventRepository extends JpaRepository<Event, Long> {
        List<Event> findByInstitutionIdOrderByEventDateDescStartTimeDesc(Long institutionId);
    }

    interface EventParticipantRepository extends JpaRepository<EventParticipant, Long> {
        Optional<EventParticipant> findByEventIdAndStudentId(Long eventId, Long studentId);
        List<EventParticipant> findByEventIdOrderByStudentRollNumberAsc(Long eventId);
        List<EventParticipant> findByEventInstitutionIdAndApprovalStatusOrderByCreatedAtDesc(Long institutionId, ApprovalStatus status);
        List<EventParticipant> findByStudentIdOrderByCreatedAtDesc(Long studentId);
    }

    interface EventAttendanceApprovalRepository extends JpaRepository<EventAttendanceApproval, Long> {
        Optional<EventAttendanceApproval> findByEventParticipantIdAndLectureSessionId(Long participantId, Long sessionId);
        List<EventAttendanceApproval> findByStudentIdOrderByDecidedAtDesc(Long studentId);
        List<EventAttendanceApproval> findByEventParticipantEventIdOrderByDecidedAtDesc(Long eventId);
    }

    interface RefreshTokenRepository extends JpaRepository<RefreshToken, Long> {
        Optional<RefreshToken> findByTokenHash(String tokenHash);
        List<RefreshToken> findByUserIdAndRevokedFalse(Long userId);
    }

    interface NotificationRepository extends JpaRepository<Notification, Long> {
        List<Notification> findByUserIdOrderByCreatedAtDesc(Long userId);
        long countByUserIdAndReadFalse(Long userId);
    }

    interface AuditLogRepository extends JpaRepository<AuditLog, Long> {
        Page<AuditLog> findByInstitutionIdOrderByCreatedAtDesc(Long institutionId, Pageable pageable);
    }

    interface LockJobExecutionRepository extends JpaRepository<LockJobExecution, Long> {
        Optional<LockJobExecution> findByInstitutionIdAndTargetDate(Long institutionId, LocalDate targetDate);
        List<LockJobExecution> findByInstitutionIdOrderByTargetDateDesc(Long institutionId);
    }
}
