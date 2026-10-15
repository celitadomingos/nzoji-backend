package ao.co.nzoji.dto.request;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Email;

public record UpdateUserRequest(
    @NotBlank String name,
    @NotBlank @Email String email
) {}
