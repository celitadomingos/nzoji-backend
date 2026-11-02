package ao.co.nzoji.model;

import jakarta.persistence.*;

import java.time.LocalDateTime;

@Entity
@Table(name = "companys")
public class Company {

    // =====================================
    // IDENTIFICADOR E CONTA
    // =====================================

    @Id
    private Long id;

    @OneToOne(fetch = FetchType.LAZY, optional = false)
    @MapsId
    @JoinColumn(name = "user_id")
    private User user;

    // =====================================
    // IDENTIFICAÇÃO DA EMPRESA
    // =====================================

    @Column(length = 200)
    private String legalName;

    @Column(length = 200)
    private String tradeName;

    @Column(unique = true, length = 30)
    private String nif;

    @Column(length = 150)
    private String businessSector;

    @Column(length = 50)
    private String companySize;

    @Column(length = 2000)
    private String description;

    // =====================================
    // LOCALIZAÇÃO
    // =====================================

    @Column(length = 100)
    private String province;

    @Column(length = 100)
    private String municipality;

    @Column(length = 255)
    private String address;

    // =====================================
    // CONTACTOS
    // =====================================

    @Column(length = 30)
    private String phone;

    @Column(length = 255)
    private String website;

    @Column(length = 150)
    private String contactEmail;

    // =====================================
    // RESPONSÁVEL DA EMPRESA
    // =====================================

    @Column(length = 150)
    private String representativeName;

    @Column(length = 100)
    private String representativePosition;

    @Column(length = 30)
    private String representativePhone;

    // =====================================
    // IMAGEM E DOCUMENTAÇÃO
    // =====================================

    private String logoPath;

    private String registrationDocumentPath;

    private String nifDocumentPath;

    // =====================================
    // VALIDAÇÃO PELA EXTENSÃO
    // =====================================

    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    private ProfileStatus status = ProfileStatus.INCOMPLETE;

    @Column(length = 1000)
    private String rejectionReason;

    private LocalDateTime submittedAt;

    private LocalDateTime reviewedAt;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "reviewed_by")
    private User reviewedBy;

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

    public Company() {}

    // =====================================
    // GETTERS E SETTERS
    // =====================================

    public Long getId() { return id; }

    public User getUser() { return user; }
    public void setUser(User user) { this.user = user; }

    public String getLegalName() { return legalName; }
    public void setLegalName(String value) { legalName = value; }

    public String getTradeName() { return tradeName; }
    public void setTradeName(String value) { tradeName = value; }

    public String getNif() { return nif; }
    public void setNif(String value) { nif = value; }

    public String getBusinessSector() { return businessSector; }
    public void setBusinessSector(String value) { businessSector = value; }

    public String getCompanySize() { return companySize; }
    public void setCompanySize(String value) { companySize = value; }

    public String getDescription() { return description; }
    public void setDescription(String value) { description = value; }

    public String getProvince() { return province; }
    public void setProvince(String value) { province = value; }

    public String getMunicipality() { return municipality; }
    public void setMunicipality(String value) { municipality = value; }

    public String getAddress() { return address; }
    public void setAddress(String value) { address = value; }

    public String getPhone() { return phone; }
    public void setPhone(String value) { phone = value; }

    public String getWebsite() { return website; }
    public void setWebsite(String value) { website = value; }

    public String getContactEmail() { return contactEmail; }
    public void setContactEmail(String value) { contactEmail = value; }

    public String getRepresentativeName() { return representativeName; }
    public void setRepresentativeName(String value) { representativeName = value; }

    public String getRepresentativePosition() { return representativePosition; }
    public void setRepresentativePosition(String value) { representativePosition = value; }

    public String getRepresentativePhone() { return representativePhone; }
    public void setRepresentativePhone(String value) { representativePhone = value; }

    public String getLogoPath() { return logoPath; }
    public void setLogoPath(String value) { logoPath = value; }

    public String getRegistrationDocumentPath() {
        return registrationDocumentPath;
    }

    public void setRegistrationDocumentPath(String value) {
        registrationDocumentPath = value;
    }

    public String getNifDocumentPath() {
        return nifDocumentPath;
    }

    public void setNifDocumentPath(String value) {
        nifDocumentPath = value;
    }

    public ProfileStatus getStatus() { return status; }
    public void setStatus(ProfileStatus value) { status = value; }

    public String getRejectionReason() { return rejectionReason; }
    public void setRejectionReason(String value) { rejectionReason = value; }

    public LocalDateTime getSubmittedAt() { return submittedAt; }
    public void setSubmittedAt(LocalDateTime value) { submittedAt = value; }

    public LocalDateTime getReviewedAt() { return reviewedAt; }
    public void setReviewedAt(LocalDateTime value) { reviewedAt = value; }

    public User getReviewedBy() { return reviewedBy; }
    public void setReviewedBy(User value) { reviewedBy = value; }

    public LocalDateTime getCreatedAt() { return createdAt; }
    public LocalDateTime getUpdatedAt() { return updatedAt; }
}
