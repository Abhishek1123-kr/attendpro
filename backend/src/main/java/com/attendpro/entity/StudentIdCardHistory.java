package com.attendpro.entity;

import jakarta.persistence.*;
import java.time.Instant;

@Entity
@Table(name = "student_id_card_history")
public class StudentIdCardHistory extends BaseEntity {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "student_id", nullable = false)
    private Student student;

    @Column(name = "old_barcode_identifier", nullable = false, length = 128)
    private String oldBarcodeIdentifier;

    @Column(name = "new_barcode_identifier", nullable = false, length = 128)
    private String newBarcodeIdentifier;

    @Column(name = "card_version", nullable = false)
    private int cardVersion;

    @Column(nullable = false, length = 255)
    private String reason;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "replaced_by_user_id", nullable = false)
    private User replacedByUser;

    @Column(name = "replaced_at", nullable = false)
    private Instant replacedAt = Instant.now();

    public Long getId() { return id; }
    public Student getStudent() { return student; }
    public void setStudent(Student student) { this.student = student; }
    public String getOldBarcodeIdentifier() { return oldBarcodeIdentifier; }
    public void setOldBarcodeIdentifier(String oldBarcodeIdentifier) { this.oldBarcodeIdentifier = oldBarcodeIdentifier; }
    public String getNewBarcodeIdentifier() { return newBarcodeIdentifier; }
    public void setNewBarcodeIdentifier(String newBarcodeIdentifier) { this.newBarcodeIdentifier = newBarcodeIdentifier; }
    public int getCardVersion() { return cardVersion; }
    public void setCardVersion(int cardVersion) { this.cardVersion = cardVersion; }
    public String getReason() { return reason; }
    public void setReason(String reason) { this.reason = reason; }
    public User getReplacedByUser() { return replacedByUser; }
    public void setReplacedByUser(User replacedByUser) { this.replacedByUser = replacedByUser; }
    public Instant getReplacedAt() { return replacedAt; }
    public void setReplacedAt(Instant replacedAt) { this.replacedAt = replacedAt; }
}
