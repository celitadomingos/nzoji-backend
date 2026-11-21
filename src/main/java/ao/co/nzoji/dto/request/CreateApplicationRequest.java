package ao.co.nzoji.dto.request;

import jakarta.validation.constraints.Size;

public record CreateApplicationRequest(
     @Size(
        max = 2000,
        message = "A carta de motivação não pode ultrapassar 2000 caracteres."
    )
    String motivationLetter
) {

}
