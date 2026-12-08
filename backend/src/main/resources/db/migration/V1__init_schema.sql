-- ============================================================================
-- AttendPro MySQL 8 Database Schema - Flyway Migration V1
-- Engine: InnoDB | Charset: utf8mb4
-- ============================================================================

CREATE TABLE institutions (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    code VARCHAR(32) NOT NULL,
    name VARCHAR(200) NOT NULL,
    short_name VARCHAR(64) NOT NULL,
    timezone VARCHAR(64) NOT NULL DEFAULT 'Asia/Kolkata',
    lock_time VARCHAR(8) NOT NULL DEFAULT '23:30:00',
    min_attendance_percentage DECIMAL(5,2) NOT NULL DEFAULT 75.00,
    barcode_regex VARCHAR(255) NOT NULL DEFAULT '^AP-ID-[A-Z0-9-]{4,32}$',
    auto_count_event_as_present BOOLEAN NOT NULL DEFAULT FALSE,
    allow_cr_event_submission BOOLEAN NOT NULL DEFAULT TRUE,
    midnight_spanning_policy VARCHAR(24) NOT NULL DEFAULT 'START_DATE',
    active BOOLEAN NOT NULL DEFAULT TRUE,
    created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
    CONSTRAINT uk_institutions_code UNIQUE (code),
    CONSTRAINT chk_institutions_min_pct CHECK (min_attendance_percentage >= 0 AND min_attendance_percentage <= 100),
    CONSTRAINT chk_institutions_midnight CHECK (midnight_spanning_policy IN ('START_DATE', 'END_DATE'))
);

CREATE TABLE academic_years (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    institution_id BIGINT NOT NULL,
    name VARCHAR(32) NOT NULL,
    start_date DATE NOT NULL,
    end_date DATE NOT NULL,
    is_current BOOLEAN NOT NULL DEFAULT FALSE,
    active BOOLEAN NOT NULL DEFAULT TRUE,
    created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
    CONSTRAINT fk_ay_institution FOREIGN KEY (institution_id) REFERENCES institutions(id),
    CONSTRAINT uk_ay_inst_name UNIQUE (institution_id, name)
);

CREATE TABLE departments (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    institution_id BIGINT NOT NULL,
    code VARCHAR(24) NOT NULL,
    name VARCHAR(150) NOT NULL,
    active BOOLEAN NOT NULL DEFAULT TRUE,
    created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
    CONSTRAINT fk_dept_institution FOREIGN KEY (institution_id) REFERENCES institutions(id),
    CONSTRAINT uk_dept_inst_code UNIQUE (institution_id, code)
);

CREATE TABLE programs (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    institution_id BIGINT NOT NULL,
    department_id BIGINT NOT NULL,
    code VARCHAR(24) NOT NULL,
    name VARCHAR(150) NOT NULL,
    total_semesters INT NOT NULL DEFAULT 8,
    active BOOLEAN NOT NULL DEFAULT TRUE,
    created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
    CONSTRAINT fk_prog_institution FOREIGN KEY (institution_id) REFERENCES institutions(id),
    CONSTRAINT fk_prog_department FOREIGN KEY (department_id) REFERENCES departments(id),
    CONSTRAINT uk_prog_inst_code UNIQUE (institution_id, code)
);

CREATE TABLE users (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    institution_id BIGINT NOT NULL,
    username VARCHAR(80) NOT NULL,
    email VARCHAR(160) NOT NULL,
    password_hash VARCHAR(255) NOT NULL,
    full_name VARCHAR(150) NOT NULL,
    phone VARCHAR(24),
    role VARCHAR(24) NOT NULL,
    active BOOLEAN NOT NULL DEFAULT TRUE,
    last_login_at TIMESTAMP NULL,
    created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
    CONSTRAINT fk_users_institution FOREIGN KEY (institution_id) REFERENCES institutions(id),
    CONSTRAINT uk_users_username UNIQUE (username),
    CONSTRAINT uk_users_email UNIQUE (email),
    CONSTRAINT chk_users_role CHECK (role IN ('ADMIN', 'FACULTY', 'CR', 'STUDENT'))
);

