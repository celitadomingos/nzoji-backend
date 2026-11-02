package ao.co.nzoji.dto.request;

import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.Size;

public record UpdateCompanyProfileRequest(

    // IDENTIFICAÇÃO
    @Size(max = 200)
    String legalName,

    @Size(max = 200)
    String tradeName,

    @Size(max = 30)
    String nif,

    @Size(max = 150)
    String businessSector,

    @Size(max = 50)
    String companySize,

    @Size(max = 2000)
    String description,

    // LOCALIZAÇÃO
    @Size(max = 100)
    String province,

    @Size(max = 100)
    String municipality,

    @Size(max = 255)
    String address,

    // CONTACTOS
    @Size(max = 30)
    String phone,

    @Size(max = 255)
    String website,

    @Email(message = "E-mail de contacto inválido.")
    @Size(max = 150)
    String contactEmail,

    // RESPONSÁVEL
    @Size(max = 150)
    String representativeName,

    @Size(max = 100)
    String representativePosition,

    @Size(max = 30)
    String representativePhone

) {}
