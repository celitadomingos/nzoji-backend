package ao.co.nzoji.dto.request;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public record UpdateMyProfileRequest(

    @NotBlank(message = "O nome é obrigatório.")
    @Size(max = 150, message = "O nome é demasiado longo.")
    String name

) {}