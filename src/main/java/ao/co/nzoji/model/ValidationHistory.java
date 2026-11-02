package ao.co.nzoji.model;

import jakarta.persistence.*;
import java.time.LocalDateTime;

@Entity
@Table(name = "validation_history")
public class ValidationHistory {

    // =====================================
    // IDENTIFICADOR
    // =====================================

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    // =====================================
    // ESTUDANTE
    // =====================================

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "student_id", nullable = false)
    private Student student;

    // =====================================
    // RESPONSÁVEL PELA VALIDAÇÃO
    // =====================================

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "reviewed_by")
    private User reviewedBy;

    // =====================================
    // ESTADOS DA VALIDAÇÃO
    // =====================================

    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    private ProfileStatus previousStatus;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    private ProfileStatus newStatus;

    // =====================================
    // MOTIVO DA DECISÃO
    // =====================================

    @Column(length = 1000)
    private String reason;

    // =====================================
    // DATA DO REGISTO
    // =====================================

    @Column(nullable = false, updatable = false)
    private LocalDateTime createdAt;

    @PrePersist
    protected void onCreate() {
        if (createdAt == null) {
            createdAt = LocalDateTime.now();
        }
    }

    // =====================================
    // CONSTRUTOR
    // =====================================

    public ValidationHistory() {
    }

    // =====================================
    // GETTERS E SETTERS
    // =====================================

    public Long getId() {
        return id;
    }

    public Student getStudent() {
        return student;
    }

    public void setStudent(Student student) {
        this.student = student;
    }

    public User getReviewedBy() {
        return reviewedBy;
    }

    public void setReviewedBy(User reviewedBy) {
        this.reviewedBy = reviewedBy;
    }

    public ProfileStatus getPreviousStatus() {
        return previousStatus;
    }

    public void setPreviousStatus(ProfileStatus previousStatus) {
        this.previousStatus = previousStatus;
    }

    public ProfileStatus getNewStatus() {
        return newStatus;
    }

    public void setNewStatus(ProfileStatus newStatus) {
        this.newStatus = newStatus;
    }

    public String getReason() {
        return reason;
    }

    public void setReason(String reason) {
        this.reason = reason;
    }

    public LocalDateTime getCreatedAt() {
        return createdAt;
    }
}