CREATE INDEX idx_users_inst_role ON users(institution_id, role);

CREATE TABLE classes (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    institution_id BIGINT NOT NULL,
    program_id BIGINT NOT NULL,
    academic_year_id BIGINT NOT NULL,
    name VARCHAR(120) NOT NULL,
    semester INT NOT NULL,
    division VARCHAR(16) NOT NULL,
    cr_user_id BIGINT NULL,
    active BOOLEAN NOT NULL DEFAULT TRUE,
    created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
    CONSTRAINT fk_classes_institution FOREIGN KEY (institution_id) REFERENCES institutions(id),
    CONSTRAINT fk_classes_program FOREIGN KEY (program_id) REFERENCES programs(id),
    CONSTRAINT fk_classes_ay FOREIGN KEY (academic_year_id) REFERENCES academic_years(id),
    CONSTRAINT fk_classes_cr_user FOREIGN KEY (cr_user_id) REFERENCES users(id),
    CONSTRAINT uk_classes_scope UNIQUE (institution_id, program_id, academic_year_id, semester, division)
);

CREATE INDEX idx_classes_cr_user ON classes(cr_user_id);

CREATE TABLE students (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    institution_id BIGINT NOT NULL,
    user_id BIGINT NULL,
    class_id BIGINT NOT NULL,
    department_id BIGINT NOT NULL,
    program_id BIGINT NOT NULL,
    enrollment_number VARCHAR(64) NOT NULL,
    roll_number VARCHAR(32) NOT NULL,
    full_name VARCHAR(150) NOT NULL,
    semester INT NOT NULL,
    division VARCHAR(16) NOT NULL,
    photo_url VARCHAR(512),
    barcode_identifier VARCHAR(128) NOT NULL,
    id_card_version INT NOT NULL DEFAULT 1,
    active BOOLEAN NOT NULL DEFAULT TRUE,
    deactivated_reason VARCHAR(255),
    created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
    CONSTRAINT fk_students_institution FOREIGN KEY (institution_id) REFERENCES institutions(id),
    CONSTRAINT fk_students_user FOREIGN KEY (user_id) REFERENCES users(id),
    CONSTRAINT fk_students_class FOREIGN KEY (class_id) REFERENCES classes(id),
    CONSTRAINT fk_students_dept FOREIGN KEY (department_id) REFERENCES departments(id),
    CONSTRAINT fk_students_prog FOREIGN KEY (program_id) REFERENCES programs(id),
    CONSTRAINT uk_students_enrollment UNIQUE (enrollment_number),
    CONSTRAINT uk_students_barcode UNIQUE (barcode_identifier),
    CONSTRAINT uk_students_class_roll UNIQUE (class_id, roll_number),
    CONSTRAINT uk_students_user UNIQUE (user_id)
);

CREATE INDEX idx_students_class_active ON students(class_id, active);
CREATE INDEX idx_students_full_name ON students(full_name);

CREATE TABLE student_id_card_history (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    student_id BIGINT NOT NULL,
    old_barcode_identifier VARCHAR(128) NOT NULL,
    new_barcode_identifier VARCHAR(128) NOT NULL,
    card_version INT NOT NULL,
    reason VARCHAR(255) NOT NULL,
    replaced_by_user_id BIGINT NOT NULL,
    replaced_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
    CONSTRAINT fk_idhist_student FOREIGN KEY (student_id) REFERENCES students(id),
    CONSTRAINT fk_idhist_user FOREIGN KEY (replaced_by_user_id) REFERENCES users(id)
);

