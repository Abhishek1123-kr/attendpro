# AttendPro Database Schema (MySQL 8)

## Overview
AttendPro uses a normalized **MySQL 8 (InnoDB, utf8mb4)** relational schema managed through **Flyway** (`backend/src/main/resources/db/migration/V1__init_schema.sql`).

### Key Constraints & Guarantees
- **Unique Enrollment**: `students.enrollment_number` is globally unique (`uk_students_enrollment`).
- **Unique Opaque Barcode**: `students.barcode_identifier` is globally unique (`uk_students_barcode`).
- **Unique Roll Number Scope**: `students(class_id, roll_number)` prevents duplicate roll numbers inside a class/division (`uk_students_class_roll`).
- **One Attendance Record Per Lecture**: `attendance_records(lecture_session_id, student_id)` (`uk_ar_session_student`) guarantees a student can never have duplicate attendance rows in a session.
- **Idempotency**: `attendance_records.idempotency_key` (`uk_ar_idempotency`) prevents duplicate submission from retries or offline sync replays.
- **Idempotent Locking**: `lock_job_executions(institution_id, target_date)` (`uk_lje_inst_date`) prevents duplicate 11:30 PM locking runs.
- **Soft Deactivation**: `students.active`, `users.active`, `faculty.active`, and `classes.active` preserve historical attendance integrity.

## Entity Relationship Diagram

```mermaid
erDiagram
    institutions ||--o{ academic_years : has
    institutions ||--o{ departments : has
    institutions ||--o{ programs : has
    institutions ||--o{ users : has
    departments ||--o{ programs : offers
    departments ||--o{ subjects : owns
    departments ||--o{ faculty : employs
    programs ||--o{ classes : structures
    academic_years ||--o{ classes : scopes
    users ||--o| faculty : links
    users ||--o| students : links
    users ||--o{ classes : assigned_cr
    classes ||--o{ students : enrolls
    classes ||--o{ class_subjects : schedules
    subjects ||--o{ class_subjects : taught_in
    faculty ||--o{ class_subjects : teaches
    class_subjects ||--o{ lecture_sessions : conducts
    lecture_sessions ||--o{ attendance_records : records
    students ||--o{ attendance_records : receives
    students ||--o{ student_id_card_history : replaces_id
    events ||--o{ event_participants : includes
    students ||--o{ event_participants : participates
    event_participants ||--o{ event_attendance_approvals : evaluated_for
    lecture_sessions ||--o{ event_attendance_approvals : excuses
    users ||--o{ refresh_tokens : holds
    users ||--o{ notifications : receives
    institutions ||--o{ audit_logs : records
    institutions ||--o{ lock_job_executions : tracks
```

## Tables Summary

| # | Table | Purpose | Key Constraints |
|---|-------|---------|-----------------|
| 1 | `institutions` | College config, timezone (`Asia/Kolkata`), 23:30 lock time, threshold %, barcode regex | `UNIQUE(code)` |
| 2 | `academic_years` | Academic calendar years | `UNIQUE(institution_id, name)` |
| 3 | `departments` | Academic departments | `UNIQUE(institution_id, code)` |
| 4 | `programs` | Degree programs (e.g., B.Tech CSE) | `UNIQUE(institution_id, code)` |
| 5 | `classes` | Class/Semester/Division & assigned CR | `UNIQUE(institution_id, program_id, academic_year_id, semester, division)` |
| 6 | `users` | Auth principals (`ADMIN`, `FACULTY`, `CR`, `STUDENT`) with BCrypt hashes | `UNIQUE(username)`, `UNIQUE(email)` |
| 7 | `students` | Student profile, enrollment, roll number, opaque barcode token, card version | `UNIQUE(enrollment_number)`, `UNIQUE(barcode_identifier)`, `UNIQUE(class_id, roll_number)` |
| 8 | `faculty` | Faculty employee profile | `UNIQUE(user_id)`, `UNIQUE(employee_code)` |
| 9 | `subjects` | Course subjects | `UNIQUE(institution_id, code)` |
| 10 | `class_subjects` | Faculty-subject-class mapping | `UNIQUE(class_id, subject_id, academic_year_id)` |
| 11 | `lecture_sessions` | Lecture metadata, status (`SCHEDULED`, `OPEN`, `CLOSED`, `LOCKED`), reopen metadata | `INDEX(institution_id, session_date, status)` |
| 12 | `attendance_records` | Attendance state (`PRESENT_SCANNED`, `EVENT_APPROVED`, `ABSENT`, `PENDING_REVIEW`, `REJECTED_EVENT_REQUEST`) | `UNIQUE(lecture_session_id, student_id)`, `UNIQUE(idempotency_key)` |
| 13 | `events` | College workshops, competitions, seminars | `INDEX(institution_id, event_date)` |
| 14 | `event_participants` | Event participant submissions & approval status | `UNIQUE(event_id, student_id)` |
| 15 | `event_attendance_approvals` | Faculty approval/rejection with mandatory reason linked to a lecture session | `UNIQUE(event_participant_id, lecture_session_id)` |
| 16 | `refresh_tokens` | Hashed JWT refresh tokens & revocation state | `UNIQUE(token_hash)` |
| 17 | `notifications` | User notifications for attendance, events, locks | `INDEX(user_id, is_read, created_at)` |
| 18 | `audit_logs` | Immutable audit trail for reopenings, ID replacements, manual edits, locks | `INDEX(entity_type, entity_id)` |
| 19 | `student_id_card_history` | Lost/damaged ID card replacement history | `FK(student_id)` |
| 20 | `lock_job_executions` | Idempotent daily 11:30 PM lock job execution records | `UNIQUE(institution_id, target_date)` |
