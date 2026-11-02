package ao.co.nzoji.dto.request;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public record ChangePasswordRequest(

    @NotBlank(message = "A palavra-passe actual é obrigatória.")
    String currentPassword,

    @NotBlank(message = "A nova palavra-passe é obrigatória.")
    @Size(
        min = 8,
        message = "A nova palavra-passe deve ter pelo menos 8 caracteres."
    )
    String newPassword,

    @NotBlank(message = "A confirmação da palavra-passe é obrigatória.")
    String confirmPassword

) {
}
