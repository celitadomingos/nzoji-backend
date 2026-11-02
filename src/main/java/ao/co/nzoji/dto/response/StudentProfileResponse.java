
package ao.co.nzoji.dto.response;

import ao.co.nzoji.model.ProfileStatus;

import java.time.LocalDate;
import java.time.LocalDateTime;

public record StudentProfileResponse(

    Long id,

    // DADOS DA CONTA
    String name,
    String email,

    // DADOS PESSOAIS
    String profileImagePath,
    String phone,
    LocalDate birthDate,
    String municipality,

    // DADOS ACADÉMICOS
    String studentNumber,
    String course,
    String department,
    Integer academicYear,
    String academicPeriod,
    String studyShift,

    // DADOS PROFISSIONAIS
    String skills,
    String areasOfInterest,
    String availability,
    String linkedinUrl,
    String githubUrl,

    // DOCUMENTOS
    boolean hasCv,
    boolean hasEnrollmentProof,
    boolean hasAdditionalDocument,

    // VALIDAÇÃO
    ProfileStatus status,
    String rejectionReason,

    LocalDateTime submittedAt,
    LocalDateTime reviewedAt,

    // NOVAS CANDIDATURAS
    boolean reapplicationAuthorized,

    // AUDITORIA
    LocalDateTime createdAt,
    LocalDateTime updatedAt

) {}
