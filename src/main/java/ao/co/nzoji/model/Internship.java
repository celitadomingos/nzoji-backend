package ao.co.nzoji.model;

import jakarta.persistence.*;

import java.time.LocalDate;
import java.time.LocalDateTime;

@Entity
@Table(
    name = "internships",
    uniqueConstraints = {
        @UniqueConstraint(
            name = "uk_internship_application",
            columnNames = "application_id"
        )
    },
    indexes = {
        @Index(
            name = "idx_internship_status",
            columnList = "status"
        )
    }
)
public class Internship {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    // =====================================
    // CANDIDATURA ACEITE
    // =====================================

    @OneToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(
        name = "application_id",
        nullable = false,
        unique = true
    )
    private Application application;

    // =====================================
    // ESTADO DO ESTÁGIO
    // =====================================

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 40)
    private InternshipStatus status =
        InternshipStatus.PENDING_FORMALIZATION;

    // =====================================
    // DATAS DO ESTÁGIO
    // =====================================

    private LocalDate expectedStartDate;

    private LocalDate startDate;

    private LocalDate expectedEndDate;

    private LocalDate endDate;

    // =====================================
    // CONDIÇÕES DO ESTÁGIO
    // =====================================

    @Column(length = 200)
    private String internshipSupervisor;

    @Column(length = 150)
    private String supervisorContact;

    @Column(length = 255)
    private String internshipLocation;

    @Column(length = 2000)
    private String activitiesDescription;

    // =====================================
    // CONFIRMAÇÃO DA FORMALIZAÇÃO
    // =====================================

    // Data do registo da confirmação no Nzoji
    private LocalDateTime formalizedAt;

    // Utilizador que registou a confirmação
    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "formalized_by")
    private User formalizedBy;

    // =====================================
    // VALIDAÇÃO INSTITUCIONAL
    // =====================================

    private LocalDateTime reviewedAt;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "reviewed_by")
    private User reviewedBy;

    // =====================================
    // CANCELAMENTO
    // =====================================

    @Column(length = 1000)
    private String cancellationReason;

    private LocalDateTime cancelledAt;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "cancelled_by")
    private User cancelledBy;

    // =====================================
    // AUDITORIA
    // =====================================

    @Version
    private Long version;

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

    // =====================================
    // CONSTRUTOR
    // =====================================

    public Internship() {
    }

    // =====================================
    // GETTERS E SETTERS
    // =====================================

    public Long getId() {
        return id;
    }

    public Application getApplication() {
        return application;
    }

    public void setApplication(Application application) {
        this.application = application;
    }

    public InternshipStatus getStatus() {
        return status;
    }

    public void setStatus(InternshipStatus status) {
        this.status = status;
    }

    public LocalDate getExpectedStartDate() {
        return expectedStartDate;
    }

    public void setExpectedStartDate(LocalDate expectedStartDate) {
        this.expectedStartDate = expectedStartDate;
    }

    public LocalDate getStartDate() {
        return startDate;
    }

    public void setStartDate(LocalDate startDate) {
        this.startDate = startDate;
    }

    public LocalDate getExpectedEndDate() {
        return expectedEndDate;
    }

    public void setExpectedEndDate(LocalDate expectedEndDate) {
        this.expectedEndDate = expectedEndDate;
    }

    public LocalDate getEndDate() {
        return endDate;
    }

    public void setEndDate(LocalDate endDate) {
        this.endDate = endDate;
    }

    public String getInternshipSupervisor() {
        return internshipSupervisor;
    }

    public void setInternshipSupervisor(String internshipSupervisor) {
        this.internshipSupervisor = internshipSupervisor;
    }

    public String getSupervisorContact() {
        return supervisorContact;
    }

    public void setSupervisorContact(String supervisorContact) {
        this.supervisorContact = supervisorContact;
    }

    public String getInternshipLocation() {
        return internshipLocation;
    }

    public void setInternshipLocation(String internshipLocation) {
        this.internshipLocation = internshipLocation;
    }

    public String getActivitiesDescription() {
        return activitiesDescription;
    }

    public void setActivitiesDescription(
            String activitiesDescription) {
        this.activitiesDescription = activitiesDescription;
    }

    public LocalDateTime getFormalizedAt() {
        return formalizedAt;
    }

    public void setFormalizedAt(LocalDateTime formalizedAt) {
        this.formalizedAt = formalizedAt;
    }

    public User getFormalizedBy() {
        return formalizedBy;
    }

    public void setFormalizedBy(User formalizedBy) {
        this.formalizedBy = formalizedBy;
    }

    public LocalDateTime getReviewedAt() {
        return reviewedAt;
    }

    public void setReviewedAt(LocalDateTime reviewedAt) {
        this.reviewedAt = reviewedAt;
    }

    public User getReviewedBy() {
        return reviewedBy;
    }

    public void setReviewedBy(User reviewedBy) {
        this.reviewedBy = reviewedBy;
    }

    public String getCancellationReason() {
        return cancellationReason;
    }

    public void setCancellationReason(String cancellationReason) {
        this.cancellationReason = cancellationReason;
    }

    public LocalDateTime getCancelledAt() {
        return cancelledAt;
    }

    public void setCancelledAt(LocalDateTime cancelledAt) {
        this.cancelledAt = cancelledAt;
    }

    public User getCancelledBy() {
        return cancelledBy;
    }

    public void setCancelledBy(User cancelledBy) {
        this.cancelledBy = cancelledBy;
    }

    public Long getVersion() {
        return version;
    }

    public LocalDateTime getCreatedAt() {
        return createdAt;
    }

    public LocalDateTime getUpdatedAt() {
        return updatedAt;
    }
}