CREATE TABLE faculty (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    institution_id BIGINT NOT NULL,
    user_id BIGINT NOT NULL,
    department_id BIGINT NOT NULL,
    employee_code VARCHAR(64) NOT NULL,
    designation VARCHAR(100) NOT NULL,
    active BOOLEAN NOT NULL DEFAULT TRUE,
    created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
    CONSTRAINT fk_faculty_institution FOREIGN KEY (institution_id) REFERENCES institutions(id),
    CONSTRAINT fk_faculty_user FOREIGN KEY (user_id) REFERENCES users(id),
    CONSTRAINT fk_faculty_dept FOREIGN KEY (department_id) REFERENCES departments(id),
    CONSTRAINT uk_faculty_user UNIQUE (user_id),
    CONSTRAINT uk_faculty_emp_code UNIQUE (employee_code)
);

CREATE TABLE subjects (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    institution_id BIGINT NOT NULL,
    department_id BIGINT NOT NULL,
    code VARCHAR(32) NOT NULL,
    name VARCHAR(150) NOT NULL,
    semester INT NOT NULL,
    credits INT NOT NULL DEFAULT 4,
    active BOOLEAN NOT NULL DEFAULT TRUE,
    created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
    CONSTRAINT fk_subjects_institution FOREIGN KEY (institution_id) REFERENCES institutions(id),
    CONSTRAINT fk_subjects_dept FOREIGN KEY (department_id) REFERENCES departments(id),
    CONSTRAINT uk_subjects_inst_code UNIQUE (institution_id, code)
);

CREATE TABLE class_subjects (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    class_id BIGINT NOT NULL,
    subject_id BIGINT NOT NULL,
    faculty_id BIGINT NOT NULL,
    academic_year_id BIGINT NOT NULL,
    active BOOLEAN NOT NULL DEFAULT TRUE,
    created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
    CONSTRAINT fk_cs_class FOREIGN KEY (class_id) REFERENCES classes(id),
    CONSTRAINT fk_cs_subject FOREIGN KEY (subject_id) REFERENCES subjects(id),
    CONSTRAINT fk_cs_faculty FOREIGN KEY (faculty_id) REFERENCES faculty(id),
    CONSTRAINT fk_cs_ay FOREIGN KEY (academic_year_id) REFERENCES academic_years(id),
    CONSTRAINT uk_cs_scope UNIQUE (class_id, subject_id, academic_year_id)
);

CREATE INDEX idx_cs_faculty ON class_subjects(faculty_id);

CREATE TABLE lecture_sessions (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    institution_id BIGINT NOT NULL,
    class_subject_id BIGINT NOT NULL,
    faculty_id BIGINT NOT NULL,
    session_date DATE NOT NULL,
    start_time TIME NOT NULL,
    end_time TIME NOT NULL,
    topic VARCHAR(255),
    status VARCHAR(24) NOT NULL DEFAULT 'OPEN',
    opened_at TIMESTAMP NULL,
    closed_at TIMESTAMP NULL,
    locked_at TIMESTAMP NULL,
    lock_reason VARCHAR(255),
    reopened_by_user_id BIGINT NULL,
    reopened_at TIMESTAMP NULL,
    reopen_reason VARCHAR(500),
    created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
    CONSTRAINT fk_ls_institution FOREIGN KEY (institution_id) REFERENCES institutions(id),
    CONSTRAINT fk_ls_cs FOREIGN KEY (class_subject_id) REFERENCES class_subjects(id),
    CONSTRAINT fk_ls_faculty FOREIGN KEY (faculty_id) REFERENCES faculty(id),
    CONSTRAINT fk_ls_reopened_by FOREIGN KEY (reopened_by_user_id) REFERENCES users(id),
    CONSTRAINT chk_ls_status CHECK (status IN ('SCHEDULED', 'OPEN', 'CLOSED', 'LOCKED'))
);

CREATE INDEX idx_ls_date_status ON lecture_sessions(institution_id, session_date, status);
CREATE INDEX idx_ls_cs_date ON lecture_sessions(class_subject_id, session_date);

