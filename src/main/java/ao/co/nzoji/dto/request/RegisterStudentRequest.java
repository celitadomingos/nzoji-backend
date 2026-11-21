package ao.co.nzoji.dto.request;

import jakarta.validation.constraints.AssertTrue;
import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

public record RegisterStudentRequest(
    @NotBlank(message = "O nome completo é obrigatório")
    String name,

    @NotBlank(message = "O e-mail é obrigatório")
    @Email(message = "Introduza um e-mail válido")
    @Pattern(
        regexp = "^[^\\s@]+@isptec\\.co\\.ao$",
        flags = Pattern.Flag.CASE_INSENSITIVE,
        message = "Utilize o e-mail institucional do ISPTEC"
    )
    String email,

    @NotBlank(message = "A palavra-passe é obrigatória")
    @Size(
        min = 8,
        message = "A palavra-passe deve ter pelo menos 8 caracteres"
    )
    String password,

    @NotBlank(message = "Confirme a palavra-passe")
    String confirmPassword,

    @AssertTrue(
        message = "É necessário aceitar os termos e a política de privacidade"
    )
    boolean acceptedTerms

) {

}
