package com.attendpro.entity;

import com.attendpro.entity.Enums.MidnightPolicy;
import jakarta.persistence.*;
import java.math.BigDecimal;

@Entity
@Table(name = "institutions")
public class Institution extends BaseEntity {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false, unique = true, length = 32)
    private String code;

    @Column(nullable = false, length = 200)
    private String name;

    @Column(name = "short_name", nullable = false, length = 64)
    private String shortName;

    @Column(nullable = false, length = 64)
    private String timezone = "Asia/Kolkata";

    @Column(name = "lock_time", nullable = false, length = 8)
    private String lockTime = "23:30:00";

    @Column(name = "min_attendance_percentage", nullable = false, precision = 5, scale = 2)
    private BigDecimal minAttendancePercentage = new BigDecimal("75.00");

    @Column(name = "barcode_regex", nullable = false, length = 255)
    private String barcodeRegex = "^AP-ID-[A-Z0-9-]{4,32}$";

    @Column(name = "auto_count_event_as_present", nullable = false)
    private boolean autoCountEventAsPresent = false;

    @Column(name = "allow_cr_event_submission", nullable = false)
    private boolean allowCrEventSubmission = true;

    @Enumerated(EnumType.STRING)
    @Column(name = "midnight_spanning_policy", nullable = false, length = 24)
    private MidnightPolicy midnightSpanningPolicy = MidnightPolicy.START_DATE;

    @Column(nullable = false)
    private boolean active = true;

    public Long getId() { return id; }
    public String getCode() { return code; }
    public void setCode(String code) { this.code = code; }
    public String getName() { return name; }
    public void setName(String name) { this.name = name; }
    public String getShortName() { return shortName; }
    public void setShortName(String shortName) { this.shortName = shortName; }
    public String getTimezone() { return timezone; }
    public void setTimezone(String timezone) { this.timezone = timezone; }
    public String getLockTime() { return lockTime; }
    public void setLockTime(String lockTime) { this.lockTime = lockTime; }
    public BigDecimal getMinAttendancePercentage() { return minAttendancePercentage; }
    public void setMinAttendancePercentage(BigDecimal minAttendancePercentage) { this.minAttendancePercentage = minAttendancePercentage; }
    public String getBarcodeRegex() { return barcodeRegex; }
    public void setBarcodeRegex(String barcodeRegex) { this.barcodeRegex = barcodeRegex; }
    public boolean isAutoCountEventAsPresent() { return autoCountEventAsPresent; }
    public void setAutoCountEventAsPresent(boolean autoCountEventAsPresent) { this.autoCountEventAsPresent = autoCountEventAsPresent; }
    public boolean isAllowCrEventSubmission() { return allowCrEventSubmission; }
    public void setAllowCrEventSubmission(boolean allowCrEventSubmission) { this.allowCrEventSubmission = allowCrEventSubmission; }
    public MidnightPolicy getMidnightSpanningPolicy() { return midnightSpanningPolicy; }
    public void setMidnightSpanningPolicy(MidnightPolicy midnightSpanningPolicy) { this.midnightSpanningPolicy = midnightSpanningPolicy; }
    public boolean isActive() { return active; }
    public void setActive(boolean active) { this.active = active; }
}
