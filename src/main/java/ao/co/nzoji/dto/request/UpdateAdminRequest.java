package ao.co.nzoji.dto.request;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public record UpdateAdminRequest(

     @NotBlank(message = "O nome é obrigatório.")
        @Size(max = 150, message = "O nome não pode ultrapassar 150 caracteres.")
        String name,

        @Size(max = 20, message = "O telefone não pode ultrapassar 20 caracteres.")
        String phone,

        @Size(max = 100, message = "O cargo não pode ultrapassar 100 caracteres.")
        String jobTitle,

        @Size(max = 100, message = "O departamento não pode ultrapassar 100 caracteres.")
        String department
) {

}
