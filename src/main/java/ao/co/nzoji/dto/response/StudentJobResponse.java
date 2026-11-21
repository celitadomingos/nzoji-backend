package ao.co.nzoji.dto.response;

import java.time.LocalDate;

public record StudentJobResponse(
    
    Long id,

    // EMPRESA
    Long companyId,
    String companyName,
    String companyLogoUrl,

    // INFORMAÇÕES DA VAGA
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

    // LOCALIZAÇÃO E MODALIDADE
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

    // ELEGIBILIDADE
    boolean eligible,
    String eligibilityMessage,
    boolean alreadyApplied,
    Double compatibilityScore,
    String recommendationReason
) {

}