CREATE TABLE attendance_records (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    lecture_session_id BIGINT NOT NULL,
    student_id BIGINT NOT NULL,
    status VARCHAR(32) NOT NULL,
    idempotency_key VARCHAR(128) NOT NULL,
    scanned_by_user_id BIGINT NULL,
    scanned_at TIMESTAMP NULL,
    barcode_used VARCHAR(128),
    device_info VARCHAR(255),
    remarks VARCHAR(500),
    locked BOOLEAN NOT NULL DEFAULT FALSE,
    locked_at TIMESTAMP NULL,
    corrected_by_user_id BIGINT NULL,
    correction_reason VARCHAR(500),
    corrected_at TIMESTAMP NULL,
    created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
    CONSTRAINT fk_ar_session FOREIGN KEY (lecture_session_id) REFERENCES lecture_sessions(id),
    CONSTRAINT fk_ar_student FOREIGN KEY (student_id) REFERENCES students(id),
    CONSTRAINT fk_ar_scanned_by FOREIGN KEY (scanned_by_user_id) REFERENCES users(id),
    CONSTRAINT fk_ar_corrected_by FOREIGN KEY (corrected_by_user_id) REFERENCES users(id),
    CONSTRAINT uk_ar_session_student UNIQUE (lecture_session_id, student_id),
    CONSTRAINT uk_ar_idempotency UNIQUE (idempotency_key),
    CONSTRAINT chk_ar_status CHECK (status IN ('PRESENT_SCANNED', 'EVENT_APPROVED', 'ABSENT', 'PENDING_REVIEW', 'REJECTED_EVENT_REQUEST'))
);

CREATE INDEX idx_ar_student_status ON attendance_records(student_id, status);
CREATE INDEX idx_ar_session_status ON attendance_records(lecture_session_id, status);

CREATE TABLE events (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    institution_id BIGINT NOT NULL,
    name VARCHAR(200) NOT NULL,
    description TEXT,
    organizer VARCHAR(160) NOT NULL,
    venue VARCHAR(160) NOT NULL,
    event_date DATE NOT NULL,
    start_time TIME NOT NULL,
    end_time TIME NOT NULL,
    created_by_user_id BIGINT NOT NULL,
    status VARCHAR(24) NOT NULL DEFAULT 'ACTIVE',
    created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
    CONSTRAINT fk_events_institution FOREIGN KEY (institution_id) REFERENCES institutions(id),
    CONSTRAINT fk_events_created_by FOREIGN KEY (created_by_user_id) REFERENCES users(id),
    CONSTRAINT chk_events_status CHECK (status IN ('UPCOMING', 'ACTIVE', 'COMPLETED', 'CANCELLED'))
);

CREATE INDEX idx_events_date ON events(institution_id, event_date);

CREATE TABLE event_participants (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    event_id BIGINT NOT NULL,
    student_id BIGINT NOT NULL,
    submitted_by_user_id BIGINT NOT NULL,
    approval_status VARCHAR(32) NOT NULL DEFAULT 'PENDING_REVIEW',
    remarks VARCHAR(500),
    created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
    CONSTRAINT fk_ep_event FOREIGN KEY (event_id) REFERENCES events(id),
    CONSTRAINT fk_ep_student FOREIGN KEY (student_id) REFERENCES students(id),
    CONSTRAINT fk_ep_submitted_by FOREIGN KEY (submitted_by_user_id) REFERENCES users(id),
    CONSTRAINT uk_ep_event_student UNIQUE (event_id, student_id),
    CONSTRAINT chk_ep_status CHECK (approval_status IN ('PENDING_REVIEW', 'APPROVED', 'REJECTED'))
);

CREATE INDEX idx_ep_status ON event_participants(event_id, approval_status);

