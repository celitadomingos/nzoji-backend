package ao.co.nzoji.dto.request;

import java.time.LocalDateTime;

import ao.co.nzoji.model.ApplicationStatus;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

public record UpdateApplicationStatusRequest(
    @NotNull (message = "O estado da candidatura é obrigatório.")
    ApplicationStatus status,

    @Size(max = 1000)
    String feedback,

    LocalDateTime interviewScheduledAt,

    String interviewMode,

    @Size(max = 500)
    String interviewLocation,

    @Size(max = 1000)
    String interviewInstructions

) {

}
