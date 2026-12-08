package com.attendpro.entity;

import jakarta.persistence.*;

@Entity
@Table(name = "students")
public class Student extends BaseEntity {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "institution_id", nullable = false)
    private Institution institution;

    @OneToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "user_id")
    private User user;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "class_id", nullable = false)
    private Classroom classroom;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "department_id", nullable = false)
    private Department department;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "program_id", nullable = false)
    private Program program;

    @Column(name = "enrollment_number", nullable = false, unique = true, length = 64)
    private String enrollmentNumber;

    @Column(name = "roll_number", nullable = false, length = 32)
    private String rollNumber;

    @Column(name = "full_name", nullable = false, length = 150)
    private String fullName;

    @Column(nullable = false)
    private int semester;

    @Column(nullable = false, length = 16)
    private String division;

    @Column(name = "photo_url", length = 512)
    private String photoUrl;

    @Column(name = "barcode_identifier", nullable = false, unique = true, length = 128)
    private String barcodeIdentifier;

    @Column(name = "id_card_version", nullable = false)
    private int idCardVersion = 1;

    @Column(nullable = false)
    private boolean active = true;

    @Column(name = "deactivated_reason", length = 255)
    private String deactivatedReason;

    public Long getId() { return id; }
    public Institution getInstitution() { return institution; }
    public void setInstitution(Institution institution) { this.institution = institution; }
    public User getUser() { return user; }
    public void setUser(User user) { this.user = user; }
    public Classroom getClassroom() { return classroom; }
    public void setClassroom(Classroom classroom) { this.classroom = classroom; }
    public Department getDepartment() { return department; }
    public void setDepartment(Department department) { this.department = department; }
    public Program getProgram() { return program; }
    public void setProgram(Program program) { this.program = program; }
    public String getEnrollmentNumber() { return enrollmentNumber; }
    public void setEnrollmentNumber(String enrollmentNumber) { this.enrollmentNumber = enrollmentNumber; }
    public String getRollNumber() { return rollNumber; }
    public void setRollNumber(String rollNumber) { this.rollNumber = rollNumber; }
    public String getFullName() { return fullName; }
    public void setFullName(String fullName) { this.fullName = fullName; }
    public int getSemester() { return semester; }
    public void setSemester(int semester) { this.semester = semester; }
    public String getDivision() { return division; }
    public void setDivision(String division) { this.division = division; }
    public String getPhotoUrl() { return photoUrl; }
    public void setPhotoUrl(String photoUrl) { this.photoUrl = photoUrl; }
    public String getBarcodeIdentifier() { return barcodeIdentifier; }
    public void setBarcodeIdentifier(String barcodeIdentifier) { this.barcodeIdentifier = barcodeIdentifier; }
    public int getIdCardVersion() { return idCardVersion; }
    public void setIdCardVersion(int idCardVersion) { this.idCardVersion = idCardVersion; }
    public boolean isActive() { return active; }
    public void setActive(boolean active) { this.active = active; }
    public String getDeactivatedReason() { return deactivatedReason; }
    public void setDeactivatedReason(String deactivatedReason) { this.deactivatedReason = deactivatedReason; }
}
