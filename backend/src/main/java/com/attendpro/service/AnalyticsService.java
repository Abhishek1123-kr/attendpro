package com.attendpro.service;

import com.attendpro.dto.AnalyticsDtos.*;
import com.attendpro.entity.*;
import com.attendpro.entity.Enums.AttendanceStatus;
import com.attendpro.entity.Enums.Role;
import com.attendpro.exception.ApiException;
import com.attendpro.repository.AttendanceRepositories.AttendanceRecordRepository;
import com.attendpro.repository.AttendanceRepositories.LectureSessionRepository;
import com.attendpro.repository.CoreRepositories.InstitutionRepository;
import com.attendpro.repository.StudentRepository;
import com.attendpro.security.UserPrincipal;
import java.time.format.DateTimeFormatter;
import java.util.*;
import java.util.stream.Collectors;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class AnalyticsService {

    private final InstitutionRepository institutionRepository;
    private final LectureSessionRepository sessionRepository;
    private final AttendanceRecordRepository recordRepository;
    private final StudentRepository studentRepository;

    public AnalyticsService(
        InstitutionRepository institutionRepository,
        LectureSessionRepository sessionRepository,
        AttendanceRecordRepository recordRepository,
        StudentRepository studentRepository
    ) {
        this.institutionRepository = institutionRepository;
        this.sessionRepository = sessionRepository;
        this.recordRepository = recordRepository;
        this.studentRepository = studentRepository;
    }

    @Transactional(readOnly = true)
    public AnalyticsDashboardResponse getDashboardAnalytics(UserPrincipal actor, Long classId, Long studentId) {
        Institution inst = institutionRepository.findById(actor.getInstitutionId())
            .orElseThrow(() -> ApiException.notFound("INSTITUTION_NOT_FOUND", "Institution not found"));

        Long effectiveStudentId = studentId;
        if (actor.getRole() == Role.STUDENT) {
            Student own = studentRepository.findByUserId(actor.getUserId())
                .orElseThrow(() -> ApiException.notFound("STUDENT_NOT_FOUND", "Student profile not found"));
            effectiveStudentId = own.getId();
        }

        List<AttendanceRecord> records = recordRepository.findHistory(
            inst.getId(), effectiveStudentId, classId, null, null, null
        );
        List<LectureSession> sessions = classId != null
            ? sessionRepository.findByClassSubjectClassroomIdOrderBySessionDateDescStartTimeDesc(classId)
            : sessionRepository.findByInstitutionIdOrderBySessionDateDescStartTimeDesc(inst.getId());

        long present = records.stream().filter(r -> r.getStatus() == AttendanceStatus.PRESENT_SCANNED).count();
        long eventApp = records.stream().filter(r -> r.getStatus() == AttendanceStatus.EVENT_APPROVED).count();
        long absent = records.stream().filter(r -> r.getStatus() == AttendanceStatus.ABSENT || r.getStatus() == AttendanceStatus.REJECTED_EVENT_REQUEST).count();
        long totalRecords = records.size();

        double classroomPct = percentage(present, totalRecords);
        double effectivePct = percentage(inst.isAutoCountEventAsPresent() ? (present + eventApp) : present, totalRecords);

        // Subject-wise breakdown
        Map<Long, List<AttendanceRecord>> bySubject = records.stream()
            .collect(Collectors.groupingBy(r -> r.getLectureSession().getClassSubject().getSubject().getId()));
        List<SubjectAttendanceBreakdown> subjectList = bySubject.entrySet().stream().map(e -> {
            List<AttendanceRecord> list = e.getValue();
            Subject subj = list.get(0).getLectureSession().getClassSubject().getSubject();
            long sPres = list.stream().filter(r -> r.getStatus() == AttendanceStatus.PRESENT_SCANNED).count();
            long sEvt = list.stream().filter(r -> r.getStatus() == AttendanceStatus.EVENT_APPROVED).count();
            long sAbs = list.stream().filter(r -> r.getStatus() == AttendanceStatus.ABSENT || r.getStatus() == AttendanceStatus.REJECTED_EVENT_REQUEST).count();
            long sessCount = list.stream().map(r -> r.getLectureSession().getId()).distinct().count();
            return new SubjectAttendanceBreakdown(
                subj.getId(), subj.getCode(), subj.getName(), sessCount,
                sPres, sEvt, sAbs,
                percentage(sPres, list.size()),
                percentage(sPres + sEvt, list.size())
            );
        }).sorted(Comparator.comparing(SubjectAttendanceBreakdown::subjectCode)).toList();

        // Monthly trend
        DateTimeFormatter ym = DateTimeFormatter.ofPattern("yyyy-MM");
        Map<String, List<AttendanceRecord>> byMonth = records.stream()
            .collect(Collectors.groupingBy(r -> r.getLectureSession().getSessionDate().format(ym)));
        List<MonthlyAttendanceTrend> monthly = byMonth.entrySet().stream()
            .sorted(Map.Entry.comparingByKey())
            .map(e -> {
                List<AttendanceRecord> list = e.getValue();
                long mPres = list.stream().filter(r -> r.getStatus() == AttendanceStatus.PRESENT_SCANNED).count();
                long mEvt = list.stream().filter(r -> r.getStatus() == AttendanceStatus.EVENT_APPROVED).count();
                long mAbs = list.stream().filter(r -> r.getStatus() == AttendanceStatus.ABSENT || r.getStatus() == AttendanceStatus.REJECTED_EVENT_REQUEST).count();
                long num = inst.isAutoCountEventAsPresent() ? (mPres + mEvt) : mPres;
                return new MonthlyAttendanceTrend(e.getKey(), list.size(), mPres, mEvt, mAbs, percentage(num, list.size()));
            }).toList();

        // Students below configured threshold
        double threshold = inst.getMinAttendancePercentage().doubleValue();
        List<Student> studentsToCheck = effectiveStudentId != null
            ? studentRepository.findById(effectiveStudentId).map(List::of).orElse(List.of())
            : (classId != null
                ? studentRepository.findByClassroomIdAndActiveTrueOrderByRollNumberAsc(classId)
                : studentRepository.findByInstitutionIdAndActiveTrueOrderByRollNumberAsc(inst.getId()));

        List<StudentRiskEntry> belowThreshold = new ArrayList<>();
        for (Student s : studentsToCheck) {
            List<AttendanceRecord> sRecs = recordRepository.findByStudentIdOrderByLectureSessionSessionDateDescCreatedAtDesc(s.getId());
            if (sRecs.isEmpty()) continue;
            long sp = sRecs.stream().filter(r -> r.getStatus() == AttendanceStatus.PRESENT_SCANNED).count();
            long se = sRecs.stream().filter(r -> r.getStatus() == AttendanceStatus.EVENT_APPROVED).count();
            double pct = percentage(inst.isAutoCountEventAsPresent() ? (sp + se) : sp, sRecs.size());
            if (pct < threshold) {
                belowThreshold.add(new StudentRiskEntry(
                    s.getId(), s.getFullName(), s.getEnrollmentNumber(), s.getRollNumber(),
                    s.getClassroom().getName() + " " + s.getDivision(),
                    sRecs.size(), sp, se, pct
                ));
            }
        }
        belowThreshold.sort(Comparator.comparingDouble(StudentRiskEntry::attendancePercentage));

        return new AnalyticsDashboardResponse(
            threshold,
            inst.isAutoCountEventAsPresent(),
            sessions.size(),
            totalRecords,
            present,
            eventApp,
            absent,
            classroomPct,
            effectivePct,
            subjectList,
            monthly,
            belowThreshold
        );
    }

    private double percentage(long numerator, long total) {
        if (total <= 0) return 0.0;
        return Math.round((numerator * 10000.0) / total) / 100.0;
    }
}
