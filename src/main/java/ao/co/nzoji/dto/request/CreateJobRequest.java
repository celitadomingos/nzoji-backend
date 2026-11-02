package ao.co.nzoji.dto.request;

import jakarta.validation.constraints.*;
import java.time.LocalDate;

public record CreateJobRequest(
    
    @NotBlank (message = "O título é obrigatório.")
    @Size (max = 200)
    String title,

    @NotBlank(message = "A descrição é obrigatória.")
    @Size(max = 3000)
    String description,

    @NotBlank(message = "As responsabilidades são obrigatórias.")
    @Size(max = 2000)
    String responsibilities,

    @Size(max = 1000)
    String benefits,

    @NotBlank(message = "A área do estágio é obrigatória.")
    @Size(max = 150)
    String area,

    // CRITÉRIOS
    @NotBlank(message = "Os requisitos obrigatórios são necessários.")
    @Size(max = 3000)
    String mandatoryRequirements,

    @Size(max = 3000)
    String preferredRequirements,

    @NotBlank(message = "Indica os cursos elegíveis.")
    @Size(max = 1000)
    String eligibleCourses,

    @NotNull (message = "Indica o ano académico mínimo.")
    @Min (1)
    @Max (5)
    Integer minimumAcademicYear,

    // LOCALIZAÇÃO
    @NotBlank
    @Size(max = 100)
    String province,

    @NotBlank
    @Size(max = 100)
    String municipality,

    @Size(max = 255)
    String location,

    @NotBlank(message = "A modalidade é obrigatória.")
    @Pattern(regexp = "PRESENTIAL|REMOTE|HYBRID",
        message = "Modalidade inválida.")
    String workMode,

    @NotBlank(message = "O horário é obrigatório.")
    @Pattern(regexp = "FULL_TIME|PART_TIME",
        message = "Horário inválido.")
    String scheduleType,

    // CONDIÇÕES
    @NotNull
    @Min(value = 1, message = "Deve existir pelo menos uma vaga.")
    Integer positions,

    @NotNull
    @Min(value = 1, message = "A duração deve ser positiva.")
    Integer durationMonths,

    @NotNull(message = "Indica se o estágio é remunerado.")
    Boolean paid,

    LocalDate expectedStartDate,

    @NotNull(message = "A data limite é obrigatória.")
    @FutureOrPresent(message = "A data limite não pode estar no passado.")
    LocalDate applicationDeadline

) {}