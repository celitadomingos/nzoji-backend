package ao.co.nzoji.dto.response;

import ao.co.nzoji.model.ProfileStatus;
import java.time.LocalDateTime;

public record CompanyProfileResponse(

    Long id,

    // CONTA
    String name,
    String email,

    // IDENTIFICAÇÃO
    String legalName,
    String tradeName,
    String nif,
    String businessSector,
    String companySize,
    String description,

    // LOCALIZAÇÃO
    String province,
    String municipality,
    String address,

    // CONTACTOS
    String phone,
    String website,
    String contactEmail,

    // RESPONSÁVEL
    String representativeName,
    String representativePosition,
    String representativePhone,

    // DOCUMENTAÇÃO
    String logoPath,
    boolean hasRegistrationDocument,
    boolean hasNifDocument,

    // VALIDAÇÃO
    ProfileStatus status,
    String rejectionReason,
    LocalDateTime submittedAt,
    LocalDateTime reviewedAt,

    // AUDITORIA
    LocalDateTime createdAt,
    LocalDateTime updatedAt

) {}
