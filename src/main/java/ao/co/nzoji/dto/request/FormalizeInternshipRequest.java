package ao.co.nzoji.dto.request;

import java.time.LocalDate;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

public record FormalizeInternshipRequest(
    @NotNull (message = "A data de início é obrigatória.")
    LocalDate expectedStartDate,

    @NotNull(message = "A data de fim é obrigatória.")
    LocalDate expectedEndDate,

    @NotBlank(message = "Indica o supervisor do estágio.")
    @Size(max = 200)
    String internshipSupervisor,

    @Size(max = 150)
    String supervisorContact,

    @NotBlank(message = "Indica o local do estágio.")
    @Size(max = 255)
    String internshipLocation,

    @NotBlank(message = "Indica as actividades previstas.")
    @Size(max = 2000)
    String activitiesDescription
) {

}
