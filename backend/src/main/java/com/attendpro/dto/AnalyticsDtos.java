package com.attendpro.dto;

import java.util.List;

public final class AnalyticsDtos {
    private AnalyticsDtos() {}

    public record SubjectAttendanceBreakdown(
        Long subjectId,
        String subjectCode,
        String subjectName,
        long totalSessions,
        long presentScannedCount,
        long eventApprovedCount,
        long absentCount,
        double classroomAttendancePercentage,
        double combinedEffectivePercentage
    ) {}

    public record MonthlyAttendanceTrend(
        String month,
        long totalRecords,
        long presentScannedCount,
        long eventApprovedCount,
        long absentCount,
        double percentage
    ) {}

    public record StudentRiskEntry(
        Long studentId,
        String fullName,
        String enrollmentNumber,
        String rollNumber,
        String className,
        long totalLectures,
        long presentScannedCount,
        long eventApprovedCount,
        double attendancePercentage
    ) {}

    public record AnalyticsDashboardResponse(
        double configuredMinThreshold,
        boolean autoCountEventAsPresent,
        long totalSessions,
        long totalRecords,
        long presentScannedCount,
        long eventApprovedCount,
        long absentCount,
        double overallClassroomPercentage,
        double overallEffectivePercentage,
        List<SubjectAttendanceBreakdown> subjectBreakdown,
        List<MonthlyAttendanceTrend> monthlyTrends,
        List<StudentRiskEntry> studentsBelowThreshold
    ) {}
}
