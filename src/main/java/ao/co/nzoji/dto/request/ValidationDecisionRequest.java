package ao.co.nzoji.dto.request;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public record ValidationDecisionRequest(
    
    @NotBlank(message = "O motivo é obrigatório.")
    @Size(max = 1000)
    String reason
) {

}
