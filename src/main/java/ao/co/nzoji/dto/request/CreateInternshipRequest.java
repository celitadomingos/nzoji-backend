package ao.co.nzoji.dto.request;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;

import java.time.LocalDate;

public record CreateInternshipRequest(

    @NotNull(message = "A data prevista de início é obrigatória.")
    LocalDate expectedStartDate,

    @NotNull(message = "A data prevista de conclusão é obrigatória.")
    LocalDate expectedEndDate,

    @NotBlank(message = "O nome do supervisor é obrigatório.")
    String internshipSupervisor,

    String supervisorContact,

    @NotBlank(message = "O local do estágio é obrigatório.")
    String internshipLocation,

    @NotBlank(message = "A descrição das actividades é obrigatória.")
    String activitiesDescription

) {}