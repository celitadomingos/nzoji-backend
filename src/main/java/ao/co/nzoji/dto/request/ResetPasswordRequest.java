package ao.co.nzoji.dto.request;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public record ResetPasswordRequest(

    @NotBlank(message = "O token de recuperação é obrigatório.")
    String token,

    @NotBlank(message = "A nova palavra-passe é obrigatória.")
    @Size(
        min = 8,
        message = "A palavra-passe deve ter pelo menos 8 caracteres."
    )
    String newPassword,

    @NotBlank(message = "A confirmação é obrigatória.")
    String confirmPassword

) {
}
