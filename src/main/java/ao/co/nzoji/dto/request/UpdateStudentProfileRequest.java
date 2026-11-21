
package ao.co.nzoji.dto.request;

import jakarta.validation.constraints.*;
import java.time.LocalDate;

public record UpdateStudentProfileRequest(

    // DADOS PESSOAIS
    @Size(max = 20, message = "Telefone inválido.")
    String phone,

    @Past(message = "A data de nascimento deve ser anterior à data actual.")
    LocalDate birthDate,

    @Size(max = 100)
    String municipality,

    // DADOS ACADÉMICOS
    @Size(max = 50)
    String studentNumber,

    @Size(max = 150)
    String course,

    @Size(max = 150)
    String department,

    @Min(value = 1, message = "Ano académico inválido.")
    @Max(value = 7, message = "Ano académico inválido.")
    Integer academicYear,

    @Size(max = 30)
    String academicPeriod,

    @Size(max = 50)
    String studyShift,

    // DADOS PROFISSIONAIS
    @Size(max = 2000)
    String skills,

    @Size(max = 1000)
    String areasOfInterest,

    @Size(max = 100)
    String availability,

    @Size(max = 255)
    String linkedinUrl,

    @Size(max = 255)
    String githubUrl

) {}
