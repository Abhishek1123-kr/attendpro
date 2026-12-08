package com.attendpro.entity;

public final class Enums {
    private Enums() {}

    public enum Role {
        ADMIN, FACULTY, CR, STUDENT
    }

    public enum LectureStatus {
        SCHEDULED, OPEN, CLOSED, LOCKED
    }

    public enum AttendanceStatus {
        PRESENT_SCANNED,
        EVENT_APPROVED,
        ABSENT,
        PENDING_REVIEW,
        REJECTED_EVENT_REQUEST
    }

    public enum EventStatus {
        UPCOMING, ACTIVE, COMPLETED, CANCELLED
    }

    public enum ApprovalStatus {
        PENDING_REVIEW, APPROVED, REJECTED
    }

    public enum ApprovalDecision {
        APPROVED, REJECTED
    }

    public enum NotificationCategory {
        ATTENDANCE, EVENT, LOCK, SYSTEM
    }

    public enum MidnightPolicy {
        START_DATE, END_DATE
    }

    public enum LockJobStatus {
        COMPLETED, FAILED
    }
}
