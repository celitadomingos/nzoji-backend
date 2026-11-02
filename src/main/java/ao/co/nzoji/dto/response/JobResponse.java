package ao.co.nzoji.dto.response;

import ao.co.nzoji.model.JobStatus;

import java.time.LocalDate;
import java.time.LocalDateTime;

public record JobResponse(
     Long id,

    // EMPRESA
    Long companyId,
    String companyName,

    // DADOS
    String title,
    String description,
    String responsibilities,
    String benefits,
    String area,

    // CRITÉRIOS
    String mandatoryRequirements,
    String preferredRequirements,
    String eligibleCourses,
    Integer minimumAcademicYear,

    // LOCALIZAÇÃO
    String province,
    String municipality,
    String location,
    String workMode,
    String scheduleType,

    // CONDIÇÕES
    Integer positions,
    Integer durationMonths,
    Boolean paid,
    LocalDate expectedStartDate,
    LocalDate applicationDeadline,

    // VALIDAÇÃO
    JobStatus status,
    String rejectionReason,
    LocalDateTime submittedAt,
    LocalDateTime reviewedAt,
    LocalDateTime publishedAt,

    // AUDITORIA
    LocalDateTime createdAt,
    LocalDateTime updatedAt
) {

}
