package com.attendpro.entity;

import jakarta.persistence.*;

@Entity
@Table(name = "classes")
public class Classroom extends BaseEntity {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "institution_id", nullable = false)
    private Institution institution;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "program_id", nullable = false)
    private Program program;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "academic_year_id", nullable = false)
    private AcademicYear academicYear;

    @Column(nullable = false, length = 120)
    private String name;

    @Column(nullable = false)
    private int semester;

    @Column(nullable = false, length = 16)
    private String division;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "cr_user_id")
    private User crUser;

    @Column(nullable = false)
    private boolean active = true;

    public Long getId() { return id; }
    public Institution getInstitution() { return institution; }
    public void setInstitution(Institution institution) { this.institution = institution; }
    public Program getProgram() { return program; }
    public void setProgram(Program program) { this.program = program; }
    public AcademicYear getAcademicYear() { return academicYear; }
    public void setAcademicYear(AcademicYear academicYear) { this.academicYear = academicYear; }
    public String getName() { return name; }
    public void setName(String name) { this.name = name; }
    public int getSemester() { return semester; }
    public void setSemester(int semester) { this.semester = semester; }
    public String getDivision() { return division; }
    public void setDivision(String division) { this.division = division; }
    public User getCrUser() { return crUser; }
    public void setCrUser(User crUser) { this.crUser = crUser; }
    public boolean isActive() { return active; }
    public void setActive(boolean active) { this.active = active; }
}