CREATE TABLE event_attendance_approvals (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    event_participant_id BIGINT NOT NULL,
    lecture_session_id BIGINT NOT NULL,
    student_id BIGINT NOT NULL,
    faculty_id BIGINT NOT NULL,
    decision VARCHAR(24) NOT NULL,
    reason VARCHAR(500) NOT NULL,
    decided_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
    CONSTRAINT fk_eaa_participant FOREIGN KEY (event_participant_id) REFERENCES event_participants(id),
    CONSTRAINT fk_eaa_session FOREIGN KEY (lecture_session_id) REFERENCES lecture_sessions(id),
    CONSTRAINT fk_eaa_student FOREIGN KEY (student_id) REFERENCES students(id),
    CONSTRAINT fk_eaa_faculty FOREIGN KEY (faculty_id) REFERENCES faculty(id),
    CONSTRAINT uk_eaa_part_session UNIQUE (event_participant_id, lecture_session_id),
    CONSTRAINT chk_eaa_decision CHECK (decision IN ('APPROVED', 'REJECTED'))
);

CREATE TABLE refresh_tokens (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    user_id BIGINT NOT NULL,
    token_hash VARCHAR(128) NOT NULL,
    expires_at TIMESTAMP NOT NULL,
    revoked BOOLEAN NOT NULL DEFAULT FALSE,
    revoked_at TIMESTAMP NULL,
    device_info VARCHAR(255),
    created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
    CONSTRAINT fk_rt_user FOREIGN KEY (user_id) REFERENCES users(id),
    CONSTRAINT uk_rt_token_hash UNIQUE (token_hash)
);

CREATE INDEX idx_rt_user_revoked ON refresh_tokens(user_id, revoked);

CREATE TABLE notifications (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    user_id BIGINT NOT NULL,
    title VARCHAR(180) NOT NULL,
    message VARCHAR(1000) NOT NULL,
    category VARCHAR(32) NOT NULL DEFAULT 'SYSTEM',
    reference_type VARCHAR(64),
    reference_id BIGINT NULL,
    is_read BOOLEAN NOT NULL DEFAULT FALSE,
    read_at TIMESTAMP NULL,
    created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
    CONSTRAINT fk_notif_user FOREIGN KEY (user_id) REFERENCES users(id),
    CONSTRAINT chk_notif_cat CHECK (category IN ('ATTENDANCE', 'EVENT', 'LOCK', 'SYSTEM'))
);

CREATE INDEX idx_notif_user_read ON notifications(user_id, is_read, created_at);

CREATE TABLE audit_logs (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    institution_id BIGINT NOT NULL,
    actor_user_id BIGINT NULL,
    actor_role VARCHAR(32) NOT NULL,
    action_type VARCHAR(64) NOT NULL,
    entity_type VARCHAR(64) NOT NULL,
    entity_id BIGINT NULL,
    reason VARCHAR(500),
    previous_state TEXT,
    new_state TEXT,
    ip_address VARCHAR(64),
    created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
    CONSTRAINT fk_audit_institution FOREIGN KEY (institution_id) REFERENCES institutions(id),
    CONSTRAINT fk_audit_actor FOREIGN KEY (actor_user_id) REFERENCES users(id)
);

CREATE INDEX idx_audit_entity ON audit_logs(entity_type, entity_id);
CREATE INDEX idx_audit_created ON audit_logs(institution_id, created_at);

CREATE TABLE lock_job_executions (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    institution_id BIGINT NOT NULL,
    target_date DATE NOT NULL,
    status VARCHAR(24) NOT NULL,
    sessions_locked INT NOT NULL DEFAULT 0,
    records_locked INT NOT NULL DEFAULT 0,
    absentees_marked INT NOT NULL DEFAULT 0,
    executed_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    error_message VARCHAR(500),
    created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
    CONSTRAINT fk_lje_institution FOREIGN KEY (institution_id) REFERENCES institutions(id),
    CONSTRAINT uk_lje_inst_date UNIQUE (institution_id, target_date),
    CONSTRAINT chk_lje_status CHECK (status IN ('COMPLETED', 'FAILED'))
);
