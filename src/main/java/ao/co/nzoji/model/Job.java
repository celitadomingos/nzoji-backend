
package ao.co.nzoji.model;

import jakarta.persistence.*;
import java.time.LocalDate;
import java.time.LocalDateTime;

@Entity
@Table(
    name = "jobs",
    indexes = {
        @Index(
            name = "idx_jobs_status",
            columnList = "status"
        ),
        @Index(
            name = "idx_jobs_company",
            columnList = "company_id"
        )
    }
)
public class Job {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    // =====================================
    // EMPRESA RESPONSÁVEL
    // =====================================

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "company_id", nullable = false)
    private Company company;

    // =====================================
    // DADOS DA VAGA
    // =====================================

    @Column(nullable = false, length = 200)
    private String title;

    @Column(length = 3000)
    private String description;

    // Requisitos essenciais
    @Column(length = 3000)
    private String mandatoryRequirements;

    // Requisitos desejáveis
    @Column(length = 3000)
    private String preferredRequirements;

    // Cursos elegíveis para a vaga
    @Column(length = 1000)
    private String eligibleCourses;
    @ManyToMany
    @JoinTable(name="job_eligible_courses",joinColumns=@JoinColumn(name="job_id"),inverseJoinColumns=@JoinColumn(name="course_id"))
    private java.util.Set<Course> acceptedCourses = new java.util.HashSet<>();
    public java.util.Set<Course> getAcceptedCourses() { return acceptedCourses; }
    public void setAcceptedCourses(java.util.Set<Course> value) { acceptedCourses=value; }

    // Ano académico mínimo
    private Integer minimumAcademicYear;
    @Column(length = 2000)
    private String responsibilities;

    @Column(length = 1000)
    private String benefits;

    @Column(length = 150)
    private String area;

    // =====================================
    // LOCALIZAÇÃO E MODALIDADE
    // =====================================

    @Column(length = 100)
    private String province;

    @Column(length = 100)
    private String municipality;

    @Column(length = 255)
    private String location;

    // PRESENTIAL, REMOTE ou HYBRID
    @Column(length = 30)
    private String workMode;

    // FULL_TIME ou PART_TIME
    @Column(length = 30)
    private String scheduleType;

    // =====================================
    // CONDIÇÕES DO ESTÁGIO
    // =====================================

    private Integer positions;

    private Integer durationMonths;

    private Boolean paid;

    private LocalDate expectedStartDate;

    private LocalDate applicationDeadline;

    // =====================================
    // ESTADO E VALIDAÇÃO
    // =====================================

    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    private JobStatus status = JobStatus.DRAFT;

    @Column(length = 1000)
    private String rejectionReason;

    private LocalDateTime submittedAt;

    private LocalDateTime reviewedAt;

    private LocalDateTime publishedAt;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "reviewed_by")
    private User reviewedBy;

    // =====================================
    // CONTROLO DE CONCORRÊNCIA
    // =====================================

    @Version
    private Long version;

    // =====================================
    // AUDITORIA
    // =====================================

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

    public Job() {}

    public Long getId() { return id; }

    public Company getCompany() { return company; }
    public void setCompany(Company v) { company = v; }

    public String getTitle() { return title; }
    public void setTitle(String v) { title = v; }

    public String getDescription() { return description; }
    public void setDescription(String v) { description = v; }

    public String getMandatoryRequirements() {return mandatoryRequirements;}
    public void setMandatoryRequirements(String value) {this.mandatoryRequirements = value;}

    public String getPreferredRequirements() {return preferredRequirements;}
    public void setPreferredRequirements(String value) { this.preferredRequirements = value;}

    public String getEligibleCourses() {return acceptedCourses.isEmpty() ? eligibleCourses : acceptedCourses.stream().map(Course::getName).sorted().collect(java.util.stream.Collectors.joining(", "));}

    public void setEligibleCourses(String eligibleCourses) {
        this.eligibleCourses = eligibleCourses;
    }

    public Integer getMinimumAcademicYear() {
        return minimumAcademicYear;
    }

    public void setMinimumAcademicYear(Integer minimumAcademicYear) {
        this.minimumAcademicYear = minimumAcademicYear;
    }

    public String getResponsibilities() { return responsibilities; }
    public void setResponsibilities(String v) { responsibilities = v; }

    public String getBenefits() { return benefits; }
    public void setBenefits(String v) { benefits = v; }

    public String getArea() { return area; }
    public void setArea(String v) { area = v; }

    public String getProvince() { return province; }
    public void setProvince(String v) { province = v; }

    public String getMunicipality() { return municipality; }
    public void setMunicipality(String v) { municipality = v; }

    public String getLocation() { return location; }
    public void setLocation(String v) { location = v; }

    public String getWorkMode() { return workMode; }
    public void setWorkMode(String v) { workMode = v; }

    public String getScheduleType() { return scheduleType; }
    public void setScheduleType(String v) { scheduleType = v; }

    public Integer getPositions() { return positions; }
    public void setPositions(Integer v) { positions = v; }

    public Integer getDurationMonths() { return durationMonths; }
    public void setDurationMonths(Integer v) { durationMonths = v; }

    public Boolean getPaid() { return paid; }
    public void setPaid(Boolean v) { paid = v; }

    public LocalDate getExpectedStartDate() { return expectedStartDate; }
    public void setExpectedStartDate(LocalDate v) { expectedStartDate = v; }

    public LocalDate getApplicationDeadline() { return applicationDeadline; }
    public void setApplicationDeadline(LocalDate v) { applicationDeadline = v; }

    public JobStatus getStatus() { return status; }
    public void setStatus(JobStatus v) { status = v; }

    public String getRejectionReason() { return rejectionReason; }
    public void setRejectionReason(String v) { rejectionReason = v; }

    public LocalDateTime getSubmittedAt() { return submittedAt; }
    public void setSubmittedAt(LocalDateTime v) { submittedAt = v; }

    public LocalDateTime getReviewedAt() { return reviewedAt; }
    public void setReviewedAt(LocalDateTime v) { reviewedAt = v; }

    public LocalDateTime getPublishedAt() { return publishedAt; }
    public void setPublishedAt(LocalDateTime v) { publishedAt = v; }

    public User getReviewedBy() { return reviewedBy; }
    public void setReviewedBy(User v) { reviewedBy = v; }

    public Long getVersion() { return version; }

    public LocalDateTime getCreatedAt() { return createdAt; }
    public LocalDateTime getUpdatedAt() { return updatedAt; }
}
