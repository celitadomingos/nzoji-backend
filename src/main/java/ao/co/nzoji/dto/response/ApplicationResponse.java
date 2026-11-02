package ao.co.nzoji.dto.response;

import java.time.LocalDateTime;

import ao.co.nzoji.model.ApplicationStatus;

public record ApplicationResponse(
    Long id,

    // ESTUDANTE
    Long studentId,
    String studentName,

    // VAGA
    Long jobId,
    String jobTitle,

    // EMPRESA
    Long companyId,
    String companyName,

    // CANDIDATURA
    ApplicationStatus status,
    String motivationLetter,
    String feedback,

    // ENTREVISTA
    LocalDateTime interviewScheduledAt,
    String interviewMode,
    String interviewLocation,
    String interviewInstructions,

    // DECISÃO
    LocalDateTime decidedAt,

    // AUDITORIA
    LocalDateTime submittedAt,
    LocalDateTime updatedAt
) {

}
