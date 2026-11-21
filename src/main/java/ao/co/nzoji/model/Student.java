package ao.co.nzoji.model;

import jakarta.persistence.*;
import java.time.LocalDate;
import java.time.LocalDateTime;

@Entity
@Table(name = "students")
public class Student {

    @Id
    private Long id;

    // Relação com a conta do utilizador
    @OneToOne(fetch = FetchType.LAZY, optional = false)
    @MapsId
    @JoinColumn(name = "user_id")
    private User user;

    // DADOS PESSOAIS
    private String profileImagePath;
    private String phone;
    private LocalDate birthDate;
    private String municipality;

    // DADOS ACADÉMICOS
    @Column(unique = true, length = 50)
    private String studentNumber;

    @ManyToOne(fetch = FetchType.LAZY) @JoinColumn(name = "course_id")
    private Course academicCourse;
    public Course getAcademicCourse() { return academicCourse; }
    public void setAcademicCourse(Course value) { academicCourse=value; }
    private String course;
    private String department;
    private Integer academicYear;
    private String academicPeriod;
    private String studyShift;

    // DADOS PROFISSIONAIS
    @Column(length = 2000)
    private String skills;

    @Column(length = 1000)
    private String areasOfInterest;

    private String availability;
    private String linkedinUrl;
    private String githubUrl;

    // DOCUMENTOS
    private String cvPath;
    private String enrollmentProofPath;
    private String additionalDocumentPath;

    // VALIDAÇÃO PELA EXTENSÃO
    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    private ProfileStatus status =
            ProfileStatus.INCOMPLETE;

    @Column(length = 1000)
    private String rejectionReason;

    private LocalDateTime submittedAt;
    private LocalDateTime reviewedAt;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "reviewed_by")
    private User reviewedBy;

    // PERMISSÃO PARA NOVA CANDIDATURA
    @Column(nullable = false)
    private boolean reapplicationAuthorized = false;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "reapplication_authorized_by")
    private User reapplicationAuthorizedBy;

    private LocalDateTime reapplicationAuthorizedAt;

    @Column(length = 1000)
    private String reapplicationReason;

    // AUDITORIA
    @Column(nullable = false, updatable = false)
    private LocalDateTime createdAt;

    private LocalDateTime updatedAt;

    @PrePersist
    protected void onCreate() {
        createdAt = LocalDateTime.now();
        updatedAt = createdAt;
    }

    @PreUpdate
    protected void onUpdate() {
        updatedAt = LocalDateTime.now();
    }

    public Student() {}

    public Long getId() { return id; }

    public User getUser() { return user; }
    public void setUser(User v) { user = v; }

    public String getProfileImagePath() { return profileImagePath; }
    public void setProfileImagePath(String v) { profileImagePath = v; }

    public String getPhone() { return phone; }
    public void setPhone(String v) { phone = v; }

    public LocalDate getBirthDate() { return birthDate; }
    public void setBirthDate(LocalDate v) { birthDate = v; }

    public String getMunicipality() { return municipality; }
    public void setMunicipality(String v) { municipality = v; }

    public String getStudentNumber() { return studentNumber; }
    public void setStudentNumber(String v) { studentNumber = v; }

    public String getCourse() { return academicCourse == null ? course : academicCourse.getName(); }
    public void setCourse(String v) { course = v; }

    public String getDepartment() { return academicCourse == null ? department : academicCourse.getDepartment().getName(); }
    public void setDepartment(String v) { department = v; }

    public Integer getAcademicYear() { return academicYear; }
    public void setAcademicYear(Integer v) { academicYear = v; }

    public String getAcademicPeriod() { return academicPeriod; }
    public void setAcademicPeriod(String v) { academicPeriod = v; }

    public String getStudyShift() { return studyShift; }
    public void setStudyShift(String v) { studyShift = v; }

    public String getSkills() { return skills; }
    public void setSkills(String v) { skills = v; }

    public String getAreasOfInterest() { return areasOfInterest; }
    public void setAreasOfInterest(String v) { areasOfInterest = v; }

    public String getAvailability() { return availability; }
    public void setAvailability(String v) { availability = v; }

    public String getLinkedinUrl() { return linkedinUrl; }
    public void setLinkedinUrl(String v) { linkedinUrl = v; }

    public String getGithubUrl() { return githubUrl; }
    public void setGithubUrl(String v) { githubUrl = v; }

    public String getCvPath() { return cvPath; }
    public void setCvPath(String v) { cvPath = v; }

    public String getEnrollmentProofPath() { return enrollmentProofPath; }
    public void setEnrollmentProofPath(String v) { enrollmentProofPath = v; }

    public String getAdditionalDocumentPath() { return additionalDocumentPath; }
    public void setAdditionalDocumentPath(String v) { additionalDocumentPath = v; }

    public ProfileStatus getStatus() { return status; }
    public void setStatus(ProfileStatus v) { status = v; }

    public String getRejectionReason() { return rejectionReason; }
    public void setRejectionReason(String v) { rejectionReason = v; }

    public LocalDateTime getSubmittedAt() { return submittedAt; }
    public void setSubmittedAt(LocalDateTime v) { submittedAt = v; }

    public LocalDateTime getReviewedAt() { return reviewedAt; }
    public void setReviewedAt(LocalDateTime v) { reviewedAt = v; }

    public User getReviewedBy() { return reviewedBy; }
    public void setReviewedBy(User v) { reviewedBy = v; }

    public boolean isReapplicationAuthorized() {
        return reapplicationAuthorized;
    }

    public void setReapplicationAuthorized(boolean v) {
        reapplicationAuthorized = v;
    }

    public User getReapplicationAuthorizedBy() {
        return reapplicationAuthorizedBy;
    }

    public void setReapplicationAuthorizedBy(User v) {
        reapplicationAuthorizedBy = v;
    }

    public LocalDateTime getReapplicationAuthorizedAt() {
        return reapplicationAuthorizedAt;
    }

    public void setReapplicationAuthorizedAt(LocalDateTime v) {
        reapplicationAuthorizedAt = v;
    }

    public String getReapplicationReason() {
        return reapplicationReason;
    }

    public void setReapplicationReason(String v) {
        reapplicationReason = v;
    }

    public LocalDateTime getCreatedAt() { return createdAt; }
    public LocalDateTime getUpdatedAt() { return updatedAt; }
}
