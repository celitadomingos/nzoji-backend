package ao.co.nzoji.dto.request;

import jakarta.validation.constraints.*;

import java.time.LocalDate;

public record UpdateInternshipDetailsRequest(

    @NotNull(message = "A data prevista de início é obrigatória.")
    LocalDate expectedStartDate,

    @NotNull(message = "A data prevista de fim é obrigatória.")
    LocalDate expectedEndDate,

    @NotBlank(message = "Indica o supervisor do estágio.")
    @Size(max = 200)
    String internshipSupervisor,

    @Size(max = 150)
    String supervisorContact,

    @NotBlank(message = "Indica o local do estágio.")
    @Size(max = 255)
    String internshipLocation,

    @NotBlank(message = "Indica as actividades do estágio.")
    @Size(max = 2000)
    String activitiesDescription

) {}
