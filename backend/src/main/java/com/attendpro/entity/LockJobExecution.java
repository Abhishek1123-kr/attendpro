package com.attendpro.entity;

import com.attendpro.entity.Enums.LockJobStatus;
import jakarta.persistence.*;
import java.time.Instant;
import java.time.LocalDate;

@Entity
@Table(name = "lock_job_executions")
public class LockJobExecution extends BaseEntity {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "institution_id", nullable = false)
    private Institution institution;

    @Column(name = "target_date", nullable = false)
    private LocalDate targetDate;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 24)
    private LockJobStatus status;

    @Column(name = "sessions_locked", nullable = false)
    private int sessionsLocked = 0;

    @Column(name = "records_locked", nullable = false)
    private int recordsLocked = 0;

    @Column(name = "absentees_marked", nullable = false)
    private int absenteesMarked = 0;

    @Column(name = "executed_at", nullable = false)
    private Instant executedAt = Instant.now();

    @Column(name = "error_message", length = 500)
    private String errorMessage;

    public Long getId() { return id; }
    public Institution getInstitution() { return institution; }
    public void setInstitution(Institution institution) { this.institution = institution; }
    public LocalDate getTargetDate() { return targetDate; }
    public void setTargetDate(LocalDate targetDate) { this.targetDate = targetDate; }
    public LockJobStatus getStatus() { return status; }
    public void setStatus(LockJobStatus status) { this.status = status; }
    public int getSessionsLocked() { return sessionsLocked; }
    public void setSessionsLocked(int sessionsLocked) { this.sessionsLocked = sessionsLocked; }
    public int getRecordsLocked() { return recordsLocked; }
    public void setRecordsLocked(int recordsLocked) { this.recordsLocked = recordsLocked; }
    public int getAbsenteesMarked() { return absenteesMarked; }
    public void setAbsenteesMarked(int absenteesMarked) { this.absenteesMarked = absenteesMarked; }
    public Instant getExecutedAt() { return executedAt; }
    public void setExecutedAt(Instant executedAt) { this.executedAt = executedAt; }
    public String getErrorMessage() { return errorMessage; }
    public void setErrorMessage(String errorMessage) { this.errorMessage = errorMessage; }
}
