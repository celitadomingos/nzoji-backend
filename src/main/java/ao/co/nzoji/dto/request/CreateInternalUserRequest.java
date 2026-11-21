package ao.co.nzoji.dto.request;

import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public record CreateInternalUserRequest(

    @NotBlank(message = "O nome é obrigatório.")
    @Size(max = 150)
    String name,

    @NotBlank(message = "O e-mail é obrigatório.")
    @Email(message = "E-mail inválido.")
    String email
) {}
